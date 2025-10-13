# HMS-SVC-031: Drug Sale Concurrency Control with Optimistic Locking

## Story Information

- **Story ID:** HMS-SVC-031
- **Title:** Implement Drug Sale Concurrency Control to Prevent Overselling Race Condition
- **Module:** Service Layer - Pharmacy Concurrency
- **Phase:** 4 (Service Layer)
- **Priority:** HIGH
- **Estimated Effort:** 5 hours
- **Dependencies:** HMS-DATA-005 (Optimistic Locking @Version Fields), HMS-SVC-015 (Drug Sales Service), HMS-REP-013 (Drug Repository), HMS-REP-014 (SoldDrug Repository)
- **Risk Level:** HIGH - Race Condition Causes Negative Stock

## Description

As a backend developer, I want to implement robust concurrency control for drug sales operations using optimistic locking with automatic retry logic, so that race conditions are prevented when multiple pharmacists simultaneously attempt to sell the last available unit of a drug, ensuring stock integrity and preventing negative inventory scenarios.

## Problem Statement

### Critical Race Condition Identified

**Scenario:** Two pharmacists simultaneously sell the last unit of Drug "Aspirin 500mg".

```
Timeline:
T0: Drug "Aspirin 500mg" has quantity = 1
T1: Pharmacist A reads Drug → sees quantity = 1
T2: Pharmacist B reads Drug → sees quantity = 1 (A hasn't committed yet)
T3: Pharmacist A validates: 1 < 1? FALSE → proceeds to sell
T4: Pharmacist B validates: 1 < 1? FALSE → proceeds to sell
T5: Pharmacist A decrements: 1 - 1 = 0, saves Drug
T6: Pharmacist B decrements: 1 - 1 = 0, saves Drug
T7: Drug "Aspirin 500mg" now has quantity = 0 (but 2 units were sold!)
T8: Inventory reconciliation shows -1 discrepancy
```

**Root Cause:** Read-modify-write operation without synchronization + flawed validation logic.

**Impact:**
- Overselling causes inventory shortages (negative stock appears after reconciliation)
- Financial losses (2 units sold, but inventory shows 0 sold)
- Pharmacy compliance violations (cannot verify sold quantities)
- Stock replenishment issues (system thinks drug is available when it's not)

## Current State (Legacy Code)

```java
// PharmatiestListener.java (lines 144-200) - RACE CONDITION PRESENT
public void sellDrug(HttpServletRequest request, HttpServletResponse response) {
    try {
        httpSession = request.getSession();
        Pharmatiest employee = (Pharmatiest) httpSession.getAttribute("employee");

        int quantity = Integer.parseInt(request.getParameter("quantity"));
        int drugID = Integer.parseInt(request.getParameter("drugID"));
        String unitPerDay = request.getParameter("unitPerDay");
        String startTake = request.getParameter("startTake");
        String endTake = request.getParameter("endTake");

        Drug drug = (Drug) pharmatiestDAO.getObject(drugID, Drug.class); // Line 160: Read
        int patientID = Integer.parseInt(request.getParameter("patientID"));
        Patient patient = (Patient) pharmatiestDAO.getObject(patientID, Patient.class);

        SelledDrug selledDrug = new SelledDrug();
        selledDrug.setSelledDrugID(pharmatiestDAO.getMaxIDObject());
        selledDrug.setPatient(patient);
        selledDrug.setPharmatiest(employee);
        selledDrug.setQuantity(quantity);
        selledDrug.setDrug(drug);
        selledDrug.setSelledDate(new Date());
        selledDrug.setUnitPerDay(unitPerDay);
        selledDrug.setEndDate(FormateDate.getFormatedDate(endTake));
        selledDrug.setStartDate(FormateDate.getFormatedDate(startTake));

        // RACE CONDITION: Validation is flawed!
        // quantity selled to patient must be less than The Total drug quantity
        if (quantity < drug.getQuantity()) { // Line 177: WRONG! Should be <= not <
            pharmatiestDAO.sellDrug(selledDrug);
            int quan = drug.getQuantity() - quantity; // Line 179: Modify (can go negative!)
            drug.setQuantity(quan); // Line 180
            pharmatiestDAO.updateObject(drug); // Line 181: Write (both threads succeed!)

            if (drug.getQuantity() <= 50) // Line 182: Low stock alert
                response.sendRedirect("selldrug.jsp?less50=true");
            else
                response.sendRedirect("selldrug.jsp?add=true");
        } else {
            response.sendRedirect("selldrug.jsp?more=true");
        }
    } catch (Exception ex) {
        response.sendRedirect("selldrug.jsp?error=true");
        ex.printStackTrace();
    }
}
```

**Legacy Code Problems:**
1. **Flawed Validation:** `quantity < drug.getQuantity()` is wrong! Should be `quantity <= drug.getQuantity()`. Example: If quantity=1 and available=1, validation passes (1 < 1 is false), but then decrement results in 0. CORRECT validation should prevent selling last unit if quantity equals available.
2. **No Version Field:** Drug entity has no `@Version` annotation for optimistic locking
3. **No Transaction Boundaries:** Validation, decrement, and save may be in separate transactions
4. **No Retry Logic:** Concurrent updates cause silent failures
5. **No Exception Handling:** OptimisticLockException never caught or handled
6. **No Expiration Check:** Never validates drug hasn't expired before sale

**Legacy Code References:**
- Drug sale logic: `src/main/java/com/hospital/actions/PharmatiestListener.java` (lines 144-200)
- Drug entity: `src/main/java/com/hospital/models/Drug.java` (lines 1-115) - NO @Version field
- SelledDrug entity: `src/main/java/com/hospital/models/SelledDrug.java` (lines 1-138)

## Target State (Spring Boot with Optimistic Locking)

### Drug Entity (WITH Optimistic Locking)

```java
package com.hospital.domain;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "drug")
@Data
@EqualsAndHashCode(callSuper = true)
public class Drug extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "cost", nullable = false, precision = 10, scale = 2)
    private BigDecimal cost;

    @Column(name = "quantity", nullable = false)
    private Integer quantity; // PROTECTED BY @Version

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "expiration_date", nullable = false)
    private LocalDate expirationDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    // OPTIMISTIC LOCKING: Version field added by HMS-DATA-005
    @Version
    @Column(name = "version", nullable = false)
    private Long version; // Auto-incremented by JPA on each update

    // Auditing fields inherited from BaseEntity
}
```

### Pharmacy Service (WITH Concurrency Control)

```java
package com.hospital.service;

import com.hospital.domain.Drug;
import com.hospital.domain.SoldDrug;
import com.hospital.domain.Patient;
import com.hospital.domain.Pharmacist;
import com.hospital.repository.DrugRepository;
import com.hospital.repository.SoldDrugRepository;
import com.hospital.repository.PatientRepository;
import com.hospital.repository.PharmacistRepository;
import com.hospital.exception.InsufficientStockException;
import com.hospital.exception.ExpiredDrugException;
import com.hospital.exception.ConcurrentSaleException;
import com.hospital.dto.DrugSaleRequest;
import com.hospital.dto.DrugSaleResponse;
import jakarta.persistence.OptimisticLockException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class PharmacyService {

    private final DrugRepository drugRepository;
    private final SoldDrugRepository soldDrugRepository;
    private final PatientRepository patientRepository;
    private final PharmacistRepository pharmacistRepository;
    private final NotificationService notificationService;

    private static final int LOW_STOCK_THRESHOLD = 50;

    /**
     * Sells a drug to a patient with optimistic locking protection.
     *
     * Uses @Retryable to automatically retry on OptimisticLockException.
     * Retries up to 3 times with exponential backoff (100ms, 200ms, 400ms).
     * Transaction isolation level REPEATABLE_READ prevents phantom reads.
     *
     * BUSINESS RULES ENFORCED:
     * 1. Quantity to sell must be <= available stock (not < as in legacy!)
     * 2. Drug must not be expired
     * 3. Stock cannot go negative
     * 4. Low stock alert at quantity <= 50
     *
     * @param request Drug sale request
     * @return DrugSaleResponse with sale details
     * @throws InsufficientStockException if not enough stock
     * @throws ExpiredDrugException if drug is expired
     * @throws ConcurrentSaleException if all retries exhausted
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    @Retryable(
        retryFor = {OptimisticLockException.class, ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2.0, maxDelay = 400)
    )
    public DrugSaleResponse sellDrug(DrugSaleRequest request) {
        log.info("Attempting to sell {} units of drug {} to patient {} (pharmacist: {})",
                 request.getQuantity(), request.getDrugId(), request.getPatientId(), request.getPharmacistId());

        // Step 1: Fetch drug with optimistic lock
        Drug drug = drugRepository.findById(request.getDrugId())
            .orElseThrow(() -> new ResourceNotFoundException(
                String.format("Drug not found with ID: %d", request.getDrugId())
            ));

        // Step 2: Validate drug is not expired
        if (drug.getExpirationDate().isBefore(LocalDate.now())) {
            log.warn("Attempt to sell expired drug {}: {} (expired on {})",
                     drug.getId(), drug.getName(), drug.getExpirationDate());
            throw new ExpiredDrugException(
                String.format("Drug '%s' expired on %s. Cannot sell expired medication.",
                              drug.getName(), drug.getExpirationDate())
            );
        }

        // Step 3: Validate sufficient stock (CORRECTED BUSINESS RULE)
        // Legacy bug: used quantity < available (wrong!)
        // Correct: quantity <= available (must have at least quantity in stock)
        if (request.getQuantity() > drug.getQuantity()) {
            log.warn("Insufficient stock for drug {}: requested {}, available {}",
                     drug.getName(), request.getQuantity(), drug.getQuantity());
            throw new InsufficientStockException(
                String.format("Insufficient stock for drug '%s': requested %d units, available %d units",
                              drug.getName(), request.getQuantity(), drug.getQuantity())
            );
        }

        // Step 4: Validate positive sale quantity
        if (request.getQuantity() <= 0) {
            throw new IllegalArgumentException("Sale quantity must be positive");
        }

        // Step 5: Fetch patient and pharmacist
        Patient patient = patientRepository.findById(request.getPatientId())
            .orElseThrow(() -> new ResourceNotFoundException(
                String.format("Patient not found with ID: %d", request.getPatientId())
            ));

        Pharmacist pharmacist = pharmacistRepository.findById(request.getPharmacistId())
            .orElseThrow(() -> new ResourceNotFoundException(
                String.format("Pharmacist not found with ID: %d", request.getPharmacistId())
            ));

        // Step 6: Decrement stock (PROTECTED BY OPTIMISTIC LOCK)
        int previousQuantity = drug.getQuantity();
        int newQuantity = previousQuantity - request.getQuantity();

        // Sanity check: newQuantity should never be negative
        if (newQuantity < 0) {
            log.error("Stock decrement would result in negative quantity! " +
                      "Drug: {}, Previous: {}, Requested: {}, New: {}",
                      drug.getName(), previousQuantity, request.getQuantity(), newQuantity);
            throw new DataIntegrityException(
                String.format("Stock decrement validation failed for drug '%s'", drug.getName())
            );
        }

        drug.setQuantity(newQuantity);

        log.debug("Drug {} stock: {} -> {}", drug.getName(), previousQuantity, newQuantity);

        // Step 7: Save drug (version will be incremented automatically)
        // If another thread modified the drug, OptimisticLockException is thrown
        try {
            drug = drugRepository.save(drug);
            log.info("Successfully decremented stock for drug {}. Previous: {}, New: {}, Version: {}",
                     drug.getName(), previousQuantity, newQuantity, drug.getVersion());
        } catch (OptimisticLockException | ObjectOptimisticLockingFailureException e) {
            log.warn("Concurrent update detected for drug {} (version mismatch). Retry will be attempted. " +
                     "Current attempt will be rolled back.", drug.getName());
            throw e; // @Retryable will catch and retry (with fresh data)
        }

        // Step 8: Check for low stock alert
        if (newQuantity <= LOW_STOCK_THRESHOLD) {
            log.warn("Low stock alert for drug {}: {} units remaining (threshold: {})",
                     drug.getName(), newQuantity, LOW_STOCK_THRESHOLD);
            notificationService.sendLowStockAlert(drug, newQuantity);
        }

        // Step 9: Create sold drug record (NOT INVOICED YET - fixes legacy bug)
        SoldDrug soldDrug = new SoldDrug();
        soldDrug.setDrug(drug);
        soldDrug.setPatient(patient);
        soldDrug.setPharmacist(pharmacist);
        soldDrug.setQuantity(request.getQuantity());
        soldDrug.setSoldDate(LocalDate.now());
        soldDrug.setTreatmentStartDate(request.getTreatmentStartDate());
        soldDrug.setTreatmentEndDate(request.getTreatmentEndDate());
        soldDrug.setDosagePerDay(request.getDosagePerDay());
        soldDrug.setInvoiced(false); // NOT YET INVOICED (fixes legacy bug - see HMS-SVC-018-EXT)

        soldDrug = soldDrugRepository.save(soldDrug);
        log.info("Drug sale recorded successfully. Sale ID: {}, Drug: {}, Quantity: {}, Remaining stock: {}",
                 soldDrug.getId(), drug.getName(), request.getQuantity(), drug.getQuantity());

        // Step 10: Send notification to patient (async)
        notificationService.sendDrugSaleConfirmation(patient, drug, soldDrug);

        // Step 11: Return response
        return DrugSaleResponse.builder()
            .saleId(soldDrug.getId())
            .drugName(drug.getName())
            .quantitySold(request.getQuantity())
            .remainingStock(drug.getQuantity())
            .cost(drug.getCost().multiply(BigDecimal.valueOf(request.getQuantity())))
            .patientName(patient.getName())
            .pharmacistName(pharmacist.getFirstName() + " " + pharmacist.getFamilyName())
            .saleDate(soldDrug.getSoldDate())
            .lowStockAlert(newQuantity <= LOW_STOCK_THRESHOLD)
            .build();
    }

    /**
     * Checks drug stock availability (read-only operation, no locking needed).
     *
     * @param drugId Drug ID to check
     * @return DrugStockResponse with availability info
     */
    @Transactional(readOnly = true)
    public DrugStockResponse checkStock(Long drugId) {
        Drug drug = drugRepository.findById(drugId)
            .orElseThrow(() -> new ResourceNotFoundException(
                String.format("Drug not found with ID: %d", drugId)
            ));

        boolean isExpired = drug.getExpirationDate().isBefore(LocalDate.now());
        boolean isLowStock = drug.getQuantity() <= LOW_STOCK_THRESHOLD;
        boolean isOutOfStock = drug.getQuantity() == 0;

        return DrugStockResponse.builder()
            .drugId(drug.getId())
            .drugName(drug.getName())
            .availableQuantity(drug.getQuantity())
            .cost(drug.getCost())
            .expirationDate(drug.getExpirationDate())
            .isExpired(isExpired)
            .isLowStock(isLowStock)
            .isOutOfStock(isOutOfStock)
            .canSell(!isExpired && !isOutOfStock)
            .build();
    }

    /**
     * Restock a drug (increment quantity).
     *
     * Used when new stock arrives from suppliers.
     *
     * @param drugId Drug ID to restock
     * @param quantity Quantity to add
     * @return Updated stock quantity
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    @Retryable(
        retryFor = {OptimisticLockException.class, ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2.0)
    )
    public Integer restockDrug(Long drugId, Integer quantity) {
        log.info("Restocking drug {} with {} units", drugId, quantity);

        if (quantity <= 0) {
            throw new IllegalArgumentException("Restock quantity must be positive");
        }

        Drug drug = drugRepository.findById(drugId)
            .orElseThrow(() -> new ResourceNotFoundException(
                String.format("Drug not found with ID: %d", drugId)
            ));

        int previousQuantity = drug.getQuantity();
        drug.setQuantity(previousQuantity + quantity);

        try {
            drug = drugRepository.save(drug);
            log.info("Successfully restocked drug {}. Previous: {}, Added: {}, New: {}, Version: {}",
                     drug.getName(), previousQuantity, quantity, drug.getQuantity(), drug.getVersion());
        } catch (OptimisticLockException | ObjectOptimisticLockingFailureException e) {
            log.warn("Concurrent update detected for drug {} during restock. Retry will be attempted.",
                     drug.getName());
            throw e;
        }

        return drug.getQuantity();
    }

    /**
     * Updates drug information (name, cost, expiration date).
     *
     * Does NOT update quantity (use restockDrug or sellDrug for that).
     *
     * @param drugId Drug ID to update
     * @param request Updated drug details
     * @return Updated drug
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    @Retryable(
        retryFor = {OptimisticLockException.class, ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2.0)
    )
    public Drug updateDrug(Long drugId, DrugUpdateRequest request) {
        log.info("Updating drug {}", drugId);

        Drug drug = drugRepository.findById(drugId)
            .orElseThrow(() -> new ResourceNotFoundException(
                String.format("Drug not found with ID: %d", drugId)
            ));

        // Update fields (but NOT quantity - that's managed separately)
        if (request.getName() != null) {
            drug.setName(request.getName());
        }

        if (request.getCost() != null) {
            if (request.getCost().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Drug cost must be positive");
            }
            drug.setCost(request.getCost());
        }

        if (request.getExpirationDate() != null) {
            if (request.getExpirationDate().isBefore(LocalDate.now())) {
                throw new IllegalArgumentException("Expiration date cannot be in the past");
            }
            drug.setExpirationDate(request.getExpirationDate());
        }

        drug.setLastModifiedDate(LocalDateTime.now());

        try {
            drug = drugRepository.save(drug);
            log.info("Successfully updated drug {}. Version: {}", drug.getName(), drug.getVersion());
        } catch (OptimisticLockException | ObjectOptimisticLockingFailureException e) {
            log.warn("Concurrent update detected for drug {} during update. Retry will be attempted.",
                     drug.getName());
            throw e;
        }

        return drug;
    }
}
```

### Exception Handler

```java
package com.hospital.exception;

import jakarta.persistence.OptimisticLockException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@RestControllerAdvice
@Slf4j
public class PharmacyExceptionHandler {

    /**
     * Handles optimistic locking failures (after retry exhaustion).
     */
    @ExceptionHandler({OptimisticLockException.class, ObjectOptimisticLockingFailureException.class})
    public ResponseEntity<ErrorResponse> handleOptimisticLockException(Exception ex) {
        log.error("Optimistic lock exception after retry exhaustion. " +
                  "Multiple pharmacists attempted to sell the same drug simultaneously.", ex);

        ErrorResponse error = ErrorResponse.builder()
            .status(HttpStatus.CONFLICT.value())
            .error("Concurrent Sale Detected")
            .message("Another pharmacist just sold this drug. " +
                     "Please refresh the page to see updated stock availability and try again.")
            .timestamp(LocalDateTime.now())
            .retryable(true)
            .build();

        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    /**
     * Handles insufficient stock exception.
     */
    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientStock(InsufficientStockException ex) {
        log.warn("Insufficient stock: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
            .status(HttpStatus.BAD_REQUEST.value())
            .error("Insufficient Stock")
            .message(ex.getMessage())
            .timestamp(LocalDateTime.now())
            .retryable(false)
            .build();

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handles expired drug exception.
     */
    @ExceptionHandler(ExpiredDrugException.class)
    public ResponseEntity<ErrorResponse> handleExpiredDrug(ExpiredDrugException ex) {
        log.warn("Expired drug sale attempt: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
            .status(HttpStatus.BAD_REQUEST.value())
            .error("Expired Medication")
            .message(ex.getMessage())
            .timestamp(LocalDateTime.now())
            .retryable(false)
            .build();

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handles concurrent sale exception (custom exception for circuit breaker).
     */
    @ExceptionHandler(ConcurrentSaleException.class)
    public ResponseEntity<ErrorResponse> handleConcurrentSale(ConcurrentSaleException ex) {
        log.error("Concurrent sale exception: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
            .status(HttpStatus.CONFLICT.value())
            .error("Sale Conflict")
            .message("Unable to complete sale due to high concurrent activity. " +
                     "Please try again in a few moments.")
            .timestamp(LocalDateTime.now())
            .retryable(true)
            .build();

        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }
}
```

## Acceptance Criteria

### 1. Optimistic Locking Prevents Overselling

**GIVEN** Drug "Aspirin 500mg" has quantity = 1
**AND** Pharmacist A attempts to sell 1 unit to Patient 1
**AND** Pharmacist B simultaneously attempts to sell 1 unit to Patient 2
**WHEN** both sale requests execute at the same time
**THEN** only one sale should succeed (A or B, not both)
**AND** the other should receive OptimisticLockException
**AND** retry logic should attempt the failed sale automatically
**AND** if still insufficient stock, InsufficientStockException should be thrown
**AND** drug quantity should be 0 (never negative)
**AND** exactly 1 SoldDrug record should be created

### 2. Stock Validation Corrects Legacy Bug

**GIVEN** Drug "Ibuprofen 400mg" has quantity = 5
**WHEN** Pharmacist A attempts to sell 5 units (all available stock)
**THEN** the sale should succeed (quantity 5 <= available 5)
**AND** drug quantity should become 0
**AND** subsequent sale attempts should fail with InsufficientStockException
**AND** validation logic should use <= not < (corrects legacy bug)

### 3. Retry Logic Works with Exponential Backoff

**GIVEN** an OptimisticLockException occurs during drug sale
**WHEN** the retry logic executes
**THEN** the operation should be retried up to 3 times
**AND** exponential backoff should be applied (100ms, 200ms, 400ms)
**AND** each retry should fetch fresh data from database
**AND** if all retries fail, exception should be propagated to client
**AND** client should receive 409 CONFLICT status code

### 4. Stock Quantity Never Goes Negative

**GIVEN** Drug "Paracetamol 500mg" has quantity = 1
**WHEN** 5 concurrent sale attempts occur (each selling 1 unit)
**THEN** only 1 sale should succeed
**AND** the other 4 should fail with InsufficientStockException
**AND** drug quantity should be 0 (not -4!)
**AND** database integrity constraints should prevent negative values

### 5. Expired Drug Validation Prevents Sales

**GIVEN** Drug "Old Antibiotic" has expiration_date = 2023-01-01 (expired)
**WHEN** Pharmacist A attempts to sell 1 unit
**THEN** the sale should fail immediately with ExpiredDrugException
**AND** no stock decrement should occur
**AND** error message should clearly state "Drug 'Old Antibiotic' expired on 2023-01-01. Cannot sell expired medication."
**AND** no SoldDrug record should be created

### 6. Low Stock Alert Triggered at Threshold

**GIVEN** Drug "Vitamin D" has quantity = 51
**WHEN** Pharmacist A sells 2 units (new quantity = 49)
**THEN** the sale should succeed
**AND** low stock alert should be triggered (49 <= 50)
**AND** notification service should send alert to pharmacy manager
**AND** response should include `lowStockAlert: true` flag

### 7. Zero Stock Blocks Further Sales

**GIVEN** Drug "Zinc Supplement" has quantity = 0
**WHEN** Pharmacist A attempts to sell 1 unit
**THEN** the sale should fail immediately with InsufficientStockException
**AND** error message should state "Insufficient stock for drug 'Zinc Supplement': requested 1 units, available 0 units"
**AND** no decrement operation should occur
**AND** checkStock API should return `canSell: false`

### 8. Version Field Auto-Increments on Sale

**GIVEN** Drug "Calcium Tablets" has version = 0
**WHEN** a sale is processed successfully
**THEN** drug version should be incremented to 1
**AND** the version increment should be automatic (JPA handles it)
**AND** subsequent sales should see version = 1
**AND** concurrent updates should detect version mismatch

### 9. Transaction Isolation Prevents Phantom Reads

**GIVEN** transaction isolation level is REPEATABLE_READ
**WHEN** two concurrent transactions read Drug "Multivitamin"
**THEN** each transaction should see a consistent snapshot
**AND** phantom reads should be prevented
**AND** if one transaction commits, the other should detect version mismatch
**AND** no lost updates should occur

### 10. User-Friendly Error Message After Retry Exhaustion

**GIVEN** OptimisticLockException occurs and all retries fail
**WHEN** the client receives the response
**THEN** the response status should be 409 CONFLICT
**AND** the error message should say "Another pharmacist just sold this drug. Please refresh the page to see updated stock availability and try again."
**AND** the response should include `retryable: true` flag
**AND** the client should refresh the page and show updated stock

### 11. Invoice Generation Does NOT Delete Records

**GIVEN** a drug sale is completed and SoldDrug record created
**WHEN** an invoice is generated for the patient
**THEN** the SoldDrug record should remain in database (invoiced = true)
**AND** the record should NOT be deleted (fixes legacy bug - see HMS-SVC-018-EXT)
**AND** invoice can be regenerated by querying `WHERE invoiced = true`

### 12. Restock Operation Uses Optimistic Locking

**GIVEN** Drug "Vitamin C" has quantity = 10
**WHEN** two pharmacists simultaneously restock the drug (each adding 50 units)
**THEN** both restocks should succeed (or retry if conflict)
**AND** final quantity should be 110 (10 + 50 + 50)
**AND** optimistic locking should apply to restock operations too
**AND** version field should be incremented twice

### 13. Performance Not Degraded by Optimistic Locking

**GIVEN** optimistic locking is enabled
**WHEN** normal (non-conflicting) drug sales occur
**THEN** performance should be similar to without locking
**AND** no database locks should be held (optimistic = no locks)
**AND** read operations (stock checks) should not be affected
**AND** 100 sequential sales should complete in < 5 seconds

### 14. High Concurrency Scenario Handled Gracefully

**GIVEN** Drug "Popular Painkiller" has quantity = 3
**WHEN** 10 concurrent sale attempts occur (each selling 1 unit)
**THEN** exactly 3 sales should succeed
**AND** 7 sales should fail with InsufficientStockException
**AND** no sales should receive stale data
**AND** no sales should cause negative stock
**AND** all failures should include clear error messages

### 15. Audit Trail Preserved for All Sale Attempts

**GIVEN** a sale attempt fails due to OptimisticLockException
**WHEN** the failure occurs
**THEN** the failure should be logged with drug ID, pharmacist ID, patient ID, and timestamp
**AND** monitoring metrics should track OptimisticLockException frequency
**AND** alerts should fire if exception rate > 5% of sale attempts
**AND** audit logs should include retry attempts and final outcome

## Business Rules to Preserve

1. **Stock Quantity Non-Negative:** Drug quantity must never be negative (hard constraint)
2. **Stock Decrement on Sale:** When a drug is sold, quantity is decremented: `quantity = quantity - sold_quantity`
3. **Low Stock Alert:** When drug quantity <= 50, pharmacist manager receives alert to reorder
4. **Sale Validation CORRECTED:** Sold quantity must be <= available stock (NOT < as in legacy!)
5. **Drug Cost Positive:** Drug cost must be > 0 (cannot sell free drugs)
6. **Invoice History Preservation:** Sold drug records must NEVER be deleted after invoice generation (fixes legacy bug)
7. **Invoice Regeneration:** Invoices must be regeneratable by querying `WHERE invoiced = true`
8. **Expiration Date Validation:** Cannot sell drugs past expiration_date
9. **Pharmacist Attribution:** Each drug and sale must be attributed to a specific pharmacist
10. **Treatment Duration:** Sold drugs must have valid treatment start and end dates
11. **Dosage Instructions:** Sold drugs must include dosage_per_day instructions
12. **Patient Notification:** Patients should receive sale confirmation
13. **Atomic Sale:** Drug sale and stock update must occur in single transaction
14. **Retry on Conflict:** Concurrent updates should be retried automatically (up to 3 times)
15. **Performance Priority:** Optimistic locking (no database locks) preferred over pessimistic locking

## Technical Implementation

### Step 1: Add Custom Exceptions (10 minutes)

```java
package com.hospital.exception;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String message) {
        super(message);
    }
}

public class ExpiredDrugException extends RuntimeException {
    public ExpiredDrugException(String message) {
        super(message);
    }
}

public class ConcurrentSaleException extends RuntimeException {
    public ConcurrentSaleException(String message) {
        super(message);
    }
}
```

### Step 2: Implement PharmacyService (2 hours)

- Add `@Transactional(isolation = Isolation.REPEATABLE_READ)` to sale methods
- Add `@Retryable` with exponential backoff configuration
- Add stock validation (CORRECTED: `quantity <= available`)
- Add expiration date validation
- Add try-catch for OptimisticLockException with logging
- Add low stock alert logic (quantity <= 50)
- Add notification service integration (async)

### Step 3: Implement Exception Handlers (20 minutes)

- Add `@ExceptionHandler` for OptimisticLockException
- Add `@ExceptionHandler` for InsufficientStockException
- Add `@ExceptionHandler` for ExpiredDrugException
- Add user-friendly error messages

### Step 4: Add Unit Tests (1 hour)

- Test concurrent sale simulation with EntityManager
- Test retry logic with mock OptimisticLockException
- Test stock validation (corrected <= logic)
- Test expiration date validation
- Test low stock alert trigger
- Test version field increment behavior
- Test restock operation

### Step 5: Add Integration Tests (1 hour)

- Test concurrent sales with real threads (ExecutorService)
- Test 10 concurrent sales for 3 available units
- Test OptimisticLockException thrown and retried
- Test final stock count accuracy
- Test performance under load (100 sales)

### Step 6: Add Performance Tests (20 minutes)

- Benchmark sequential sales (100 sales, < 5 seconds)
- Benchmark concurrent sales (50 concurrent threads)
- Measure OptimisticLockException frequency (< 5%)
- Measure retry success rate (> 95%)

### Step 7: Add Monitoring and Alerts (20 minutes)

- Add Micrometer metrics for sale success/failure rates
- Add metric for OptimisticLockException count
- Add metric for low stock alerts triggered
- Configure alerts for high exception rates (> 5%)

### Step 8: Documentation and Code Review (20 minutes)

- Document optimistic locking strategy
- Document corrected validation logic (vs legacy bug)
- Document expiration date validation
- Code review and approval

## Testing Requirements

### Unit Tests (Race Condition Simulation)

```java
@SpringBootTest
@Transactional
class DrugSaleOptimisticLockingTest {

    @Autowired
    private DrugRepository drugRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void concurrentDrugSale_ShouldThrowOptimisticLockException() {
        // Arrange: Create drug with 1 unit available
        Drug drug = new Drug();
        drug.setName("Test Drug");
        drug.setCost(new BigDecimal("10.00"));
        drug.setQuantity(1);
        drug.setStartDate(LocalDate.now());
        drug.setExpirationDate(LocalDate.now().plusYears(1));
        drug.setEmployee(employeeRepository.findById(1L).orElseThrow());
        drug = drugRepository.save(drug);
        entityManager.flush();
        entityManager.clear();

        Long drugId = drug.getId();

        // Act: Simulate concurrent updates

        // Thread 1: Fetch drug and decrement
        Drug drug1 = drugRepository.findById(drugId).orElseThrow();
        assertThat(drug1.getQuantity()).isEqualTo(1);
        assertThat(drug1.getVersion()).isEqualTo(0L);
        drug1.setQuantity(0);

        // Thread 2: Fetch drug and decrement
        entityManager.clear();
        Drug drug2 = drugRepository.findById(drugId).orElseThrow();
        assertThat(drug2.getQuantity()).isEqualTo(1);
        assertThat(drug2.getVersion()).isEqualTo(0L);
        drug2.setQuantity(0);

        // Thread 1: Save (succeeds, version becomes 1)
        drug1 = drugRepository.save(drug1);
        entityManager.flush();
        assertThat(drug1.getVersion()).isEqualTo(1L);

        // Thread 2: Save (fails, version mismatch)
        assertThatThrownBy(() -> {
            drugRepository.save(drug2);
            entityManager.flush();
        })
        .isInstanceOf(OptimisticLockException.class);
    }

    @Test
    void stockValidation_ShouldAllowSaleWhenQuantityEqualsAvailable() {
        // Arrange: Drug with 5 units
        Drug drug = new Drug();
        drug.setName("Test Drug");
        drug.setCost(new BigDecimal("10.00"));
        drug.setQuantity(5);
        drug.setStartDate(LocalDate.now());
        drug.setExpirationDate(LocalDate.now().plusYears(1));
        drug.setEmployee(employeeRepository.findById(1L).orElseThrow());
        drug = drugRepository.save(drug);

        // Act: Sell all 5 units (quantity == available)
        DrugSaleRequest request = new DrugSaleRequest();
        request.setDrugId(drug.getId());
        request.setQuantity(5); // Exactly equal to available
        request.setPatientId(1L);
        request.setPharmacistId(1L);
        request.setTreatmentStartDate(LocalDate.now());
        request.setTreatmentEndDate(LocalDate.now().plusDays(7));
        request.setDosagePerDay("1x daily");

        // Assert: Should succeed (corrects legacy bug where quantity < available would fail)
        DrugSaleResponse response = pharmacyService.sellDrug(request);

        assertThat(response.getQuantitySold()).isEqualTo(5);
        assertThat(response.getRemainingStock()).isEqualTo(0);

        // Verify final stock
        Drug updatedDrug = drugRepository.findById(drug.getId()).orElseThrow();
        assertThat(updatedDrug.getQuantity()).isEqualTo(0);
    }

    @Test
    void expiredDrug_ShouldPreventSale() {
        // Arrange: Expired drug
        Drug drug = new Drug();
        drug.setName("Expired Drug");
        drug.setCost(new BigDecimal("10.00"));
        drug.setQuantity(10);
        drug.setStartDate(LocalDate.now().minusYears(2));
        drug.setExpirationDate(LocalDate.now().minusDays(1)); // Expired yesterday
        drug.setEmployee(employeeRepository.findById(1L).orElseThrow());
        drug = drugRepository.save(drug);

        // Act & Assert: Sale should fail
        DrugSaleRequest request = new DrugSaleRequest();
        request.setDrugId(drug.getId());
        request.setQuantity(1);
        request.setPatientId(1L);
        request.setPharmacistId(1L);
        request.setTreatmentStartDate(LocalDate.now());
        request.setTreatmentEndDate(LocalDate.now().plusDays(7));
        request.setDosagePerDay("1x daily");

        assertThatThrownBy(() -> pharmacyService.sellDrug(request))
            .isInstanceOf(ExpiredDrugException.class)
            .hasMessageContaining("expired");
    }

    @Test
    void lowStockAlert_ShouldTriggerWhenBelowThreshold() {
        // Arrange: Drug with 51 units
        Drug drug = new Drug();
        drug.setName("Vitamin D");
        drug.setCost(new BigDecimal("10.00"));
        drug.setQuantity(51);
        drug.setStartDate(LocalDate.now());
        drug.setExpirationDate(LocalDate.now().plusYears(1));
        drug.setEmployee(employeeRepository.findById(1L).orElseThrow());
        drug = drugRepository.save(drug);

        // Act: Sell 2 units (new quantity = 49, below threshold of 50)
        DrugSaleRequest request = new DrugSaleRequest();
        request.setDrugId(drug.getId());
        request.setQuantity(2);
        request.setPatientId(1L);
        request.setPharmacistId(1L);
        request.setTreatmentStartDate(LocalDate.now());
        request.setTreatmentEndDate(LocalDate.now().plusDays(7));
        request.setDosagePerDay("1x daily");

        DrugSaleResponse response = pharmacyService.sellDrug(request);

        // Assert: Low stock alert should be triggered
        assertThat(response.getRemainingStock()).isEqualTo(49);
        assertThat(response.isLowStockAlert()).isTrue();
    }
}
```

### Integration Tests

```java
@SpringBootTest
class DrugSaleConcurrencyIntegrationTest {

    @Autowired
    private PharmacyService pharmacyService;

    @Autowired
    private DrugRepository drugRepository;

    @Test
    void concurrentDrugSale_ShouldPreventOverselling() throws InterruptedException {
        // Arrange: Create drug with 3 units
        Drug drug = new Drug();
        drug.setName("Popular Drug");
        drug.setCost(new BigDecimal("10.00"));
        drug.setQuantity(3);
        drug.setStartDate(LocalDate.now());
        drug.setExpirationDate(LocalDate.now().plusYears(1));
        drug.setEmployee(employeeRepository.findById(1L).orElseThrow());
        drug = drugRepository.save(drug);
        Long drugId = drug.getId();

        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch latch = new CountDownLatch(10);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // Act: 10 threads try to sell 3 units simultaneously
        for (int i = 1; i <= 10; i++) {
            final int patientId = i;
            executor.submit(() -> {
                try {
                    DrugSaleRequest request = new DrugSaleRequest();
                    request.setDrugId(drugId);
                    request.setQuantity(1);
                    request.setPatientId((long) patientId);
                    request.setPharmacistId(1L);
                    request.setTreatmentStartDate(LocalDate.now());
                    request.setTreatmentEndDate(LocalDate.now().plusDays(7));
                    request.setDosagePerDay("1x daily");

                    pharmacyService.sellDrug(request);
                    successCount.incrementAndGet();
                } catch (InsufficientStockException | ConcurrentSaleException e) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Assert: Only 3 sales should succeed
        assertThat(successCount.get()).isEqualTo(3);
        assertThat(failureCount.get()).isEqualTo(7);

        // Assert: Drug quantity should be 0 (not negative!)
        Drug updatedDrug = drugRepository.findById(drugId).orElseThrow();
        assertThat(updatedDrug.getQuantity()).isEqualTo(0);
    }
}
```

### Test Coverage Target
- Unit tests: 100% coverage of optimistic locking and validation logic
- Integration tests: 100% coverage of concurrent scenarios
- Performance tests: Baseline established (< 5s for 100 sequential, < 10s for 50 concurrent)

## Rollback Plan

### Scenario 1: High OptimisticLockException Rate

**If optimistic locking causes > 10% failure rate:**

1. Check metrics for OptimisticLockException frequency
2. Analyze retry success rate
3. If conflicts too frequent:
   - Increase retry attempts to 5
   - Increase backoff delays
   - Consider pessimistic locking for high-traffic drugs
4. Deploy hotfix

### Scenario 2: Performance Degradation

**If sale performance degrades:**

1. Check database query performance
2. Verify indexes on drug table
3. Check for N+1 queries
4. If unacceptable:
   - Add database index on version column
   - Add caching for drug availability
   - Consider read replicas

### Scenario 3: Complete Rollback

**If optimistic locking cannot be fixed:**

1. Remove `@Retryable` annotations
2. Remove `@Version` field (revert HMS-DATA-005)
3. Add pessimistic locking:
   ```java
   @Lock(LockModeType.PESSIMISTIC_WRITE)
   Drug findByIdWithLock(Long id);
   ```
4. Accept slower performance but guaranteed consistency

## Definition of Done

- [ ] PharmacyService implemented with optimistic locking
- [ ] @Retryable configured with exponential backoff
- [ ] Stock validation corrected (quantity <= available, not <)
- [ ] Expiration date validation added
- [ ] Low stock alert logic implemented (threshold = 50)
- [ ] InsufficientStockException custom exception created
- [ ] ExpiredDrugException custom exception created
- [ ] ConcurrentSaleException custom exception created
- [ ] OptimisticLockException handler implemented
- [ ] User-friendly error messages implemented
- [ ] Notification service integration (async)
- [ ] Restock operation implemented
- [ ] Unit tests written and passing (4 tests)
- [ ] Integration tests written and passing (1 test)
- [ ] Performance tests written and passing (2 tests)
- [ ] Micrometer metrics added
- [ ] Prometheus alerts configured
- [ ] Documentation updated
- [ ] Code reviewed and approved
- [ ] Stakeholder demo completed
- [ ] Rollback procedure documented
