package com.hospital.module.billing.controller;

import com.hospital.module.billing.dto.*;
import com.hospital.module.billing.service.BillingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * REST Controller for Billing Management
 * Implements HMS-CTL-008: Billing Controller REST API
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/billing")
@RequiredArgsConstructor
@Validated
@Tag(name = "Billing Management", description = "APIs for managing patient bills, invoices, and payments")
@SecurityRequirement(name = "Bearer Authentication")
public class BillingController {

    private final BillingService billingService;

    // ========== PATIENT BILLS ==========

    @GetMapping("/bills")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
    @Operation(summary = "List all patient bills", description = "Retrieve a paginated list of all patient bills")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved bills")
    public ResponseEntity<Page<PatientBillDTO>> getAllBills(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir) {

        log.debug("GET /api/v1/billing/bills - page: {}, size: {}", page, size);

        Sort.Direction direction = "DESC".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<PatientBillDTO> bills = billingService.getAllBills(pageable);

        return ResponseEntity.ok(bills);
    }

    @GetMapping("/bills/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT', 'RECEPTIONIST')")
    @Operation(summary = "Get bill by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Bill found"),
            @ApiResponse(responseCode = "404", description = "Bill not found")
    })
    public ResponseEntity<PatientBillDTO> getBillById(@PathVariable Long id) {
        log.debug("GET /api/v1/billing/bills/{}", id);
        PatientBillDTO bill = billingService.getBillById(id);
        return ResponseEntity.ok(bill);
    }

    @GetMapping("/patients/{patientId}/bills")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT', 'RECEPTIONIST')")
    @Operation(summary = "Get patient bills", description = "Retrieve all bills for a specific patient")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved patient bills")
    public ResponseEntity<List<PatientBillDTO>> getPatientBills(@PathVariable Long patientId) {
        log.debug("GET /api/v1/billing/patients/{}/bills", patientId);

        List<PatientBillDTO> bills = billingService.getPatientBills(patientId);

        return ResponseEntity.ok(bills);
    }

    @PostMapping("/bills")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
    @Operation(summary = "Create patient bill", description = "Generate a new bill for a patient")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Bill created successfully"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    public ResponseEntity<PatientBillDTO> createBill(
            @RequestParam Long patientId,
            @RequestParam(required = false) Long bedBookingId,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/billing/bills - patientId: {}", patientId);

        PatientBillDTO bill = billingService.generatePatientBill(patientId, bedBookingId, user.getUsername());

        URI location = URI.create("/api/v1/billing/bills/" + bill.getId());
        return ResponseEntity.created(location).body(bill);
    }

    // ========== INVOICES ==========

    @GetMapping("/invoices")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
    @Operation(summary = "List all invoices")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved invoices")
    public ResponseEntity<Page<InvoiceDTO>> getAllInvoices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        log.debug("GET /api/v1/billing/invoices - page: {}, size: {}", page, size);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "invoiceDate"));
        Page<InvoiceDTO> invoices = billingService.getAllInvoices(pageable);

        return ResponseEntity.ok(invoices);
    }

    @GetMapping("/invoices/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT', 'RECEPTIONIST')")
    @Operation(summary = "Get invoice by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Invoice found"),
            @ApiResponse(responseCode = "404", description = "Invoice not found")
    })
    public ResponseEntity<InvoiceDTO> getInvoiceById(@PathVariable Long id) {
        log.debug("GET /api/v1/billing/invoices/{}", id);
        InvoiceDTO invoice = billingService.getInvoiceById(id);
        return ResponseEntity.ok(invoice);
    }

    @PostMapping("/invoices")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
    @Operation(summary = "Generate invoice", description = "Generate an invoice for a patient bill")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Invoice generated successfully"),
            @ApiResponse(responseCode = "404", description = "Bill not found")
    })
    public ResponseEntity<InvoiceDTO> generateInvoice(
            @RequestParam Long billId,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/billing/invoices - billId: {}", billId);

        InvoiceDTO invoice = billingService.generateInvoice(billId, user.getUsername());

        URI location = URI.create("/api/v1/billing/invoices/" + invoice.getId());
        return ResponseEntity.created(location).body(invoice);
    }

    // ========== PAYMENTS ==========

    @GetMapping("/payments")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
    @Operation(summary = "List all payments")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved payments")
    public ResponseEntity<Page<PaymentDTO>> getAllPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        log.debug("GET /api/v1/billing/payments - page: {}, size: {}", page, size);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "paymentDate"));
        Page<PaymentDTO> payments = billingService.getAllPayments(pageable);

        return ResponseEntity.ok(payments);
    }

    @PostMapping("/payments")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT', 'RECEPTIONIST')")
    @Operation(summary = "Record payment", description = "Record a payment against a bill or invoice")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Payment recorded successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid payment amount"),
            @ApiResponse(responseCode = "404", description = "Bill or invoice not found")
    })
    public ResponseEntity<PaymentDTO> recordPayment(
            @Valid @RequestBody PaymentRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/billing/payments - amount: {}", request.getAmount());

        PaymentDTO payment = billingService.recordPayment(request, user.getUsername());

        URI location = URI.create("/api/v1/billing/payments/" + payment.getId());
        return ResponseEntity.created(location).body(payment);
    }

    @GetMapping("/bills/{billId}/payments")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT', 'RECEPTIONIST')")
    @Operation(summary = "Get payments for bill", description = "Retrieve all payments made against a specific bill")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved payments")
    public ResponseEntity<List<PaymentDTO>> getBillPayments(@PathVariable Long billId) {
        log.debug("GET /api/v1/billing/bills/{}/payments", billId);

        List<PaymentDTO> payments = billingService.getBillPayments(billId);

        return ResponseEntity.ok(payments);
    }

    // ========== FEE CALCULATION ==========

    @PostMapping("/calculate-fees")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT', 'RECEPTIONIST')")
    @Operation(summary = "Calculate fees", description = "Calculate fees for various services")
    @ApiResponse(responseCode = "200", description = "Fees calculated successfully")
    public ResponseEntity<FeeCalculationDTO> calculateFees(
            @Valid @RequestBody FeeCalculationRequest request) {

        log.debug("POST /api/v1/billing/calculate-fees");

        FeeCalculationDTO calculation = billingService.calculateFees(request);

        return ResponseEntity.ok(calculation);
    }

    // ========== OUTSTANDING BILLS ==========

    @GetMapping("/outstanding")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
    @Operation(summary = "Get outstanding bills", description = "Retrieve bills with outstanding balances")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved outstanding bills")
    public ResponseEntity<Page<PatientBillDTO>> getOutstandingBills(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        log.debug("GET /api/v1/billing/outstanding");

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "billDate"));
        Page<PatientBillDTO> outstandingBills = billingService.getOutstandingBills(pageable);

        return ResponseEntity.ok(outstandingBills);
    }

    @GetMapping("/patients/{patientId}/outstanding-balance")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT', 'RECEPTIONIST')")
    @Operation(summary = "Get patient outstanding balance", description = "Get total outstanding balance for a patient")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved balance")
    public ResponseEntity<Double> getPatientOutstandingBalance(@PathVariable Long patientId) {
        log.debug("GET /api/v1/billing/patients/{}/outstanding-balance", patientId);

        double balance = billingService.getPatientOutstandingBalance(patientId);

        return ResponseEntity.ok(balance);
    }
}
