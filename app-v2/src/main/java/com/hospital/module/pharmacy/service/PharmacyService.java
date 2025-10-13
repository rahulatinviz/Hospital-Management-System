package com.hospital.module.pharmacy.service;

import com.hospital.common.exception.BusinessRuleViolationException;
import com.hospital.common.exception.DuplicateResourceException;
import com.hospital.common.exception.InsufficientStockException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.common.util.AuditLogger;
import com.hospital.module.employee.entity.Employee;
import com.hospital.module.employee.repository.EmployeeRepository;
import com.hospital.module.patient.entity.Patient;
import com.hospital.module.patient.repository.PatientRepository;
import com.hospital.module.pharmacy.dto.CreateDrugRequest;
import com.hospital.module.pharmacy.dto.DrugDTO;
import com.hospital.module.pharmacy.dto.DrugSaleDTO;
import com.hospital.module.pharmacy.dto.DrugSaleRequest;
import com.hospital.module.pharmacy.dto.SelledDrugDTO;
import com.hospital.module.pharmacy.dto.StockAlertDTO;
import com.hospital.module.pharmacy.dto.UpdateDrugRequest;
import com.hospital.module.pharmacy.entity.Drug;
import com.hospital.module.pharmacy.entity.SelledDrug;
import com.hospital.module.pharmacy.mapper.DrugMapper;
import com.hospital.module.pharmacy.repository.DrugRepository;
import com.hospital.module.pharmacy.repository.SelledDrugRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for Pharmacy Management
 * Implements HMS-SVC-011 through HMS-SVC-014, HMS-SVC-031, HMS-SVC-018-EXT
 *
 * Migrated from legacy PharmatiestListener.java methods:
 * - addDrug() -> createDrug()
 * - updateDrug() -> updateDrug()
 * - deleteDrug() -> deleteDrug()
 * - sellDrug() -> sellDrug()
 * - searchDrugs() -> searchDrugs()
 * - getLowStockAlerts() -> getLowStockAlerts()
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class PharmacyService {

    private final DrugRepository drugRepository;
    private final SelledDrugRepository selledDrugRepository;
    private final EmployeeRepository employeeRepository;
    private final PatientRepository patientRepository;
    private final DrugMapper drugMapper;
    private final AuditLogger auditLogger;

    // Default stock threshold for alerts
    private static final int DEFAULT_LOW_STOCK_THRESHOLD = 10;

    // ========== HMS-SVC-011: PHARMACY SERVICE FOUNDATION ==========
    // Service foundation with dependency injection established above

    // ========== HMS-SVC-012: DRUG INVENTORY MANAGEMENT ==========

    /**
     * Create new drug in pharmacy inventory
     * Migrates from: PharmatiestListener.addDrug()
     *
     * @param request Drug creation request
     * @param createdBy Username of the user creating the drug
     * @return Created drug DTO
     */
    public DrugDTO createDrug(CreateDrugRequest request, String createdBy) {
        log.debug("Creating drug with name: {}", request.getName());

        // Validate drug name uniqueness
        validateDrugNameUniqueness(request.getName());

        // Get employee who is adding the drug
        Employee addedByEmployee = null;
        if (request.getAddedByEmployeeId() != null) {
            addedByEmployee = employeeRepository.findById(request.getAddedByEmployeeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getAddedByEmployeeId()));
        }

        // Create drug entity
        Drug drug = drugMapper.toEntity(request);
        drug.setAddedBy(addedByEmployee);

        // Save drug
        Drug savedDrug = drugRepository.save(drug);

        log.info("Drug created successfully with ID: {}", savedDrug.getId());

        // Audit log
        auditLogger.logDrugCreated(savedDrug.getId(), createdBy);

        // Convert to DTO and return
        return drugMapper.toDTO(savedDrug);
    }

    /**
     * Update existing drug
     * Migrates from: PharmatiestListener.updateDrug()
     *
     * @param request Drug update request
     * @param updatedBy Username of the user updating the drug
     * @return Updated drug DTO
     */
    public DrugDTO updateDrug(UpdateDrugRequest request, String updatedBy) {
        log.debug("Updating drug with ID: {}", request.getId());

        // Find existing drug
        Drug drug = drugRepository.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Drug", "id", request.getId()));

        // Validate drug name uniqueness (excluding current drug)
        if (!drug.getName().equalsIgnoreCase(request.getName())) {
            validateDrugNameUniqueness(request.getName());
        }

        // Update fields
        drugMapper.updateEntityFromDTO(request, drug);

        // Save drug
        Drug updatedDrug = drugRepository.save(drug);

        log.info("Drug updated successfully with ID: {}", updatedDrug.getId());

        // Audit log
        auditLogger.logDrugUpdated(updatedBy, updatedDrug.getId(), "Drug details updated");

        return drugMapper.toDTO(updatedDrug);
    }

    /**
     * Delete drug (soft delete)
     * Migrates from: PharmatiestListener.deleteDrug()
     *
     * IMPORTANT: HMS-SVC-018-EXT - Drug Invoice Data Preservation
     * This performs a soft delete WITHOUT cascading to SelledDrug records
     * to preserve historical invoice data
     *
     * @param drugId ID of drug to delete
     * @param deletedBy Username of the user deleting the drug
     */
    public void deleteDrug(Long drugId, String deletedBy) {
        log.debug("Deleting drug with ID: {}", drugId);

        // Find existing drug
        Drug drug = drugRepository.findByIdAndDeletedFalse(drugId)
                .orElseThrow(() -> new ResourceNotFoundException("Drug", "id", drugId));

        // Check if drug is already deleted
        if (Boolean.TRUE.equals(drug.getDeleted())) {
            throw new BusinessRuleViolationException("Drug is already deleted");
        }

        // Soft delete (set deleted flag)
        // Note: SelledDrug records are NOT deleted to preserve invoice history
        drug.setDeleted(true);
        drugRepository.save(drug);

        log.info("Drug soft deleted successfully with ID: {} (invoice history preserved)", drugId);

        // Audit log
        auditLogger.logDrugDeleted(deletedBy, drugId, drug.getName());
    }

    /**
     * Search drugs by name
     *
     * @param keyword Search keyword
     * @param pageable Pagination parameters
     * @return Page of matching drugs
     */
    @Transactional(readOnly = true)
    public Page<DrugDTO> searchDrugs(String keyword, Pageable pageable) {
        log.debug("Searching drugs with keyword: {}", keyword);

        Page<Drug> drugsPage;
        if (keyword != null && !keyword.trim().isEmpty()) {
            drugsPage = drugRepository.findByNameContainingIgnoreCaseAndDeletedFalse(keyword.trim(), pageable);
        } else {
            drugsPage = drugRepository.findAllByDeletedFalse(pageable);
        }

        log.info("Found {} drugs matching keyword: {}", drugsPage.getTotalElements(), keyword);

        return drugsPage.map(drugMapper::toDTO);
    }

    /**
     * Get drug by ID
     *
     * @param drugId Drug ID
     * @return Drug DTO
     */
    @Transactional(readOnly = true)
    public DrugDTO getDrugById(Long drugId) {
        log.debug("Getting drug by ID: {}", drugId);

        Drug drug = drugRepository.findByIdAndDeletedFalse(drugId)
                .orElseThrow(() -> new ResourceNotFoundException("Drug", "id", drugId));

        return drugMapper.toDTO(drug);
    }

    /**
     * Get all drugs (paginated)
     *
     * @param pageable Pagination parameters
     * @return Page of drugs
     */
    @Transactional(readOnly = true)
    public Page<DrugDTO> getAllDrugs(Pageable pageable) {
        log.debug("Getting all drugs with pagination");

        Page<Drug> drugsPage = drugRepository.findAllByDeletedFalse(pageable);

        return drugsPage.map(drugMapper::toDTO);
    }

    // ========== HMS-SVC-013: DRUG SALES PROCESSING ==========

    /**
     * Sell drug to patient with concurrency control
     * Migrates from: PharmatiestListener.sellDrug()
     *
     * CRITICAL: Uses pessimistic locking to prevent race conditions
     * HMS-SVC-031: Drug Sale Concurrency Control
     *
     * @param request Drug sale request
     * @param soldBy Username of the user processing the sale
     * @return Drug sale DTO
     */
    public DrugSaleDTO sellDrug(DrugSaleRequest request, String soldBy) {
        log.debug("Processing drug sale for Drug ID: {}, Quantity: {}", request.getDrugId(), request.getQuantity());

        // Find drug with pessimistic write lock (prevents concurrent modifications)
        Drug drug = drugRepository.findByIdForUpdate(request.getDrugId())
                .orElseThrow(() -> new ResourceNotFoundException("Drug", "id", request.getDrugId()));

        // Validate sufficient stock
        if (drug.getQuantity() < request.getQuantity()) {
            log.warn("Insufficient stock for Drug ID: {}. Available: {}, Requested: {}",
                    request.getDrugId(), drug.getQuantity(), request.getQuantity());
            throw new InsufficientStockException(
                    "Insufficient stock. Available: " + drug.getQuantity() + ", Requested: " + request.getQuantity()
            );
        }

        // Get patient
        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", request.getPatientId()));

        // Get pharmacist
        Employee pharmacist = employeeRepository.findById(request.getPharmacistId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getPharmacistId()));

        // Atomic stock decrement (within locked transaction)
        drug.setQuantity(drug.getQuantity() - request.getQuantity());
        drugRepository.save(drug);

        // Create SelledDrug record
        SelledDrug selledDrug = SelledDrug.builder()
                .drug(drug)
                .patient(patient)
                .pharmacist(pharmacist)
                .quantity(request.getQuantity())
                .unitPerDay(request.getUnitPerDay())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .selledDate(request.getSelledDate())
                .build();

        SelledDrug savedSelledDrug = selledDrugRepository.save(selledDrug);

        log.info("Drug sold successfully. Drug ID: {}, Quantity: {}, Remaining stock: {}",
                drug.getId(), request.getQuantity(), drug.getQuantity());

        // Calculate total cost
        BigDecimal totalCost = drug.getCost().multiply(BigDecimal.valueOf(request.getQuantity()));

        // Audit log
        auditLogger.logDrugSold(drug.getId(), request.getQuantity(), soldBy);
        auditLogger.logDrugSale(soldBy, drug.getId(), drug.getName(), request.getQuantity(), totalCost.doubleValue());

        // Convert to DTO and return
        return drugMapper.toSaleDTO(savedSelledDrug);
    }

    /**
     * Get drug sales for a patient
     *
     * @param patientId Patient ID
     * @param pageable Pagination parameters
     * @return Page of drug sales
     */
    @Transactional(readOnly = true)
    public Page<SelledDrugDTO> getPatientDrugSales(Long patientId, Pageable pageable) {
        log.debug("Getting drug sales for patient ID: {}", patientId);

        Page<SelledDrug> salesPage = selledDrugRepository.findByPatientIdAndDeletedFalse(patientId, pageable);

        return salesPage.map(drugMapper::toDetailedDTO);
    }

    /**
     * Get all drug sales (paginated)
     *
     * @param pageable Pagination parameters
     * @return Page of drug sales
     */
    @Transactional(readOnly = true)
    public Page<SelledDrugDTO> getAllDrugSales(Pageable pageable) {
        log.debug("Getting all drug sales with pagination");

        Page<SelledDrug> salesPage = selledDrugRepository.findAllByDeletedFalse(pageable);

        return salesPage.map(drugMapper::toDetailedDTO);
    }

    // ========== HMS-SVC-014: STOCK ALERT SYSTEM ==========

    /**
     * Get low stock alerts
     *
     * @return List of drugs with low stock
     */
    @Transactional(readOnly = true)
    public List<StockAlertDTO> getLowStockAlerts() {
        return getLowStockAlerts(DEFAULT_LOW_STOCK_THRESHOLD);
    }

    /**
     * Get low stock alerts with custom threshold
     *
     * @param threshold Stock quantity threshold
     * @return List of drugs with low stock
     */
    @Transactional(readOnly = true)
    public List<StockAlertDTO> getLowStockAlerts(int threshold) {
        log.debug("Getting low stock alerts with threshold: {}", threshold);

        List<Drug> lowStockDrugs = drugRepository.findLowStockDrugs(threshold);

        List<StockAlertDTO> alerts = lowStockDrugs.stream()
                .map(drug -> {
                    StockAlertDTO alert = drugMapper.toStockAlertDTO(drug);
                    alert.setThreshold(threshold);
                    alert.setAlertLevel(determineAlertLevel(drug.getQuantity(), threshold));
                    alert.setAlertMessage(generateAlertMessage(drug, threshold));
                    alert.setRecommendedOrderQuantity(calculateRecommendedOrderQuantity(drug.getQuantity(), threshold));
                    return alert;
                })
                .collect(Collectors.toList());

        log.info("Found {} drugs with low stock (threshold: {})", alerts.size(), threshold);

        return alerts;
    }

    /**
     * Check stock level for a specific drug
     *
     * @param drugId Drug ID
     * @return Stock alert DTO
     */
    @Transactional(readOnly = true)
    public StockAlertDTO checkStockLevel(Long drugId) {
        log.debug("Checking stock level for drug ID: {}", drugId);

        Drug drug = drugRepository.findByIdAndDeletedFalse(drugId)
                .orElseThrow(() -> new ResourceNotFoundException("Drug", "id", drugId));

        StockAlertDTO alert = drugMapper.toStockAlertDTO(drug);
        alert.setThreshold(DEFAULT_LOW_STOCK_THRESHOLD);
        alert.setAlertLevel(determineAlertLevel(drug.getQuantity(), DEFAULT_LOW_STOCK_THRESHOLD));
        alert.setAlertMessage(generateAlertMessage(drug, DEFAULT_LOW_STOCK_THRESHOLD));
        alert.setRecommendedOrderQuantity(calculateRecommendedOrderQuantity(drug.getQuantity(), DEFAULT_LOW_STOCK_THRESHOLD));

        return alert;
    }

    /**
     * Get drugs in stock
     *
     * @param pageable Pagination parameters
     * @return Page of drugs in stock
     */
    @Transactional(readOnly = true)
    public Page<DrugDTO> getDrugsInStock(Pageable pageable) {
        log.debug("Getting drugs in stock");

        Page<Drug> drugsPage = drugRepository.findInStockDrugs(pageable);

        return drugsPage.map(drugMapper::toDTO);
    }

    /**
     * Get expired drugs
     *
     * @return List of expired drugs
     */
    @Transactional(readOnly = true)
    public List<DrugDTO> getExpiredDrugs() {
        log.debug("Getting expired drugs");

        List<Drug> expiredDrugs = drugRepository.findExpiredDrugs();

        return expiredDrugs.stream()
                .map(drugMapper::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get drugs expiring soon (within 30 days)
     *
     * @return List of drugs expiring soon
     */
    @Transactional(readOnly = true)
    public List<DrugDTO> getDrugsExpiringSoon() {
        return getDrugsExpiringSoon(30);
    }

    /**
     * Get drugs expiring soon (within N days)
     *
     * @param days Number of days
     * @return List of drugs expiring soon
     */
    @Transactional(readOnly = true)
    public List<DrugDTO> getDrugsExpiringSoon(int days) {
        log.debug("Getting drugs expiring within {} days", days);

        LocalDate expiryDate = LocalDate.now().plusDays(days);
        List<Drug> expiringDrugs = drugRepository.findDrugsExpiringSoon(expiryDate);

        return expiringDrugs.stream()
                .map(drugMapper::toDTO)
                .collect(Collectors.toList());
    }

    // ========== PRIVATE HELPER METHODS ==========

    /**
     * Validate drug name uniqueness
     */
    private void validateDrugNameUniqueness(String name) {
        if (drugRepository.findByNameIgnoreCaseAndDeletedFalse(name).isPresent()) {
            log.warn("Attempt to create drug with duplicate name: {}", name);
            throw new DuplicateResourceException("Drug", "name", name);
        }
    }

    /**
     * Determine alert level based on quantity
     */
    private String determineAlertLevel(Integer quantity, int threshold) {
        if (quantity == 0) {
            return "OUT_OF_STOCK";
        } else if (quantity <= threshold / 2) {
            return "CRITICAL";
        } else if (quantity <= threshold) {
            return "LOW_STOCK";
        } else {
            return "NORMAL";
        }
    }

    /**
     * Generate alert message
     */
    private String generateAlertMessage(Drug drug, int threshold) {
        if (drug.getQuantity() == 0) {
            return String.format("URGENT: %s is out of stock!", drug.getName());
        } else if (drug.getQuantity() <= threshold / 2) {
            return String.format("CRITICAL: %s has only %d units remaining (threshold: %d)",
                    drug.getName(), drug.getQuantity(), threshold);
        } else if (drug.getQuantity() <= threshold) {
            return String.format("WARNING: %s has low stock: %d units (threshold: %d)",
                    drug.getName(), drug.getQuantity(), threshold);
        } else {
            return String.format("%s stock level is normal: %d units", drug.getName(), drug.getQuantity());
        }
    }

    /**
     * Calculate recommended order quantity
     */
    private Integer calculateRecommendedOrderQuantity(Integer currentQuantity, int threshold) {
        // Recommend ordering enough to reach 3x threshold
        int targetQuantity = threshold * 3;
        return Math.max(0, targetQuantity - currentQuantity);
    }
}
