# HMS-SVC-018-EXT: Drug Invoice Generation with Data Preservation

## Story Information

- **Story ID:** HMS-SVC-018-EXT
- **Title:** Fix Critical Invoice Deletion Bug - Preserve Sold Drug Records After Invoice Generation
- **Module:** Pharmacy Management
- **Phase:** 4 (Service Layer)
- **Priority:** CRITICAL
- **Estimated Effort:** 6 hours
- **Dependencies:** HMS-SVC-015 (Pharmacy Service), HMS-RPT-003 (Drug Invoice Report), HMS-DOM-019 (Drug Entity)
- **Risk Level:** HIGH - Data Loss Prevention

## Description

As a pharmacy manager, I want sold drug records to be preserved after invoice generation, so that I can maintain a complete audit trail, regenerate invoices, and comply with healthcare data retention regulations. The current legacy system **permanently deletes** all `SelledDrug` records after generating an invoice PDF, causing data loss and compliance violations.

## Current State (Legacy Code - CRITICAL BUG)

```java
// PharmatiestListener.java - lines 369-376
// ⚠️ CRITICAL BUG: This code DELETES transaction history after invoice generation!
private Object[] initializeBeanArray(SelledDrug selledDrug) {
    List<SelledDrug> allSelledDrugForEmployee = pharmatiestDAO
            .getAllSelledDrugForPatient(selledDrug.getPatient().getPatientId());

    // ... PDF generation logic (lines 332-367) ...

    // 🔥 DATA LOSS: Permanently delete all sold drug records after invoice generation
    for (int i = 0; i < allSelledDrugForEmployee.size(); i++) {
        allSelledDrugForEmployee.get(i).setDrug(null);
        allSelledDrugForEmployee.get(i).setPatient(null);
        allSelledDrugForEmployee.get(i).setPharmatiest(null);

        pharmatiestDAO.deleteObject(allSelledDrugForEmployee.get(i)); // ❌ DELETES RECORDS!
    }
    return patientDrugInvoices;
}

// getDrugInvoice() - lines 281-315
public void getDrugInvoice(HttpServletRequest request, HttpServletResponse response) throws IOException {
    int drugID = Integer.parseInt(request.getParameter("usdrug"));
    SelledDrug selledDrug = (SelledDrug) pharmatiestDAO.getObject(drugID, SelledDrug.class);

    // Generate PDF...
    JRDataSource dataSource = createReportDataSource(selledDrug); // Calls initializeBeanArray which DELETES data
    // ...
}
```

**Problems with Current Implementation:**

1. **Data Loss:** All `SelledDrug` records for a patient are permanently deleted after generating ONE invoice
2. **Audit Trail Violation:** Cannot track historical drug sales or regenerate past invoices
3. **Compliance Risk:** Healthcare regulations (HIPAA, FDA CFR Part 11) require transaction history retention
4. **Business Intelligence Loss:** Cannot analyze drug sales trends, pharmacist performance, or inventory patterns
5. **Financial Risk:** Cannot verify past transactions for accounting audits
6. **No Rollback:** Once deleted, data cannot be recovered (no soft delete)

## Target State (Spring Boot 3.3.x Solution)

```java
// SelledDrug.java - Add 'invoiced' flag
@Entity
@Table(name = "sold_drug")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"drug", "patient", "pharmacist"})
@EntityListeners(AuditingEntityListener.class)
public class SoldDrug {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "drug_id", nullable = false)
    @NotNull
    private Drug drug;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", nullable = false)
    @NotNull
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pharmacist_id", nullable = false)
    @NotNull
    private Pharmacist pharmacist;

    @NotNull
    @Positive
    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @NotNull
    @Column(name = "sold_date", nullable = false)
    private LocalDateTime soldDate;

    @Column(name = "unit_per_day", length = 50)
    private String unitPerDay;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    // 🔥 NEW: Invoice tracking field
    @Column(name = "invoiced", nullable = false)
    @Builder.Default
    private Boolean invoiced = false;

    @Column(name = "invoiced_date")
    private LocalDateTime invoicedDate;

    @Column(name = "invoiced_by", length = 50)
    private String invoicedBy;

    @Column(name = "invoice_number", length = 50)
    private String invoiceNumber;

    @CreatedDate
    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDateTime createdDate;

    @LastModifiedDate
    @Column(name = "last_modified_date")
    private LocalDateTime lastModifiedDate;
}

// PharmacyInvoiceService.java
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class PharmacyInvoiceService {

    private final SoldDrugRepository soldDrugRepository;
    private final InvoiceNumberGenerator invoiceNumberGenerator;
    private final JasperReportsService jasperReportsService;
    private final AuditLogger auditLogger;

    /**
     * Generate invoice for patient's uninvoiced drug purchases.
     * Marks records as invoiced WITHOUT deleting them.
     */
    public DrugInvoiceResponse generateDrugInvoice(Long patientId, String generatedBy) {
        log.debug("Generating drug invoice for patient ID: {}", patientId);

        // Get all UNINVOICED sold drugs for this patient
        List<SoldDrug> uninvoicedDrugs = soldDrugRepository.findByPatientIdAndInvoicedFalse(patientId);

        if (uninvoicedDrugs.isEmpty()) {
            throw new BusinessRuleViolationException("No uninvoiced drug sales found for patient ID: " + patientId);
        }

        // Generate unique invoice number
        String invoiceNumber = invoiceNumberGenerator.generateInvoiceNumber("DRG");

        // Calculate total cost
        double totalCost = uninvoicedDrugs.stream()
                .mapToDouble(sd -> sd.getDrug().getCost() * sd.getQuantity())
                .sum();

        // Prepare invoice data
        DrugInvoiceData invoiceData = DrugInvoiceData.builder()
                .invoiceNumber(invoiceNumber)
                .patientId(patientId)
                .patientName(uninvoicedDrugs.get(0).getPatient().getFullName())
                .soldDrugs(uninvoicedDrugs)
                .totalCost(totalCost)
                .generatedBy(generatedBy)
                .generatedDate(LocalDateTime.now())
                .build();

        // Generate PDF invoice
        byte[] pdfBytes = jasperReportsService.generateDrugInvoice(invoiceData);

        // 🔥 MARK AS INVOICED (instead of deleting)
        LocalDateTime invoicedDateTime = LocalDateTime.now();
        uninvoicedDrugs.forEach(soldDrug -> {
            soldDrug.setInvoiced(true);
            soldDrug.setInvoicedDate(invoicedDateTime);
            soldDrug.setInvoicedBy(generatedBy);
            soldDrug.setInvoiceNumber(invoiceNumber);
        });

        soldDrugRepository.saveAll(uninvoicedDrugs);

        log.info("Invoice {} generated for patient {}. Marked {} records as invoiced (NOT deleted)",
                invoiceNumber, patientId, uninvoicedDrugs.size());

        // Audit log
        auditLogger.logInvoiceGenerated(invoiceNumber, patientId, uninvoicedDrugs.size(), generatedBy);

        return DrugInvoiceResponse.builder()
                .invoiceNumber(invoiceNumber)
                .patientId(patientId)
                .totalCost(totalCost)
                .itemCount(uninvoicedDrugs.size())
                .pdfContent(pdfBytes)
                .build();
    }

    /**
     * Regenerate invoice for previously invoiced drugs (audit/reprint).
     * Does NOT modify existing records.
     */
    @Transactional(readOnly = true)
    public DrugInvoiceResponse regenerateInvoice(String invoiceNumber) {
        log.debug("Regenerating invoice: {}", invoiceNumber);

        List<SoldDrug> invoicedDrugs = soldDrugRepository.findByInvoiceNumber(invoiceNumber);

        if (invoicedDrugs.isEmpty()) {
            throw new ResourceNotFoundException("Invoice", "invoiceNumber", invoiceNumber);
        }

        double totalCost = invoicedDrugs.stream()
                .mapToDouble(sd -> sd.getDrug().getCost() * sd.getQuantity())
                .sum();

        DrugInvoiceData invoiceData = DrugInvoiceData.builder()
                .invoiceNumber(invoiceNumber)
                .patientId(invoicedDrugs.get(0).getPatient().getId())
                .patientName(invoicedDrugs.get(0).getPatient().getFullName())
                .soldDrugs(invoicedDrugs)
                .totalCost(totalCost)
                .generatedBy(invoicedDrugs.get(0).getInvoicedBy())
                .generatedDate(invoicedDrugs.get(0).getInvoicedDate())
                .reprint(true)
                .build();

        byte[] pdfBytes = jasperReportsService.generateDrugInvoice(invoiceData);

        log.info("Invoice {} regenerated (reprint). No data modification.", invoiceNumber);

        return DrugInvoiceResponse.builder()
                .invoiceNumber(invoiceNumber)
                .patientId(invoicedDrugs.get(0).getPatient().getId())
                .totalCost(totalCost)
                .itemCount(invoicedDrugs.size())
                .pdfContent(pdfBytes)
                .build();
    }
}

// SoldDrugRepository.java
public interface SoldDrugRepository extends JpaRepository<SoldDrug, Long> {

    // Find uninvoiced drugs for patient
    List<SoldDrug> findByPatientIdAndInvoicedFalse(Long patientId);

    // Find drugs by invoice number (for regeneration)
    List<SoldDrug> findByInvoiceNumber(String invoiceNumber);

    // Find all invoiced drugs for patient (audit trail)
    List<SoldDrug> findByPatientIdAndInvoicedTrue(Long patientId);

    // Find invoices by date range (reporting)
    @Query("SELECT sd FROM SoldDrug sd WHERE sd.invoicedDate BETWEEN :startDate AND :endDate")
    List<SoldDrug> findInvoicedBetweenDates(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );
}
```

## Acceptance Criteria

### 1. Invoice Generation Does NOT Delete Records

**GIVEN** a patient with 3 uninvoiced sold drug records
**WHEN** I generate an invoice for the patient
**THEN** all 3 records should still exist in the database
**AND** the `invoiced` flag should be set to `true` for all 3 records
**AND** the `invoiced_date` should be set to the current timestamp
**AND** the `invoiced_by` should be set to the username of the pharmacist
**AND** the `invoice_number` should be set to the generated invoice number

### 2. Only Uninvoiced Records Appear on New Invoices

**GIVEN** a patient with 2 uninvoiced records and 3 already invoiced records
**WHEN** I generate a new invoice
**THEN** the invoice should only include the 2 uninvoiced records
**AND** the 3 already invoiced records should NOT appear on the new invoice
**AND** only the 2 uninvoiced records should be marked as invoiced

### 3. Invoice Regeneration Does NOT Modify Data

**GIVEN** an invoice number "DRG-20250113-001" that was generated yesterday
**WHEN** I call regenerateInvoice("DRG-20250113-001")
**THEN** a PDF should be generated with the same data
**AND** NO database records should be modified
**AND** the invoice should be marked as "REPRINT"

### 4. Audit Trail Maintained

**GIVEN** sold drug records that have been invoiced
**WHEN** I query the audit trail
**THEN** I should see:
- Original sale date and pharmacist
- Invoice generation date and user
- Invoice number
- All drug and patient details

### 5. Data Retention Compliance

**GIVEN** sold drug records from 2 years ago
**WHEN** I query the database
**THEN** the records should still exist (not deleted)
**AND** I should be able to regenerate invoices from 2 years ago
**AND** the data should match the original invoice

### 6. Business Intelligence Queries Work

**GIVEN** invoiced sold drug records
**WHEN** I run analytics queries
**THEN** I can:
- Calculate total drug sales per pharmacist per month
- Identify most sold drugs
- Analyze patient drug purchase patterns
- Generate financial reports

### 7. Migration Path for Existing System

**GIVEN** the legacy system has been deleting records for years
**WHEN** the new system goes live
**THEN** going forward, all new sales should be preserved
**AND** invoicing should mark records as invoiced instead of deleting

### 8. Invoice Number Uniqueness

**GIVEN** multiple invoices generated on the same day
**WHEN** I check invoice numbers
**THEN** each invoice number should be unique
**AND** follow the format "DRG-YYYYMMDD-XXX" (e.g., "DRG-20250113-001")

### 9. Concurrent Invoice Generation

**GIVEN** two pharmacists generating invoices at the same time
**WHEN** they generate invoices for different patients
**THEN** both invoices should be generated successfully
**AND** invoice numbers should not collide
**AND** each invoice should include the correct uninvoiced records

### 10. Error Handling for No Uninvoiced Records

**GIVEN** a patient with all drug sales already invoiced
**WHEN** I attempt to generate a new invoice
**THEN** a BusinessRuleViolationException should be thrown
**AND** the error message should state "No uninvoiced drug sales found for patient ID: {id}"

### 11. Database Constraints Prevent Orphan Records

**GIVEN** the SoldDrug entity with foreign keys
**WHEN** I try to delete a Patient, Drug, or Pharmacist that has sold drug records
**THEN** the database should prevent the deletion (foreign key constraint)
**OR** the deletion should cascade appropriately with business rules

### 12. Performance: Invoice Generation < 2 seconds

**GIVEN** a patient with 50 uninvoiced drug sales
**WHEN** I generate an invoice
**THEN** the operation should complete in less than 2 seconds
**AND** the database should use an index on (patient_id, invoiced) for fast query

## Business Rules to Preserve/Fix

### Legacy Business Rules (Preserved):
1. **Invoice Aggregation:** Invoice should include ALL uninvoiced drug sales for a patient (not just one)
2. **Cost Calculation:** Total cost = SUM(drug.cost * soldDrug.quantity) for all items
3. **Patient Information:** Invoice includes patient demographics (name, address, blood group, etc.)
4. **Drug Details:** Invoice includes drug name, quantity, unit per day, start date, end date

### NEW Business Rules (Fixing the Bug):
5. **Data Preservation:** Sold drug records MUST NOT be deleted after invoice generation
6. **Invoice Flag:** Records marked as invoiced=true after invoice generation
7. **Invoice Number:** Each invoice gets a unique invoice number stored in all related records
8. **Audit Trail:** Invoice generation timestamp and user must be recorded
9. **Regeneration:** Previously invoiced records can be used to regenerate invoices (read-only)
10. **Idempotency:** Generating an invoice for the same patient multiple times should only include uninvoiced records

## Technical Implementation

### Database Migration (Flyway)

```sql
-- V4_8__add_invoice_tracking_to_sold_drug.sql

-- Add invoice tracking columns to sold_drug table
ALTER TABLE sold_drug
    ADD COLUMN invoiced BOOLEAN NOT NULL DEFAULT FALSE AFTER end_date,
    ADD COLUMN invoiced_date DATETIME DEFAULT NULL AFTER invoiced,
    ADD COLUMN invoiced_by VARCHAR(50) DEFAULT NULL AFTER invoiced_date,
    ADD COLUMN invoice_number VARCHAR(50) DEFAULT NULL AFTER invoiced_by;

-- Add index for performance (find uninvoiced drugs)
CREATE INDEX idx_sold_drug_patient_invoiced ON sold_drug(patient_id, invoiced);

-- Add index for invoice regeneration
CREATE INDEX idx_sold_drug_invoice_number ON sold_drug(invoice_number);

-- Add index for date range queries (reporting)
CREATE INDEX idx_sold_drug_invoiced_date ON sold_drug(invoiced_date);

-- Set existing records as invoiced=false (they cannot be invoiced retroactively since data is lost)
UPDATE sold_drug SET invoiced = FALSE WHERE invoiced IS NULL;

-- Add comment explaining the change
ALTER TABLE sold_drug COMMENT = 'Sold drug records - NEVER DELETE, mark as invoiced instead';
```

### DTOs

```java
// DrugInvoiceResponse.java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugInvoiceResponse {

    private String invoiceNumber;
    private Long patientId;
    private Double totalCost;
    private Integer itemCount;
    private byte[] pdfContent;
    private LocalDateTime generatedDate;
    private String generatedBy;
    private Boolean reprint;
}

// DrugInvoiceData.java (for Jasper Reports)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugInvoiceData {

    private String invoiceNumber;
    private Long patientId;
    private String patientName;
    private String patientAddress;
    private String patientPhone;
    private String patientEmail;
    private String patientGender;
    private String patientBloodGroup;
    private List<SoldDrug> soldDrugs;
    private Double totalCost;
    private LocalDateTime generatedDate;
    private String generatedBy;
    private Boolean reprint;
}

// GenerateInvoiceRequest.java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenerateInvoiceRequest {

    @NotNull(message = "Patient ID is required")
    private Long patientId;
}
```

### Invoice Number Generator

```java
package com.hospital.module.pharmacy.service;

import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class InvoiceNumberGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private final AtomicInteger counter = new AtomicInteger(1);
    private String currentDate = "";

    /**
     * Generate unique invoice number: {prefix}-YYYYMMDD-XXX
     * Example: DRG-20250113-001
     */
    public synchronized String generateInvoiceNumber(String prefix) {
        LocalDateTime now = LocalDateTime.now();
        String dateStr = now.format(DATE_FORMAT);

        // Reset counter if date changed
        if (!dateStr.equals(currentDate)) {
            currentDate = dateStr;
            counter.set(1);
        }

        int sequence = counter.getAndIncrement();
        return String.format("%s-%s-%03d", prefix, dateStr, sequence);
    }
}
```

## Testing Requirements

### Unit Tests

```java
@ExtendWith(MockitoExtension.class)
class PharmacyInvoiceServiceTest {

    @Mock
    private SoldDrugRepository soldDrugRepository;

    @Mock
    private InvoiceNumberGenerator invoiceNumberGenerator;

    @Mock
    private JasperReportsService jasperReportsService;

    @Mock
    private AuditLogger auditLogger;

    @InjectMocks
    private PharmacyInvoiceService pharmacyInvoiceService;

    @Test
    void generateDrugInvoice_ShouldMarkRecordsAsInvoiced_NotDelete() {
        // Arrange
        Long patientId = 1L;
        String generatedBy = "pharmacist1";

        Patient patient = Patient.builder().id(patientId).fullName("John Doe").build();
        Drug drug1 = Drug.builder().id(1L).name("Aspirin").cost(5.0).build();
        Drug drug2 = Drug.builder().id(2L).name("Ibuprofen").cost(10.0).build();

        SoldDrug soldDrug1 = SoldDrug.builder()
                .id(1L)
                .patient(patient)
                .drug(drug1)
                .quantity(10)
                .invoiced(false)
                .build();

        SoldDrug soldDrug2 = SoldDrug.builder()
                .id(2L)
                .patient(patient)
                .drug(drug2)
                .quantity(5)
                .invoiced(false)
                .build();

        List<SoldDrug> uninvoicedDrugs = Arrays.asList(soldDrug1, soldDrug2);

        when(soldDrugRepository.findByPatientIdAndInvoicedFalse(patientId))
                .thenReturn(uninvoicedDrugs);
        when(invoiceNumberGenerator.generateInvoiceNumber("DRG"))
                .thenReturn("DRG-20250113-001");
        when(jasperReportsService.generateDrugInvoice(any()))
                .thenReturn(new byte[]{1, 2, 3});

        // Act
        DrugInvoiceResponse response = pharmacyInvoiceService.generateDrugInvoice(patientId, generatedBy);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.getInvoiceNumber()).isEqualTo("DRG-20250113-001");
        assertThat(response.getTotalCost()).isEqualTo(100.0); // (5*10) + (10*5)
        assertThat(response.getItemCount()).isEqualTo(2);

        // Verify records were marked as invoiced (NOT deleted)
        verify(soldDrugRepository).saveAll(argThat(drugs -> {
            List<SoldDrug> savedDrugs = (List<SoldDrug>) drugs;
            return savedDrugs.size() == 2 &&
                   savedDrugs.stream().allMatch(SoldDrug::getInvoiced) &&
                   savedDrugs.stream().allMatch(sd -> sd.getInvoiceNumber().equals("DRG-20250113-001")) &&
                   savedDrugs.stream().allMatch(sd -> sd.getInvoicedBy().equals("pharmacist1"));
        }));

        // Verify NO delete operations
        verify(soldDrugRepository, never()).delete(any());
        verify(soldDrugRepository, never()).deleteAll(any());
        verify(soldDrugRepository, never()).deleteById(any());

        verify(auditLogger).logInvoiceGenerated("DRG-20250113-001", patientId, 2, generatedBy);
    }

    @Test
    void generateDrugInvoice_WithNoUninvoicedRecords_ShouldThrowException() {
        // Arrange
        Long patientId = 1L;
        when(soldDrugRepository.findByPatientIdAndInvoicedFalse(patientId))
                .thenReturn(Collections.emptyList());

        // Act & Assert
        assertThatThrownBy(() -> pharmacyInvoiceService.generateDrugInvoice(patientId, "pharmacist1"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("No uninvoiced drug sales found for patient ID: 1");

        verify(soldDrugRepository, never()).saveAll(any());
        verify(jasperReportsService, never()).generateDrugInvoice(any());
    }

    @Test
    void regenerateInvoice_ShouldNotModifyRecords() {
        // Arrange
        String invoiceNumber = "DRG-20250112-005";
        Patient patient = Patient.builder().id(1L).fullName("Jane Smith").build();
        Drug drug = Drug.builder().id(1L).name("Aspirin").cost(5.0).build();

        SoldDrug invoicedDrug = SoldDrug.builder()
                .id(1L)
                .patient(patient)
                .drug(drug)
                .quantity(10)
                .invoiced(true)
                .invoiceNumber(invoiceNumber)
                .invoicedBy("pharmacist1")
                .invoicedDate(LocalDateTime.of(2025, 1, 12, 10, 0))
                .build();

        when(soldDrugRepository.findByInvoiceNumber(invoiceNumber))
                .thenReturn(Collections.singletonList(invoicedDrug));
        when(jasperReportsService.generateDrugInvoice(any()))
                .thenReturn(new byte[]{1, 2, 3});

        // Act
        DrugInvoiceResponse response = pharmacyInvoiceService.regenerateInvoice(invoiceNumber);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.getInvoiceNumber()).isEqualTo(invoiceNumber);
        assertThat(response.getReprint()).isTrue();

        // Verify NO save operations (read-only)
        verify(soldDrugRepository, never()).save(any());
        verify(soldDrugRepository, never()).saveAll(any());
        verify(soldDrugRepository, never()).delete(any());
    }
}
```

### Integration Tests

```java
@SpringBootTest
@Transactional
class PharmacyInvoiceServiceIntegrationTest {

    @Autowired
    private PharmacyInvoiceService pharmacyInvoiceService;

    @Autowired
    private SoldDrugRepository soldDrugRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private DrugRepository drugRepository;

    @Autowired
    private PharmacistRepository pharmacistRepository;

    @Test
    void generateInvoice_EndToEnd_ShouldPreserveRecords() {
        // Arrange
        Patient patient = patientRepository.save(Patient.builder()
                .name("John")
                .familyName("Doe")
                .email("john@test.com")
                .build());

        Drug drug = drugRepository.save(Drug.builder()
                .name("Aspirin")
                .cost(5.0)
                .quantity(100)
                .build());

        Pharmacist pharmacist = pharmacistRepository.save(Pharmacist.builder()
                .firstName("Pharmacist")
                .email("pharmacist@test.com")
                .build());

        SoldDrug soldDrug = soldDrugRepository.save(SoldDrug.builder()
                .patient(patient)
                .drug(drug)
                .pharmacist(pharmacist)
                .quantity(10)
                .soldDate(LocalDateTime.now())
                .invoiced(false)
                .build());

        Long soldDrugId = soldDrug.getId();

        // Act
        DrugInvoiceResponse response = pharmacyInvoiceService.generateDrugInvoice(
                patient.getId(), "pharmacist1");

        // Assert
        assertThat(response.getInvoiceNumber()).isNotNull();

        // Verify record still exists (NOT deleted)
        SoldDrug updatedSoldDrug = soldDrugRepository.findById(soldDrugId).orElseThrow();
        assertThat(updatedSoldDrug).isNotNull();
        assertThat(updatedSoldDrug.getInvoiced()).isTrue();
        assertThat(updatedSoldDrug.getInvoiceNumber()).isEqualTo(response.getInvoiceNumber());
        assertThat(updatedSoldDrug.getInvoicedDate()).isNotNull();
        assertThat(updatedSoldDrug.getInvoicedBy()).isEqualTo("pharmacist1");
    }
}
```

### Test Coverage Target
- Unit Tests: 95%+ coverage
- Integration Tests: All critical paths (invoice generation, regeneration, error scenarios)

## Rollback Plan

### Scenario 1: Stakeholders Prefer Legacy Behavior (Delete Records)

**If business stakeholders insist on deleting records after invoicing:**

1. Add feature flag: `pharmacy.invoice.delete-after-generation=false` (default false)
2. Keep `invoiced` flag for audit trail
3. Add soft delete functionality:
   ```java
   if (deleteAfterInvoicing) {
       soldDrugs.forEach(sd -> sd.setDeleted(true));
   } else {
       soldDrugs.forEach(sd -> sd.setInvoiced(true));
   }
   ```
4. Document the decision as an Architectural Decision Record (ADR)
5. Add warning logs: "WARN: Sold drug records marked as deleted (audit trail compromised)"

### Scenario 2: Migration Causes Performance Issues

**If the new approach causes database performance problems:**

1. Add database indexes (already included in migration script)
2. Add caching for frequently accessed invoices (Redis)
3. Optimize queries with `@EntityGraph` to avoid N+1 queries
4. Archive old invoices (> 7 years) to separate table

### Scenario 3: Need to Rollback Code

**Emergency rollback procedure:**

1. Revert service code to use legacy approach (delete records)
2. Database migration is **backward compatible** (invoiced=false by default)
3. Existing invoiced records remain in database (safe to keep)
4. Resume deleting new records (degraded functionality)

## Definition of Done

- [ ] SoldDrug entity updated with `invoiced`, `invoiced_date`, `invoiced_by`, `invoice_number` fields
- [ ] Flyway migration script created and tested on staging database
- [ ] Database indexes added for (patient_id, invoiced) and (invoice_number)
- [ ] PharmacyInvoiceService.generateDrugInvoice() implemented (marks as invoiced, NOT deletes)
- [ ] PharmacyInvoiceService.regenerateInvoice() implemented (read-only)
- [ ] SoldDrugRepository query methods implemented
- [ ] InvoiceNumberGenerator component implemented with thread-safety
- [ ] Unit tests written with 95%+ coverage
- [ ] Integration tests written and passing
- [ ] Test case: Invoice generation does NOT delete records
- [ ] Test case: Regenerate invoice does NOT modify records
- [ ] Test case: Only uninvoiced records appear on new invoices
- [ ] Test case: No uninvoiced records throws exception
- [ ] Performance test: Invoice generation < 2 seconds for 50 items
- [ ] Database migration tested on staging environment
- [ ] Data integrity verified (no records deleted after migration)
- [ ] Code reviewed and approved by 2 senior developers
- [ ] Architectural Decision Record (ADR) created documenting the change
- [ ] Documentation updated with new invoicing behavior
- [ ] Stakeholders informed of data preservation change
- [ ] Audit trail queries verified working
- [ ] Business intelligence queries tested with preserved data
- [ ] Production deployment plan reviewed
- [ ] Rollback procedure documented and tested
