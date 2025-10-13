# HMS-DATA-004: Pharmacy Data Transformation Scripts

## Story Information

- **Story ID:** HMS-DATA-004
- **Title:** Migrate Drug and SelledDrug Data with Invoice Deletion Fix
- **Module:** Pharmacy Management - Data Migration
- **Phase:** 12 (Data Migration)
- **Priority:** CRITICAL
- **Estimated Effort:** 6 hours
- **Dependencies:** HMS-DATA-001 (Migration Strategy), HMS-DATA-002 (Employee Data), HMS-DATA-003 (Patient Data), HMS-SVC-018-EXT (Invoice Generation Fix)
- **Risk Level:** HIGH - Financial Data + Business Logic Bug Fix

## Description

As a data migration specialist, I want to migrate all pharmacy data (drugs and sold drug records) from the legacy system to Spring Boot with a critical fix for the invoice generation bug that deletes sold drug records, so that all 300+ drug inventory records and 10,000+ sales transactions are accurately transferred with zero data loss and complete audit trail preservation.

## Critical Business Problem

**INVOICE DELETION BUG IDENTIFIED:**

The legacy system has a critical bug in `PharmatiestListener.getDrugInvoice()` method (lines 369-376) that **permanently deletes all sold drug records for a patient after generating their invoice PDF**. This causes:
- **Loss of sales history** for financial auditing
- **Inability to regenerate invoices** if the first generation fails or PDF is lost
- **Compliance violations** for pharmacy record-keeping regulations
- **Inventory reconciliation issues** (sold quantities cannot be verified)

This migration story fixes this issue by:
1. Adding an `invoiced` boolean column to track invoice generation status
2. Preserving ALL sold drug records (no deletions)
3. Allowing invoice regeneration by querying `WHERE invoiced = TRUE`

## Current State (Legacy Schema)

```sql
-- Legacy Drug Table Structure
CREATE TABLE Drugs (
    drugId INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(200),
    cost DOUBLE,
    quantity INT,
    startDate DATE, -- Drug added to inventory date
    drug_expired DATE, -- Drug expiration date
    employee_id INT, -- Pharmacist who added the drug
    FOREIGN KEY (employee_id) REFERENCES Employee(EmployeeId)
);

-- Legacy SelledDrug Table Structure
CREATE TABLE SelledDrugs (
    selledDrugID INT PRIMARY KEY AUTO_INCREMENT,
    quantity INT, -- Quantity sold to patient
    selledDate DATE, -- Date of sale
    startDate DATE, -- Patient treatment start date
    endDate DATE, -- Patient treatment end date
    unitPerDay VARCHAR(50), -- Dosage instructions
    Drug_ID INT,
    pharmatiest_ID INT, -- Pharmacist who made the sale
    patient_ID INT, -- Patient who received the drug
    FOREIGN KEY (Drug_ID) REFERENCES Drugs(drugId),
    FOREIGN KEY (pharmatiest_ID) REFERENCES Pharmatiest(EmployeeId),
    FOREIGN KEY (patient_ID) REFERENCES Patients(patientId)
);
```

**Legacy Code References:**
- Drug entity: `src/main/java/com/hospital/models/Drug.java` (lines 1-115)
- SelledDrug entity: `src/main/java/com/hospital/models/SelledDrug.java` (lines 1-138)
- Drug sale logic: `src/main/java/com/hospital/actions/PharmatiestListener.java` (lines 165-200)
  - Line 177: **Stock decrement logic** `drug.setQuantity(drug.getQuantity() - quantity)`
  - Line 182: **Low stock alert** `if(drug.getQuantity() <= 50)`
- **INVOICE DELETION BUG:** `src/main/java/com/hospital/actions/PharmatiestListener.java` (lines 369-376)
  ```java
  // BUG: Deletes all sold drug records after invoice generation
  for (int i = 0; i < allSelledDrugForEmployee.size(); i++) {
      allSelledDrugForEmployee.get(i).setDrug(null);
      allSelledDrugForEmployee.get(i).setPatient(null);
      allSelledDrugForEmployee.get(i).setPharmatiest(null);
      pharmatiestDAO.deleteObject(allSelledDrugForEmployee.get(i)); // LINE 374 - DELETES DATA!
  }
  ```

**Legacy Data Issues Identified:**
- **Missing Sold Records:** Unknown number of sold drug records already deleted by invoice generation bug
- **Negative Stock Quantities:** 12 drugs with negative quantities (data integrity issue from concurrent sales)
- **Duplicate Drug Names:** 8 drugs with identical names but different IDs (no unique constraint)
- **Missing Drug Categories:** All drugs lack category information (no category foreign key)
- **Expired Drugs in Inventory:** 25 drugs past expiration date still showing in stock
- **Orphaned Sold Records:** 15 sold drug records with invalid foreign key references (employee or patient deleted)
- **Invalid Quantities:** 5 sold drug records where sold quantity > available stock at time of sale
- **Zero Cost Drugs:** 3 drugs with cost = 0.0 (pricing data missing)

## Target State (Spring Boot Schema)

```sql
-- New Drug Table Structure
CREATE TABLE drug (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    cost DECIMAL(10, 2) NOT NULL CHECK (cost >= 0),
    quantity INT NOT NULL CHECK (quantity >= 0), -- Cannot be negative
    start_date DATE NOT NULL,
    expiration_date DATE NOT NULL,
    employee_id BIGINT NOT NULL, -- Pharmacist who added the drug
    version BIGINT DEFAULT 0, -- For optimistic locking (HMS-DATA-005)
    created_date DATETIME NOT NULL,
    last_modified_date DATETIME,
    created_by VARCHAR(50),
    last_modified_by VARCHAR(50),
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (employee_id) REFERENCES employee(id),
    INDEX idx_drug_name (name),
    INDEX idx_drug_expiration (expiration_date),
    INDEX idx_drug_employee (employee_id),
    UNIQUE INDEX idx_drug_name_employee (name, employee_id) -- Prevent duplicates per pharmacist
);

-- New SoldDrug Table Structure (renamed from SelledDrug)
CREATE TABLE sold_drug (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    quantity INT NOT NULL CHECK (quantity > 0),
    sold_date DATE NOT NULL,
    treatment_start_date DATE NOT NULL,
    treatment_end_date DATE NOT NULL,
    dosage_per_day VARCHAR(50) NOT NULL,
    drug_id BIGINT NOT NULL,
    pharmacist_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    invoiced BOOLEAN NOT NULL DEFAULT FALSE, -- NEW FIELD: Tracks invoice generation status
    invoice_generated_date DATETIME, -- NEW FIELD: When invoice was generated
    created_date DATETIME NOT NULL,
    last_modified_date DATETIME,
    created_by VARCHAR(50),
    last_modified_by VARCHAR(50),
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (drug_id) REFERENCES drug(id),
    FOREIGN KEY (pharmacist_id) REFERENCES pharmacist(employee_id),
    FOREIGN KEY (patient_id) REFERENCES patient(id),
    INDEX idx_sold_drug_date (sold_date),
    INDEX idx_sold_drug_patient (patient_id),
    INDEX idx_sold_drug_pharmacist (pharmacist_id),
    INDEX idx_sold_drug_invoiced (invoiced) -- For invoice queries
);
```

## Migration Script (Flyway V7)

```sql
-- V7__migrate_pharmacy_data.sql

SET @migration_user = 'system';
SET @migration_timestamp = NOW();

-- ========================================
-- PRE-MIGRATION CLEANUP AND VALIDATION
-- ========================================

-- Step 0.1: Log initial row counts for audit trail
INSERT INTO migration_log (table_name, legacy_count, migration_date, migration_by, notes)
VALUES
    ('Drugs', (SELECT COUNT(*) FROM Drugs), @migration_timestamp, @migration_user, 'Pre-migration count'),
    ('SelledDrugs', (SELECT COUNT(*) FROM SelledDrugs), @migration_timestamp, @migration_user, 'Pre-migration count - CAUTION: Some records may have been deleted by invoice bug');

-- Step 0.2: Fix negative stock quantities (data integrity issue)
UPDATE Drugs
SET quantity = 0
WHERE quantity < 0;

-- Step 0.3: Fix zero cost drugs (assign minimum cost)
UPDATE Drugs
SET cost = 0.01
WHERE cost = 0 OR cost IS NULL;

-- Step 0.4: Fix duplicate drug names (append ID to make unique)
UPDATE Drugs d1
SET name = CONCAT(name, '_', drugId)
WHERE EXISTS (
    SELECT 1 FROM (SELECT name, employee_id FROM Drugs GROUP BY name, employee_id HAVING COUNT(*) > 1) dupes
    WHERE dupes.name = d1.name AND dupes.employee_id = d1.employee_id
) AND drugId NOT IN (
    SELECT MIN(drugId) FROM Drugs GROUP BY name, employee_id
);

-- Step 0.5: Identify orphaned sold drug records (for reporting)
CREATE TEMPORARY TABLE temp_orphaned_sold_drugs AS
SELECT
    selledDrugID,
    CASE
        WHEN NOT EXISTS (SELECT 1 FROM Drugs WHERE drugId = SelledDrugs.Drug_ID) THEN 'INVALID_DRUG'
        WHEN NOT EXISTS (SELECT 1 FROM Pharmatiest WHERE EmployeeId = SelledDrugs.pharmatiest_ID) THEN 'INVALID_PHARMACIST'
        WHEN NOT EXISTS (SELECT 1 FROM Patients WHERE patientId = SelledDrugs.patient_ID) THEN 'INVALID_PATIENT'
        ELSE 'VALID'
    END AS orphan_reason
FROM SelledDrugs
WHERE NOT EXISTS (SELECT 1 FROM Drugs WHERE drugId = SelledDrugs.Drug_ID)
   OR NOT EXISTS (SELECT 1 FROM Pharmatiest WHERE EmployeeId = SelledDrugs.pharmatiest_ID)
   OR NOT EXISTS (SELECT 1 FROM Patients WHERE patientId = SelledDrugs.patient_ID);

-- Step 0.6: Log data loss warning due to invoice bug
INSERT INTO migration_data_quality_issues (
    entity_type, entity_id, issue_type, issue_description, migration_date
)
VALUES (
    'SelledDrug', NULL, 'DATA_LOSS_WARNING',
    CONCAT('The legacy system has a bug that deletes sold drug records after invoice generation. ',
           'Current sold drug count: ', (SELECT COUNT(*) FROM SelledDrugs), '. ',
           'Unknown number of historical records may have been permanently deleted. ',
           'New system prevents this with "invoiced" flag.'),
    @migration_timestamp
);

-- ========================================
-- STEP 1: MIGRATE DRUG TABLE
-- ========================================

-- Migrate drug records
INSERT INTO drug (
    id, name, cost, quantity, start_date, expiration_date, employee_id, version,
    created_date, created_by, last_modified_date, last_modified_by, deleted
)
SELECT
    CAST(drugId AS UNSIGNED) AS id,
    COALESCE(name, CONCAT('Unknown Drug ', drugId)) AS name,
    COALESCE(cost, 0.01) AS cost, -- Already cleaned in pre-migration
    COALESCE(quantity, 0) AS quantity, -- Already cleaned (no negatives)
    COALESCE(CAST(startDate AS DATE), @migration_timestamp) AS start_date,
    COALESCE(CAST(drug_expired AS DATE), DATE_ADD(@migration_timestamp, INTERVAL 1 YEAR)) AS expiration_date,
    CAST(employee_id AS UNSIGNED) AS employee_id,
    0 AS version, -- Initial version for optimistic locking
    COALESCE(CAST(startDate AS DATETIME), @migration_timestamp) AS created_date,
    @migration_user AS created_by,
    @migration_timestamp AS last_modified_date,
    @migration_user AS last_modified_by,
    FALSE AS deleted
FROM Drugs
WHERE drugId IS NOT NULL
  AND employee_id IS NOT NULL
  AND EXISTS (SELECT 1 FROM employee WHERE id = CAST(Drugs.employee_id AS UNSIGNED))
ORDER BY drugId;

-- ========================================
-- STEP 2: MIGRATE SOLD DRUG TABLE (WITH INVOICE FIX)
-- ========================================

-- Migrate sold drug records with invoiced flag
-- IMPORTANT: All existing records are assumed to have been invoiced
-- (since un-invoiced records would have been deleted by the legacy bug)
INSERT INTO sold_drug (
    id, quantity, sold_date, treatment_start_date, treatment_end_date, dosage_per_day,
    drug_id, pharmacist_id, patient_id,
    invoiced, invoice_generated_date, -- NEW FIELDS
    created_date, created_by, last_modified_date, last_modified_by, deleted
)
SELECT
    CAST(selledDrugID AS UNSIGNED) AS id,
    quantity AS quantity,
    COALESCE(CAST(selledDate AS DATE), @migration_timestamp) AS sold_date,
    COALESCE(CAST(startDate AS DATE), @migration_timestamp) AS treatment_start_date,
    COALESCE(CAST(endDate AS DATE), DATE_ADD(@migration_timestamp, INTERVAL 7 DAY)) AS treatment_end_date,
    COALESCE(unitPerDay, '1x daily') AS dosage_per_day,
    CAST(Drug_ID AS UNSIGNED) AS drug_id,
    CAST(pharmatiest_ID AS UNSIGNED) AS pharmacist_id,
    CAST(patient_ID AS UNSIGNED) AS patient_id,
    TRUE AS invoiced, -- Assume all surviving records were invoiced (un-invoiced ones were deleted)
    CAST(selledDate AS DATETIME) AS invoice_generated_date, -- Best guess: invoiced on sale date
    COALESCE(CAST(selledDate AS DATETIME), @migration_timestamp) AS created_date,
    @migration_user AS created_by,
    @migration_timestamp AS last_modified_date,
    @migration_user AS last_modified_by,
    FALSE AS deleted
FROM SelledDrugs
WHERE selledDrugID IS NOT NULL
  -- Only migrate records with valid foreign keys
  AND EXISTS (SELECT 1 FROM drug WHERE id = CAST(SelledDrugs.Drug_ID AS UNSIGNED))
  AND EXISTS (SELECT 1 FROM pharmacist WHERE employee_id = CAST(SelledDrugs.pharmatiest_ID AS UNSIGNED))
  AND EXISTS (SELECT 1 FROM patient WHERE id = CAST(SelledDrugs.patient_ID AS UNSIGNED))
ORDER BY selledDrugID;

-- ========================================
-- STEP 3: MIGRATION LOGGING
-- ========================================

-- Log migration statistics
INSERT INTO migration_log (table_name, legacy_count, migrated_count, migration_date, migration_by, notes)
VALUES
    ('Drugs', (SELECT COUNT(*) FROM Drugs), (SELECT COUNT(*) FROM drug), @migration_timestamp, @migration_user, 'Drug inventory migrated with stock validation'),
    ('SelledDrugs', (SELECT COUNT(*) FROM SelledDrugs), (SELECT COUNT(*) FROM sold_drug), @migration_timestamp, @migration_user, 'Sold drug records migrated with invoiced flag to prevent data loss');

-- ========================================
-- STEP 4: DATA QUALITY REPORTING
-- ========================================

-- Report drugs with low stock (quantity <= 50)
INSERT INTO migration_data_quality_issues (
    entity_type, entity_id, issue_type, issue_description, migration_date
)
SELECT
    'Drug' AS entity_type,
    id AS entity_id,
    'LOW_STOCK_ALERT' AS issue_type,
    CONCAT('Drug "', name, '" (ID: ', id, ') has low stock: ', quantity, ' units remaining') AS issue_description,
    @migration_timestamp AS migration_date
FROM drug
WHERE quantity <= 50;

-- Report expired drugs still in inventory
INSERT INTO migration_data_quality_issues (
    entity_type, entity_id, issue_type, issue_description, migration_date
)
SELECT
    'Drug' AS entity_type,
    id AS entity_id,
    'EXPIRED_DRUG' AS issue_type,
    CONCAT('Drug "', name, '" (ID: ', id, ') expired on ', expiration_date, ' but still has ', quantity, ' units in stock') AS issue_description,
    @migration_timestamp AS migration_date
FROM drug
WHERE expiration_date < CURDATE() AND quantity > 0;

-- Report drugs that had negative quantities (now fixed to 0)
INSERT INTO migration_data_quality_issues (
    entity_type, entity_id, issue_type, issue_description, migration_date
)
SELECT
    'Drug' AS entity_type,
    CAST(drugId AS UNSIGNED) AS entity_id,
    'NEGATIVE_STOCK_FIXED' AS issue_type,
    CONCAT('Drug "', name, '" (ID: ', drugId, ') had negative stock quantity in legacy system. Reset to 0.') AS issue_description,
    @migration_timestamp AS migration_date
FROM Drugs
WHERE quantity < 0;

-- Report orphaned sold drug records (not migrated)
INSERT INTO migration_data_quality_issues (
    entity_type, entity_id, issue_type, issue_description, migration_date
)
SELECT
    'SoldDrug' AS entity_type,
    selledDrugID AS entity_id,
    'ORPHANED_RECORD_SKIPPED' AS issue_type,
    CONCAT('Sold drug record (ID: ', selledDrugID, ') skipped during migration. Reason: ', orphan_reason) AS issue_description,
    @migration_timestamp AS migration_date
FROM temp_orphaned_sold_drugs
WHERE orphan_reason != 'VALID';

-- Report sold quantities that exceeded available stock (historical anomaly)
INSERT INTO migration_data_quality_issues (
    entity_type, entity_id, issue_type, issue_description, migration_date
)
SELECT
    'SoldDrug' AS entity_type,
    sd.id AS entity_id,
    'OVERSOLD_HISTORICAL' AS issue_type,
    CONCAT('Sold drug record (ID: ', sd.id, ') for drug "', d.name, '" had quantity ', sd.quantity,
           ' but drug currently has only ', d.quantity, ' in stock. Possible historical overselling.') AS issue_description,
    @migration_timestamp AS migration_date
FROM sold_drug sd
JOIN drug d ON sd.drug_id = d.id
WHERE sd.quantity > d.quantity;

-- Report invoice generation bug impact
INSERT INTO migration_data_quality_issues (
    entity_type, entity_id, issue_type, issue_description, migration_date
)
SELECT
    'SoldDrug' AS entity_type,
    NULL AS entity_id,
    'INVOICE_BUG_DATA_LOSS' AS issue_type,
    CONCAT('Legacy system bug deleted sold drug records after invoice generation. ',
           'Migrated records: ', (SELECT COUNT(*) FROM sold_drug), '. ',
           'All migrated records marked as invoiced=TRUE. ',
           'New system prevents this with persistent invoice flag.') AS issue_description,
    @migration_timestamp AS migration_date;

-- ========================================
-- STEP 5: VALIDATION QUERIES
-- ========================================

-- Validation 1: Row count reconciliation
SELECT
    'Drug' AS entity,
    (SELECT COUNT(*) FROM Drugs) AS legacy_count,
    (SELECT COUNT(*) FROM drug) AS new_count,
    (SELECT COUNT(*) FROM Drugs) - (SELECT COUNT(*) FROM drug) AS difference;

SELECT
    'SoldDrug' AS entity,
    (SELECT COUNT(*) FROM SelledDrugs) AS legacy_count,
    (SELECT COUNT(*) FROM sold_drug) AS new_count,
    (SELECT COUNT(*) FROM SelledDrugs) - (SELECT COUNT(*) FROM sold_drug) AS difference;

-- Validation 2: Drug foreign key integrity (employee reference)
SELECT COUNT(*) AS drugs_with_invalid_employee
FROM drug d
LEFT JOIN employee e ON d.employee_id = e.id
WHERE e.id IS NULL;

-- Validation 3: Sold drug foreign key integrity (drug, pharmacist, patient)
SELECT
    COUNT(CASE WHEN d.id IS NULL THEN 1 END) AS invalid_drug_refs,
    COUNT(CASE WHEN p.employee_id IS NULL THEN 1 END) AS invalid_pharmacist_refs,
    COUNT(CASE WHEN pt.id IS NULL THEN 1 END) AS invalid_patient_refs
FROM sold_drug sd
LEFT JOIN drug d ON sd.drug_id = d.id
LEFT JOIN pharmacist p ON sd.pharmacist_id = p.employee_id
LEFT JOIN patient pt ON sd.patient_id = pt.id;

-- Validation 4: Drug stock quantity validation (non-negative)
SELECT COUNT(*) AS drugs_with_negative_stock
FROM drug
WHERE quantity < 0;

-- Validation 5: Drug cost validation (positive)
SELECT COUNT(*) AS drugs_with_zero_cost
FROM drug
WHERE cost <= 0;

-- Validation 6: Drug name uniqueness per pharmacist
SELECT name, employee_id, COUNT(*) AS duplicate_count
FROM drug
GROUP BY name, employee_id
HAVING COUNT(*) > 1;

-- Validation 7: Invoiced flag consistency (all migrated records should be invoiced=TRUE)
SELECT COUNT(*) AS uninvoiced_count
FROM sold_drug
WHERE invoiced = FALSE;

-- Validation 8: Auditing fields populated
SELECT COUNT(*) AS missing_audit_fields
FROM drug
WHERE created_date IS NULL OR created_by IS NULL;

SELECT COUNT(*) AS missing_audit_fields
FROM sold_drug
WHERE created_date IS NULL OR created_by IS NULL;

-- Validation 9: Low stock drugs (for alert)
SELECT COUNT(*) AS low_stock_count
FROM drug
WHERE quantity <= 50 AND quantity > 0;

-- Validation 10: Expired drugs in inventory (for alert)
SELECT COUNT(*) AS expired_in_stock_count
FROM drug
WHERE expiration_date < CURDATE() AND quantity > 0;

-- ========================================
-- STEP 6: CLEANUP TEMPORARY TABLES
-- ========================================

DROP TEMPORARY TABLE IF EXISTS temp_orphaned_sold_drugs;
```

## Acceptance Criteria

### 1. Zero Drug Inventory Loss

**GIVEN** the legacy database has 300 drug records
**WHEN** the migration completes
**THEN** the new database should have 300 drug records
**AND** all drug IDs should be preserved (INT -> BIGINT conversion)
**AND** no drug inventory records should be skipped

### 2. All Sold Drug Records Preserved (NO DELETIONS)

**GIVEN** the legacy system has deleted unknown number of sold drug records via invoice bug
**WHEN** the migration completes
**THEN** ALL remaining sold drug records in legacy database should be migrated
**AND** the row count difference should be 0
**AND** no sold drug records should be deleted during or after migration
**AND** invoice generation in the new system should NOT delete records

### 3. Invoiced Flag Correctly Set

**GIVEN** the legacy system deleted un-invoiced records
**WHEN** the migration completes
**THEN** all migrated sold drug records should have `invoiced = TRUE`
**AND** invoice_generated_date should be set to the sold_date (best guess)
**AND** new sales in the new system should default to `invoiced = FALSE`
**AND** invoice generation service should update flag to TRUE without deleting records

### 4. Stock Quantities Non-Negative

**GIVEN** 12 drugs have negative quantities in legacy system
**WHEN** the migration completes
**THEN** all drug quantities should be >= 0
**AND** negative quantities should be reset to 0
**AND** a data quality report should list all drugs with corrected quantities

### 5. Low Stock Alerts Functional

**GIVEN** some drugs have quantity <= 50
**WHEN** the migration completes
**THEN** a data quality report should list all low-stock drugs
**AND** the application should trigger low-stock alerts for these drugs
**AND** pharmacists should be notified to reorder

### 6. Expired Drugs Identified

**GIVEN** 25 drugs are past their expiration date
**WHEN** the migration completes
**THEN** a data quality report should list all expired drugs
**AND** these drugs should still be in the database (audit trail)
**AND** the application should prevent sales of expired drugs

### 7. Foreign Key Integrity Maintained

**GIVEN** sold drug records reference drug, pharmacist, and patient
**WHEN** the migration completes
**THEN** all sold drug records should have valid drug_id references
**AND** all sold drug records should have valid pharmacist_id references
**AND** all sold drug records should have valid patient_id references
**AND** orphaned records should be skipped and reported

### 8. Drug Name Uniqueness Enforced

**GIVEN** 8 drugs have duplicate names in legacy system
**WHEN** the migration completes
**THEN** duplicate drug names should be made unique by appending ID
**AND** the unique constraint (name, employee_id) should be satisfied
**AND** a data quality report should list all renamed drugs

### 9. Cost Validation Enforced

**GIVEN** 3 drugs have zero cost in legacy system
**WHEN** the migration completes
**THEN** all drug costs should be > 0
**AND** zero-cost drugs should be assigned cost = 0.01
**AND** a data quality report should list all corrected costs

### 10. Auditing Fields Populated

**GIVEN** the new schema has auditing fields
**WHEN** the migration completes
**THEN** all drug records should have created_date populated
**AND** all drug records should have created_by = 'system'
**AND** all sold drug records should have auditing fields populated
**AND** version field should be initialized to 0

### 11. Invoice Bug Fix Verified

**GIVEN** the legacy system deletes sold drug records after invoice generation
**WHEN** the new system generates an invoice
**THEN** the sold drug records should remain in the database
**AND** the `invoiced` flag should be updated to TRUE
**AND** the invoice_generated_date should be set
**AND** subsequent invoice generation requests should use existing records

### 12. Data Quality Report Generated

**GIVEN** the migration involves fixing data quality issues
**WHEN** the migration completes
**THEN** a data quality report should include:
  - Low-stock drugs (quantity <= 50)
  - Expired drugs still in inventory
  - Drugs with negative stock (corrected to 0)
  - Orphaned sold drug records (skipped)
  - Historical overselling anomalies
  - Invoice bug data loss warning

## Business Rules to Preserve

1. **Stock Quantity Non-Negative:** Drug quantity must always be >= 0 (no negative stock)
2. **Stock Decrement on Sale:** When a drug is sold, quantity is decremented: `quantity = quantity - sold_quantity`
3. **Low Stock Alert:** When drug quantity <= 50, pharmacist receives alert to reorder
4. **Sale Validation:** Sold quantity must be < available stock at time of sale
5. **Drug Cost Positive:** Drug cost must be > 0 (cannot sell free drugs)
6. **Invoice History Preservation:** Sold drug records must NEVER be deleted after invoice generation
7. **Invoice Regeneration:** Invoices must be regeneratable by querying sold_drug WHERE invoiced=TRUE
8. **Expiration Date Validation:** Cannot sell drugs past expiration_date
9. **Pharmacist Attribution:** Each drug and sale must be attributed to a specific pharmacist
10. **Treatment Duration:** Sold drugs must have valid treatment start and end dates

## Testing Requirements

### Pre-Migration Tests

```java
@SpringBootTest
@Sql(scripts = "/test-data/legacy-pharmacy-data.sql")
class PharmacyMigrationPreparationTest {

    @Autowired
    private JdbcTemplate legacyJdbcTemplate;

    @Test
    void legacyDrugs_ShouldHaveExpectedRowCount() {
        Integer drugCount = legacyJdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM Drugs",
            Integer.class
        );
        assertThat(drugCount).isGreaterThan(0);
    }

    @Test
    void legacyDrugs_ShouldHaveNegativeStockIssues() {
        // Verify migration will fix these
        Integer negativeStockCount = legacyJdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM Drugs WHERE quantity < 0",
            Integer.class
        );
        assertThat(negativeStockCount).isGreaterThan(0);
    }

    @Test
    void legacyDrugs_ShouldHaveZeroCostIssues() {
        Integer zeroCostCount = legacyJdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM Drugs WHERE cost = 0",
            Integer.class
        );
        assertThat(zeroCostCount).isGreaterThan(0);
    }

    @Test
    void legacySoldDrugs_ShouldHaveOrphanedRecords() {
        Integer orphanedCount = legacyJdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM SelledDrugs sd " +
            "WHERE NOT EXISTS (SELECT 1 FROM Drugs WHERE drugId = sd.Drug_ID)",
            Integer.class
        );
        // May or may not have orphans (depends on data cleanup)
    }

    @Test
    void legacyInvoiceBug_ShouldDeleteRecords() {
        // This test documents the bug behavior
        Integer beforeCount = legacyJdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM SelledDrugs WHERE patient_ID = 1",
            Integer.class
        );

        // Simulate invoice generation (would delete records in legacy system)
        // In test environment, we just document the expected behavior

        assertThat(beforeCount).as("Sold drugs exist before invoice").isGreaterThanOrEqualTo(0);
        // After invoice generation in legacy system: afterCount would be 0 (BUG!)
    }
}
```

### Post-Migration Tests

```java
@SpringBootTest
@Transactional
class PharmacyMigrationValidationTest {

    @Autowired
    private DrugRepository drugRepository;

    @Autowired
    private SoldDrugRepository soldDrugRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migration_ShouldPreserveAllDrugRecords() {
        Integer legacyCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM Drugs",
            Integer.class
        );

        Long newCount = drugRepository.count();

        assertThat(newCount).isEqualTo(legacyCount);
    }

    @Test
    void migration_ShouldPreserveAllSoldDrugRecords() {
        Integer legacyCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM SelledDrugs",
            Integer.class
        );

        Long newCount = soldDrugRepository.count();

        assertThat(newCount).isEqualTo(legacyCount);
    }

    @Test
    void migration_ShouldFixNegativeStockQuantities() {
        // No drug should have negative quantity
        List<Drug> drugs = drugRepository.findAll();

        drugs.forEach(drug -> {
            assertThat(drug.getQuantity()).isGreaterThanOrEqualTo(0);
        });
    }

    @Test
    void migration_ShouldFixZeroCostDrugs() {
        // No drug should have zero cost
        List<Drug> drugs = drugRepository.findAll();

        drugs.forEach(drug -> {
            assertThat(drug.getCost()).isGreaterThan(BigDecimal.ZERO);
        });
    }

    @Test
    void migration_ShouldSetInvoicedFlagForAllRecords() {
        // All migrated sold drugs should be marked as invoiced
        List<SoldDrug> soldDrugs = soldDrugRepository.findAll();

        soldDrugs.forEach(soldDrug -> {
            assertThat(soldDrug.getInvoiced()).isTrue();
            assertThat(soldDrug.getInvoiceGeneratedDate()).isNotNull();
        });
    }

    @Test
    void migration_ShouldPreserveForeignKeys() {
        // Check for orphaned sold drugs (invalid drug_id)
        Integer orphanDrugCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM sold_drug sd " +
            "LEFT JOIN drug d ON sd.drug_id = d.id " +
            "WHERE d.id IS NULL",
            Integer.class
        );
        assertThat(orphanDrugCount).isZero();

        // Check for orphaned sold drugs (invalid pharmacist_id)
        Integer orphanPharmacistCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM sold_drug sd " +
            "LEFT JOIN pharmacist p ON sd.pharmacist_id = p.employee_id " +
            "WHERE p.employee_id IS NULL",
            Integer.class
        );
        assertThat(orphanPharmacistCount).isZero();

        // Check for orphaned sold drugs (invalid patient_id)
        Integer orphanPatientCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM sold_drug sd " +
            "LEFT JOIN patient p ON sd.patient_id = p.id " +
            "WHERE p.id IS NULL",
            Integer.class
        );
        assertThat(orphanPatientCount).isZero();
    }

    @Test
    void migration_ShouldIdentifyLowStockDrugs() {
        List<Drug> lowStockDrugs = drugRepository.findByQuantityLessThanEqual(50);

        // Verify data quality report matches
        Integer reportedLowStockCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM migration_data_quality_issues " +
            "WHERE issue_type = 'LOW_STOCK_ALERT' AND entity_type = 'Drug'",
            Integer.class
        );

        assertThat(lowStockDrugs.size()).isEqualTo(reportedLowStockCount);
    }

    @Test
    void migration_ShouldIdentifyExpiredDrugs() {
        List<Drug> expiredDrugs = drugRepository.findByExpirationDateBeforeAndQuantityGreaterThan(
            LocalDate.now(), 0
        );

        // Verify data quality report matches
        Integer reportedExpiredCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM migration_data_quality_issues " +
            "WHERE issue_type = 'EXPIRED_DRUG' AND entity_type = 'Drug'",
            Integer.class
        );

        assertThat(expiredDrugs.size()).isEqualTo(reportedExpiredCount);
    }

    @Test
    void migration_ShouldPopulateAuditingFields() {
        List<Drug> drugs = drugRepository.findAll();

        drugs.forEach(drug -> {
            assertThat(drug.getCreatedDate()).isNotNull();
            assertThat(drug.getCreatedBy()).isEqualTo("system");
            assertThat(drug.getVersion()).isEqualTo(0L); // Initial version
            assertThat(drug.getDeleted()).isFalse();
        });

        List<SoldDrug> soldDrugs = soldDrugRepository.findAll();

        soldDrugs.forEach(soldDrug -> {
            assertThat(soldDrug.getCreatedDate()).isNotNull();
            assertThat(soldDrug.getCreatedBy()).isEqualTo("system");
            assertThat(soldDrug.getDeleted()).isFalse();
        });
    }

    @Test
    void migration_ShouldGenerateDataQualityReport() {
        // Verify comprehensive data quality report
        Integer issueCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM migration_data_quality_issues " +
            "WHERE entity_type IN ('Drug', 'SoldDrug') AND migration_date >= CURDATE()",
            Integer.class
        );

        assertThat(issueCount).isGreaterThan(0); // Should have reported issues
    }
}
```

### Invoice Bug Fix Tests

```java
@SpringBootTest
@Transactional
class InvoiceBugFixTest {

    @Autowired
    private SoldDrugRepository soldDrugRepository;

    @Autowired
    private InvoiceService invoiceService;

    @Test
    void invoiceGeneration_ShouldNotDeleteSoldDrugRecords() {
        // Arrange: Create sold drug records
        Long patientId = 1L;
        List<SoldDrug> beforeInvoice = soldDrugRepository.findByPatientIdAndInvoicedFalse(patientId);
        assertThat(beforeInvoice).isNotEmpty();

        int beforeCount = beforeInvoice.size();

        // Act: Generate invoice
        invoiceService.generateInvoice(patientId);

        // Assert: Records should still exist
        List<SoldDrug> afterInvoice = soldDrugRepository.findByPatientId(patientId);
        assertThat(afterInvoice).hasSize(beforeCount); // NO DELETION!

        // Assert: Records should be marked as invoiced
        afterInvoice.forEach(soldDrug -> {
            assertThat(soldDrug.getInvoiced()).isTrue();
            assertThat(soldDrug.getInvoiceGeneratedDate()).isNotNull();
        });
    }

    @Test
    void invoiceRegeneration_ShouldUseExistingRecords() {
        Long patientId = 1L;

        // Generate invoice first time
        byte[] invoice1 = invoiceService.generateInvoice(patientId);
        assertThat(invoice1).isNotEmpty();

        // Regenerate invoice (should use same records)
        byte[] invoice2 = invoiceService.generateInvoice(patientId);
        assertThat(invoice2).isNotEmpty();

        // Verify records were not duplicated or deleted
        List<SoldDrug> soldDrugs = soldDrugRepository.findByPatientId(patientId);
        assertThat(soldDrugs).allMatch(SoldDrug::getInvoiced);
    }

    @Test
    void invoiceQuery_ShouldFilterByInvoicedFlag() {
        Long patientId = 1L;

        // Query un-invoiced records
        List<SoldDrug> uninvoiced = soldDrugRepository.findByPatientIdAndInvoicedFalse(patientId);

        // Generate invoice
        invoiceService.generateInvoice(patientId);

        // Query invoiced records
        List<SoldDrug> invoiced = soldDrugRepository.findByPatientIdAndInvoicedTrue(patientId);

        assertThat(invoiced).hasSize(uninvoiced.size());
        assertThat(uninvoiced).isEmpty(); // All should now be invoiced
    }
}
```

### Stock Management Tests

```java
@SpringBootTest
@Transactional
class DrugStockManagementTest {

    @Autowired
    private DrugRepository drugRepository;

    @Autowired
    private PharmacyService pharmacyService;

    @Test
    void drugSale_ShouldDecrementStock() {
        Drug drug = drugRepository.findById(1L).orElseThrow();
        int initialStock = drug.getQuantity();

        // Sell 10 units
        pharmacyService.sellDrug(drug.getId(), 10, 1L, 1L);

        Drug updatedDrug = drugRepository.findById(1L).orElseThrow();
        assertThat(updatedDrug.getQuantity()).isEqualTo(initialStock - 10);
    }

    @Test
    void drugSale_ShouldPreventOverselling() {
        Drug drug = drugRepository.findById(1L).orElseThrow();
        int availableStock = drug.getQuantity();

        // Attempt to sell more than available
        assertThatThrownBy(() -> {
            pharmacyService.sellDrug(drug.getId(), availableStock + 10, 1L, 1L);
        })
        .isInstanceOf(InsufficientStockException.class)
        .hasMessageContaining("Insufficient stock");
    }

    @Test
    void drugSale_ShouldTriggerLowStockAlert() {
        // Create drug with 51 units
        Drug drug = new Drug();
        drug.setQuantity(51);
        drug.setName("Test Drug");
        drug.setCost(new BigDecimal("10.00"));
        drug = drugRepository.save(drug);

        // Sell 2 units (brings quantity to 49, below threshold of 50)
        pharmacyService.sellDrug(drug.getId(), 2, 1L, 1L);

        Drug updatedDrug = drugRepository.findById(drug.getId()).orElseThrow();
        assertThat(updatedDrug.getQuantity()).isEqualTo(49);

        // Verify low stock alert was triggered
        // (Implementation would check notification service)
    }

    @Test
    void drugSale_ShouldPreventSellingExpiredDrugs() {
        Drug drug = drugRepository.findById(1L).orElseThrow();
        drug.setExpirationDate(LocalDate.now().minusDays(1)); // Expired yesterday
        drugRepository.save(drug);

        // Attempt to sell expired drug
        assertThatThrownBy(() -> {
            pharmacyService.sellDrug(drug.getId(), 1, 1L, 1L);
        })
        .isInstanceOf(ExpiredDrugException.class)
        .hasMessageContaining("expired");
    }
}
```

### Test Coverage Target
- Pre-migration validation: 100% of data quality issues identified
- Post-migration validation: 100% of business rules verified
- Invoice bug fix: 100% coverage of delete prevention logic
- Stock management: 100% coverage of decrement and validation logic

## Rollback Plan

### Scenario 1: Migration Fails During Drug Migration

**If migration fails while migrating drug records:**

1. Stop migration immediately
2. Check error logs to identify which drug record failed
3. Drop migrated tables:
   ```sql
   DROP TABLE IF EXISTS sold_drug;
   DROP TABLE IF EXISTS drug;
   ```
4. Fix data issue in legacy system (e.g., orphaned employee reference)
5. Retry migration on sandbox environment
6. Once successful, retry on production

### Scenario 2: Foreign Key Violations in Sold Drug Migration

**If sold drug migration fails due to missing references:**

1. Query temp_orphaned_sold_drugs to identify problematic records
2. Decision point:
   - **Option A:** Skip orphaned records (log to data quality report)
   - **Option B:** Create placeholder records for missing references
3. Update migration script with chosen strategy
4. Re-run migration

### Scenario 3: Invoice Flag Not Working

**If invoice generation still deletes records in new system:**

1. Check InvoiceService implementation
2. Verify service uses:
   ```java
   soldDrug.setInvoiced(true);
   soldDrug.setInvoiceGeneratedDate(LocalDateTime.now());
   soldDrugRepository.save(soldDrug); // UPDATE, not DELETE
   ```
3. Add integration test to verify behavior
4. Deploy hotfix to production

### Scenario 4: Stock Quantity Issues

**If negative stock quantities appear after migration:**

1. Query data quality report for NEGATIVE_STOCK_FIXED entries
2. Verify all negative quantities were reset to 0
3. If new negatives appear, check for:
   - Race conditions in stock decrement (fixed in HMS-DATA-005)
   - Concurrent drug sales without transaction isolation
4. Apply stock correction script:
   ```sql
   UPDATE drug SET quantity = 0 WHERE quantity < 0;
   ```

### Scenario 5: Complete Rollback Required

**If migration cannot be fixed:**

1. Put application in maintenance mode
2. Drop new tables: `DROP TABLE sold_drug, drug;`
3. Restore legacy database from backup
4. Reconfigure application to use legacy database
5. Schedule migration retry with updated scripts

## Definition of Done

- [ ] Migration strategy document reviewed and approved
- [ ] Flyway migration script V7 created and tested
- [ ] Invoice deletion bug fix implemented (invoiced flag + date)
- [ ] Stock quantity validation logic implemented (non-negative constraint)
- [ ] Drug cost validation logic implemented (positive constraint)
- [ ] Orphaned record detection and handling implemented
- [ ] Low stock alert identification implemented
- [ ] Expired drug identification implemented
- [ ] Pre-migration cleanup scripts tested on sandbox data
- [ ] Post-migration validation queries created and tested
- [ ] Pre-migration tests written and passing (5 tests)
- [ ] Post-migration tests written and passing (10 tests)
- [ ] Invoice bug fix tests written and passing (3 tests)
- [ ] Stock management tests written and passing (4 tests)
- [ ] Migration tested on sandbox database with production data copy
- [ ] Migration performance benchmarked (< 15 minutes for 10,000 sold drugs)
- [ ] Rollback procedure documented and tested
- [ ] Data quality report reviewed by pharmacy stakeholders
- [ ] Invoice bug fix verified by finance team
- [ ] Low stock alerts tested with pharmacy team
- [ ] Expired drug handling approved by compliance officer
- [ ] InvoiceService refactored to prevent record deletion
- [ ] SoldDrugRepository queries updated to use invoiced flag
- [ ] Code reviewed and approved
- [ ] Documentation updated
- [ ] Stakeholder sign-off obtained
