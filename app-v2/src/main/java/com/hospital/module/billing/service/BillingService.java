package com.hospital.module.billing.service;

import com.hospital.common.exception.BusinessRuleViolationException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.common.util.AuditLogger;
import com.hospital.module.billing.dto.BillLineItemDTO;
import com.hospital.module.billing.dto.FeeCalculationDTO;
import com.hospital.module.billing.dto.InvoiceDTO;
import com.hospital.module.billing.dto.PatientBillDTO;
import com.hospital.module.billing.dto.PaymentDTO;
import com.hospital.module.billing.dto.PaymentRequest;
import com.hospital.module.patient.entity.Patient;
import com.hospital.module.patient.repository.PatientRepository;
import com.hospital.module.pharmacy.entity.SelledDrug;
import com.hospital.module.pharmacy.repository.SelledDrugRepository;
import com.hospital.module.room.entity.BookBed;
import com.hospital.module.room.repository.BookBedRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Service for Billing and Payment Management
 * Implements HMS-SVC-021 through HMS-SVC-023
 *
 * Migrated from legacy AccountantListener.java methods:
 * - calculatePatientFees() -> calculatePatientFees()
 * - processPayment() -> processPayment()
 * - generateInvoice() -> generateInvoice()
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class BillingService {

    private final PatientRepository patientRepository;
    private final BookBedRepository bookBedRepository;
    private final SelledDrugRepository selledDrugRepository;
    private final AuditLogger auditLogger;

    // In-memory storage for payments (for MVP - would be replaced with Payment entity/repository)
    private final ConcurrentHashMap<Long, List<PaymentDTO>> paymentStore = new ConcurrentHashMap<>();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ========== HMS-SVC-021: BILLING SERVICE FOUNDATION ==========
    // Service foundation with dependency injection established above

    // ========== HMS-SVC-022: FEE CALCULATION ==========

    /**
     * Calculate total fees for a patient
     * Migrates from: AccountantListener.calculatePatientFees()
     *
     * @param patientId Patient ID
     * @return Fee calculation DTO with breakdown
     */
    @Transactional(readOnly = true)
    public FeeCalculationDTO calculatePatientFees(Long patientId) {
        log.debug("Calculating fees for patient ID: {}", patientId);

        // Validate patient exists
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", patientId));

        // Calculate bed charges
        BigDecimal bedCharges = calculateBedCharges(patientId);

        // Calculate drug charges
        BigDecimal drugCharges = calculateDrugCharges(patientId);

        // Calculate procedure charges (placeholder - would come from procedures entity)
        BigDecimal procedureCharges = BigDecimal.ZERO;

        // Calculate subtotal and total
        BigDecimal subtotal = bedCharges.add(drugCharges).add(procedureCharges);
        BigDecimal discount = BigDecimal.ZERO; // Could be calculated based on business rules
        BigDecimal totalCharges = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);

        log.info("Fees calculated for patient ID: {} - Bed: {}, Drug: {}, Total: {}",
                patientId, bedCharges, drugCharges, totalCharges);

        return FeeCalculationDTO.builder()
                .patientId(patientId)
                .patientName(patient.getName())
                .bedCharges(bedCharges)
                .drugCharges(drugCharges)
                .procedureCharges(procedureCharges)
                .subtotal(subtotal)
                .discount(discount)
                .totalCharges(totalCharges)
                .calculatedBy("SYSTEM")
                .calculationDate(LocalDateTime.now().format(DATE_FORMATTER))
                .build();
    }

    /**
     * Get detailed patient bill with line items
     *
     * @param patientId Patient ID
     * @return Detailed patient bill DTO
     */
    @Transactional(readOnly = true)
    public PatientBillDTO getPatientBill(Long patientId) {
        log.debug("Getting patient bill for patient ID: {}", patientId);

        // Validate patient exists
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", patientId));

        // Get bed bookings
        List<BookBed> bedBookings = bookBedRepository.findByPatientIdAndDeletedFalse(patientId);
        List<BillLineItemDTO> bedChargeItems = bedBookings.stream()
                .map(this::createBedLineItem)
                .collect(Collectors.toList());
        BigDecimal bedCharges = bedChargeItems.stream()
                .map(BillLineItemDTO::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Get drug sales
        List<SelledDrug> drugSales = selledDrugRepository.findByPatientIdAndDeletedFalse(patientId);
        List<BillLineItemDTO> drugChargeItems = drugSales.stream()
                .map(this::createDrugLineItem)
                .collect(Collectors.toList());
        BigDecimal drugCharges = drugChargeItems.stream()
                .map(BillLineItemDTO::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Calculate totals
        BigDecimal subtotal = bedCharges.add(drugCharges);
        BigDecimal discount = BigDecimal.ZERO;
        BigDecimal totalCharges = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);

        // Get payments
        BigDecimal totalPaid = getTotalPaid(patientId);
        BigDecimal outstandingBalance = totalCharges.subtract(totalPaid).setScale(2, RoundingMode.HALF_UP);

        // Determine bill status
        String billStatus = determineBillStatus(totalCharges, totalPaid);

        log.info("Patient bill retrieved for ID: {} - Total: {}, Paid: {}, Balance: {}",
                patientId, totalCharges, totalPaid, outstandingBalance);

        return PatientBillDTO.builder()
                .id(patientId) // Using patientId as bill ID for simplicity
                .patientId(patientId)
                .patientName(patient.getName())
                .patientPhone(patient.getPhone())
                .patientEmail(patient.getEmail())
                .bedChargeItems(bedChargeItems)
                .drugChargeItems(drugChargeItems)
                .procedureChargeItems(new ArrayList<>())
                .bedCharges(bedCharges)
                .drugCharges(drugCharges)
                .procedureCharges(BigDecimal.ZERO)
                .subtotal(subtotal)
                .discount(discount)
                .totalCharges(totalCharges)
                .totalPaid(totalPaid)
                .outstandingBalance(outstandingBalance)
                .billStatus(billStatus)
                .billDate(LocalDateTime.now().format(DATE_FORMATTER))
                .build();
    }

    /**
     * Calculate bed charges for a patient
     * Bed charges = Sum of (days_stayed × room_rate) for all bookings
     *
     * @param patientId Patient ID
     * @return Total bed charges
     */
    @Transactional(readOnly = true)
    public BigDecimal calculateBedCharges(Long patientId) {
        log.debug("Calculating bed charges for patient ID: {}", patientId);

        List<BookBed> bookings = bookBedRepository.findByPatientIdAndDeletedFalse(patientId);

        BigDecimal totalBedCharges = bookings.stream()
                .map(this::calculateBedCharge)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        log.info("Bed charges calculated for patient ID: {} - Total: {}", patientId, totalBedCharges);

        return totalBedCharges.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate drug charges for a patient
     * Drug charges = Sum of (quantity × price) for all drug sales
     *
     * @param patientId Patient ID
     * @return Total drug charges
     */
    @Transactional(readOnly = true)
    public BigDecimal calculateDrugCharges(Long patientId) {
        log.debug("Calculating drug charges for patient ID: {}", patientId);

        List<SelledDrug> drugSales = selledDrugRepository.findByPatientIdAndDeletedFalse(patientId);

        BigDecimal totalDrugCharges = drugSales.stream()
                .map(sale -> sale.getDrug().getCost().multiply(BigDecimal.valueOf(sale.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        log.info("Drug charges calculated for patient ID: {} - Total: {}", patientId, totalDrugCharges);

        return totalDrugCharges.setScale(2, RoundingMode.HALF_UP);
    }

    // ========== HMS-SVC-023: PAYMENT PROCESSING ==========

    /**
     * Process payment transaction
     * Migrates from: AccountantListener.processPayment()
     *
     * @param request Payment request
     * @param processedBy Username of user processing payment
     * @return Payment DTO
     */
    public PaymentDTO processPayment(PaymentRequest request, String processedBy) {
        log.debug("Processing payment for patient ID: {}, Amount: {}", request.getPatientId(), request.getAmount());

        // Validate patient exists
        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", request.getPatientId()));

        // Validate payment amount
        if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleViolationException("Payment amount must be greater than 0");
        }

        // Calculate outstanding balance
        PatientBillDTO bill = getPatientBill(request.getPatientId());
        if (request.getAmount().compareTo(bill.getOutstandingBalance()) > 0) {
            throw new BusinessRuleViolationException(
                    String.format("Payment amount (%s) exceeds outstanding balance (%s)",
                            request.getAmount(), bill.getOutstandingBalance()));
        }

        // Create payment record
        PaymentDTO payment = PaymentDTO.builder()
                .id(generatePaymentId())
                .patientId(request.getPatientId())
                .patientName(patient.getName())
                .amount(request.getAmount())
                .paymentMethod(request.getPaymentMethod())
                .transactionReference(request.getTransactionReference() != null ?
                        request.getTransactionReference() : UUID.randomUUID().toString())
                .paymentStatus("COMPLETED")
                .paymentDate(LocalDateTime.now())
                .processedBy(processedBy)
                .notes(request.getNotes())
                .build();

        // Store payment
        recordPayment(request.getPatientId(), payment);

        log.info("Payment processed - Payment ID: {}, Patient ID: {}, Amount: {}",
                payment.getId(), request.getPatientId(), request.getAmount());

        // Audit log
        auditLogger.logPaymentProcessed(payment.getId(), payment.getAmount().doubleValue(), processedBy);
        auditLogger.logFinancialTransaction(processedBy, "PAYMENT",
                payment.getAmount().doubleValue(), "PATIENT-" + request.getPatientId());

        return payment;
    }

    /**
     * Record payment for a patient
     *
     * @param patientId Patient ID
     * @param amount Payment amount
     * @param paymentMethod Payment method
     * @return Payment DTO
     */
    public PaymentDTO recordPayment(Long patientId, BigDecimal amount, String paymentMethod) {
        log.debug("Recording payment for patient ID: {}, Amount: {}", patientId, amount);

        PaymentRequest request = PaymentRequest.builder()
                .patientId(patientId)
                .amount(amount)
                .paymentMethod(paymentMethod)
                .build();

        return processPayment(request, "SYSTEM");
    }

    /**
     * Get payment history for a patient
     *
     * @param patientId Patient ID
     * @param pageable Pagination parameters
     * @return Page of payments
     */
    @Transactional(readOnly = true)
    public Page<PaymentDTO> getPaymentHistory(Long patientId, Pageable pageable) {
        log.debug("Getting payment history for patient ID: {}", patientId);

        // Validate patient exists
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient", "id", patientId);
        }

        List<PaymentDTO> payments = paymentStore.getOrDefault(patientId, new ArrayList<>());

        log.info("Found {} payments for patient ID: {}", payments.size(), patientId);

        // Apply pagination manually
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), payments.size());
        List<PaymentDTO> pageContent = start < payments.size() ?
                payments.subList(start, end) : new ArrayList<>();

        return new PageImpl<>(pageContent, pageable, payments.size());
    }

    /**
     * Generate invoice for a patient
     *
     * @param patientId Patient ID
     * @return Invoice DTO
     */
    @Transactional(readOnly = true)
    public InvoiceDTO generateInvoice(Long patientId) {
        log.debug("Generating invoice for patient ID: {}", patientId);

        // Get patient bill
        PatientBillDTO bill = getPatientBill(patientId);

        // Validate patient exists
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", patientId));

        // Combine all line items
        List<BillLineItemDTO> allLineItems = new ArrayList<>();
        allLineItems.addAll(bill.getBedChargeItems());
        allLineItems.addAll(bill.getDrugChargeItems());
        allLineItems.addAll(bill.getProcedureChargeItems());

        // Generate invoice number
        String invoiceNumber = generateInvoiceNumber(patientId);

        InvoiceDTO invoice = InvoiceDTO.builder()
                .id(patientId) // Using patientId as invoice ID for simplicity
                .invoiceId(patientId)
                .invoiceNumber(invoiceNumber)
                .patientId(patientId)
                .patientName(patient.getName())
                .patientAddress(patient.getAddress())
                .patientPhone(patient.getPhone())
                .invoiceDate(LocalDateTime.now())
                .dueDate(LocalDateTime.now().plusDays(30))
                .lineItems(allLineItems)
                .subtotal(bill.getSubtotal())
                .discount(bill.getDiscount())
                .totalAmount(bill.getTotalCharges())
                .amountPaid(bill.getTotalPaid())
                .amountDue(bill.getOutstandingBalance())
                .invoiceStatus(bill.getBillStatus())
                .generatedBy("SYSTEM")
                .build();

        log.info("Invoice generated for patient ID: {} - Invoice Number: {}", patientId, invoiceNumber);

        // Audit log
        auditLogger.logInvoiceGenerated(patientId, patientId, "SYSTEM");

        return invoice;
    }

    // ========== PRIVATE HELPER METHODS ==========

    /**
     * Calculate bed charge for a single booking
     * Charge = days_stayed × room_rate (per day)
     */
    private BigDecimal calculateBedCharge(BookBed booking) {
        // Calculate days stayed (assume 1 day minimum if still occupied)
        LocalDateTime startDate = booking.getDatePlaced();
        LocalDateTime endDate = LocalDateTime.now(); // If still occupied
        long daysStayed = ChronoUnit.DAYS.between(startDate, endDate) + 1; // +1 to include current day

        // Get room rate
        BigDecimal roomRate = booking.getRoom().getRoomType().getRoomCost();

        // Calculate charge
        BigDecimal charge = roomRate.multiply(BigDecimal.valueOf(daysStayed));

        return charge.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Create bill line item for bed booking
     */
    private BillLineItemDTO createBedLineItem(BookBed booking) {
        LocalDateTime startDate = booking.getDatePlaced();
        LocalDateTime endDate = LocalDateTime.now();
        long daysStayed = ChronoUnit.DAYS.between(startDate, endDate) + 1;

        BigDecimal roomRate = booking.getRoom().getRoomType().getRoomCost();
        BigDecimal totalPrice = roomRate.multiply(BigDecimal.valueOf(daysStayed));

        return BillLineItemDTO.builder()
                .description("Room " + booking.getRoom().getRoomNumber() +
                        " (" + booking.getRoom().getRoomType().getTypeOfRoom() + ")")
                .quantity((int) daysStayed)
                .unitPrice(roomRate)
                .totalPrice(totalPrice.setScale(2, RoundingMode.HALF_UP))
                .itemDate(booking.getDatePlaced().format(DATE_FORMATTER))
                .itemType("BED")
                .build();
    }

    /**
     * Create bill line item for drug sale
     */
    private BillLineItemDTO createDrugLineItem(SelledDrug sale) {
        BigDecimal unitPrice = sale.getDrug().getCost();
        BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(sale.getQuantity()));

        return BillLineItemDTO.builder()
                .description(sale.getDrug().getName())
                .quantity(sale.getQuantity())
                .unitPrice(unitPrice)
                .totalPrice(totalPrice.setScale(2, RoundingMode.HALF_UP))
                .itemDate(sale.getSelledDate().toString())
                .itemType("DRUG")
                .build();
    }

    /**
     * Record payment in store
     */
    private void recordPayment(Long patientId, PaymentDTO payment) {
        paymentStore.computeIfAbsent(patientId, k -> new ArrayList<>()).add(payment);
    }

    /**
     * Get total paid by patient
     */
    private BigDecimal getTotalPaid(Long patientId) {
        return paymentStore.getOrDefault(patientId, new ArrayList<>()).stream()
                .filter(p -> "COMPLETED".equals(p.getPaymentStatus()))
                .map(PaymentDTO::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Determine bill status based on payments
     */
    private String determineBillStatus(BigDecimal totalCharges, BigDecimal totalPaid) {
        if (totalPaid.compareTo(BigDecimal.ZERO) == 0) {
            return "UNPAID";
        } else if (totalPaid.compareTo(totalCharges) >= 0) {
            return "PAID";
        } else {
            return "PARTIAL";
        }
    }

    /**
     * Generate payment ID
     */
    private Long generatePaymentId() {
        return System.currentTimeMillis();
    }

    /**
     * Generate invoice number
     */
    private String generateInvoiceNumber(Long patientId) {
        return String.format("INV-%d-%s", patientId, LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));
    }

    // ========== CONTROLLER SUPPORT METHODS ==========

    /**
     * Get all patient bills (paginated)
     */
    @Transactional(readOnly = true)
    public Page<PatientBillDTO> getAllBills(Pageable pageable) {
        log.debug("Getting all patient bills - page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());

        List<Patient> patients = patientRepository.findAll();
        List<PatientBillDTO> bills = patients.stream()
                .map(patient -> getPatientBill(patient.getId()))
                .collect(Collectors.toList());

        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), bills.size());
        List<PatientBillDTO> pageContent = start < bills.size() ? bills.subList(start, end) : new ArrayList<>();

        return new PageImpl<>(pageContent, pageable, bills.size());
    }

    /**
     * Get bill by ID
     */
    @Transactional(readOnly = true)
    public PatientBillDTO getBillById(Long id) {
        log.debug("Getting bill by ID: {}", id);
        return getPatientBill(id);
    }

    /**
     * Get patient bills
     */
    @Transactional(readOnly = true)
    public List<PatientBillDTO> getPatientBills(Long patientId) {
        log.debug("Getting bills for patient ID: {}", patientId);
        List<PatientBillDTO> bills = new ArrayList<>();
        bills.add(getPatientBill(patientId));
        return bills;
    }

    /**
     * Generate patient bill
     */
    public PatientBillDTO generatePatientBill(Long patientId, Long bedBookingId, String generatedBy) {
        log.debug("Generating bill for patient ID: {}", patientId);
        auditLogger.logAuditEvent(generatedBy, "GENERATE_BILL", "Generated bill for patient ID: " + patientId);
        return getPatientBill(patientId);
    }

    /**
     * Get all invoices (paginated)
     */
    @Transactional(readOnly = true)
    public Page<InvoiceDTO> getAllInvoices(Pageable pageable) {
        log.debug("Getting all invoices");

        List<Patient> patients = patientRepository.findAll();
        List<InvoiceDTO> invoices = patients.stream()
                .map(patient -> generateInvoice(patient.getId()))
                .collect(Collectors.toList());

        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), invoices.size());
        List<InvoiceDTO> pageContent = start < invoices.size() ? invoices.subList(start, end) : new ArrayList<>();

        return new PageImpl<>(pageContent, pageable, invoices.size());
    }

    /**
     * Get invoice by ID
     */
    @Transactional(readOnly = true)
    public InvoiceDTO getInvoiceById(Long id) {
        log.debug("Getting invoice by ID: {}", id);
        return generateInvoice(id);
    }

    /**
     * Generate invoice with username
     */
    public InvoiceDTO generateInvoice(Long billId, String generatedBy) {
        log.debug("Generating invoice for bill ID: {}", billId);
        auditLogger.logAuditEvent(generatedBy, "GENERATE_INVOICE", "Generated invoice for bill ID: " + billId);
        return generateInvoice(billId);
    }

    /**
     * Get all payments (paginated)
     */
    @Transactional(readOnly = true)
    public Page<PaymentDTO> getAllPayments(Pageable pageable) {
        log.debug("Getting all payments");

        List<PaymentDTO> allPayments = paymentStore.values().stream()
                .flatMap(List::stream)
                .collect(Collectors.toList());

        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), allPayments.size());
        List<PaymentDTO> pageContent = start < allPayments.size() ? allPayments.subList(start, end) : new ArrayList<>();

        return new PageImpl<>(pageContent, pageable, allPayments.size());
    }

    /**
     * Record payment (controller method)
     */
    public PaymentDTO recordPayment(PaymentRequest request, String processedBy) {
        return processPayment(request, processedBy);
    }

    /**
     * Get bill payments
     */
    @Transactional(readOnly = true)
    public List<PaymentDTO> getBillPayments(Long billId) {
        log.debug("Getting payments for bill ID: {}", billId);
        return paymentStore.getOrDefault(billId, new ArrayList<>());
    }

    /**
     * Calculate fees (controller method)
     */
    @Transactional(readOnly = true)
    public FeeCalculationDTO calculateFees(com.hospital.module.billing.dto.FeeCalculationRequest request) {
        log.debug("Calculating fees from request");
        if (request.getPatientId() != null) {
            return calculatePatientFees(request.getPatientId());
        }
        throw new BusinessRuleViolationException("Patient ID is required for fee calculation");
    }

    /**
     * Get outstanding bills
     */
    @Transactional(readOnly = true)
    public Page<PatientBillDTO> getOutstandingBills(Pageable pageable) {
        log.debug("Getting outstanding bills");

        List<Patient> patients = patientRepository.findAll();
        List<PatientBillDTO> outstandingBills = patients.stream()
                .map(patient -> getPatientBill(patient.getId()))
                .filter(bill -> bill.getOutstandingBalance().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.toList());

        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), outstandingBills.size());
        List<PatientBillDTO> pageContent = start < outstandingBills.size() ?
                outstandingBills.subList(start, end) : new ArrayList<>();

        return new PageImpl<>(pageContent, pageable, outstandingBills.size());
    }

    /**
     * Get patient outstanding balance
     */
    @Transactional(readOnly = true)
    public double getPatientOutstandingBalance(Long patientId) {
        log.debug("Getting outstanding balance for patient ID: {}", patientId);
        PatientBillDTO bill = getPatientBill(patientId);
        return bill.getOutstandingBalance().doubleValue();
    }
}
