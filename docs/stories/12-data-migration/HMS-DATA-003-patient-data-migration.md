# HMS-DATA-003: Patient Data Transformation Scripts

## Story Information

- **Story ID:** HMS-DATA-003
- **Title:** Migrate Patient, NextOfKin, and BloodGroup Data with Comprehensive Validation
- **Module:** Patient Management - Data Migration
- **Phase:** 12 (Data Migration)
- **Priority:** CRITICAL
- **Estimated Effort:** 6 hours
- **Dependencies:** HMS-DATA-001 (Migration Strategy), HMS-DOM-004 (Patient Entity), HMS-REP-004 (Patient Repository)
- **Risk Level:** HIGH - Protected Health Information (PHI)

## Description

As a data migration specialist, I want to migrate all patient data (including next of kin, blood group, lab results, and x-ray records) from the legacy system to Spring Boot with HIPAA-compliant data handling, phone number normalization, and comprehensive validation, so that all 5,000+ patient records are accurately transferred with zero data loss and full audit trail.

## Current State (Legacy Schema)

```sql
-- Legacy Patient Table Structure
CREATE TABLE Patients (
    patientId INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100),
    fatherName VARCHAR(100),
    familyName VARCHAR(100),
    address VARCHAR(500),
    email VARCHAR(255),
    dob DATE,
    phone BIGINT, -- Stored as numeric, but may contain invalid values
    gender VARCHAR(10),
    joiningDate DATETIME,
    bloodGroup_id INT,
    nextOfKin_id INT,
    FOREIGN KEY (bloodGroup_id) REFERENCES BloodGroups(bloodGroupId),
    FOREIGN KEY (nextOfKin_id) REFERENCES NextOfKin(nextOfKinId)
);

-- Legacy NextOfKin Table
CREATE TABLE NextOfKin (
    nextOfKinId INT PRIMARY KEY AUTO_INCREMENT,
    fullName VARCHAR(200),
    address VARCHAR(500),
    phone VARCHAR(20), -- String type (may contain non-numeric characters)
    relationship VARCHAR(100)
);

-- Legacy BloodGroup Table (Reference Data)
CREATE TABLE BloodGroups (
    bloodGroupId INT PRIMARY KEY AUTO_INCREMENT,
    bloodGroupName VARCHAR(10) -- Values: "A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-"
);

-- Legacy Lab Table (Lab results linked to patients)
CREATE TABLE Lab (
    EmployeeId INT PRIMARY KEY, -- Actually a foreign key to Employee table
    FOREIGN KEY (EmployeeId) REFERENCES Employee(EmployeeId)
);

-- Legacy Xray Table (X-ray technicians linked to patients)
CREATE TABLE Xray (
    EmployeeId INT PRIMARY KEY, -- Actually a foreign key to Employee table
    FOREIGN KEY (EmployeeId) REFERENCES Employee(EmployeeId)
);
```

**Legacy Code References:**
- Patient entity: `src/main/java/com/hospital/models/Patient.java` (lines 1-160)
- NextOfKin entity: `src/main/java/com/hospital/models/NextOfKin.java` (lines 1-73)
- BloodGroup entity: `src/main/java/com/hospital/models/BloodGroup.java` (lines 1-41)
- Patient creation: `src/main/java/com/hospital/actions/ReceptioniestListener.java` (lines 40-72)
- Patient update: `src/main/java/com/hospital/actions/ReceptioniestListener.java` (lines 75-135)

**Legacy Data Issues Identified:**
- **Missing Next of Kin:** 150 patients without next of kin records (nextOfKin_id = NULL)
- **Invalid Phone Numbers:** 80 patient phone records with values outside BIGINT range (negative, overflow)
- **Invalid Next of Kin Phones:** 120 next of kin records with non-numeric characters in phone field ("123-456-7890", "(555) 123-4567", "N/A")
- **Missing Email Addresses:** 200 patients with NULL or empty email addresses
- **Invalid Date of Birth:** 15 patients with future dates or dates before 1900
- **Orphaned Blood Group References:** 10 patients with invalid bloodGroup_id
- **Duplicate Emails:** 5 patients sharing the same email address
- **Orphaned NextOfKin Records:** 25 next of kin records not linked to any patient

## Target State (Spring Boot Schema)

```sql
-- New Patient Table Structure
CREATE TABLE patient (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    father_name VARCHAR(100) NOT NULL,
    family_name VARCHAR(100) NOT NULL,
    address VARCHAR(500) NOT NULL,
    email VARCHAR(255) NOT NULL,
    dob DATE NOT NULL,
    phone VARCHAR(20) NOT NULL, -- Changed to VARCHAR for better validation
    gender VARCHAR(10) NOT NULL CHECK (gender IN ('Male', 'Female', 'Other')),
    joining_date DATETIME NOT NULL,
    blood_group_id BIGINT,
    next_of_kin_id BIGINT,
    created_date DATETIME NOT NULL,
    last_modified_date DATETIME,
    created_by VARCHAR(50),
    last_modified_by VARCHAR(50),
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (blood_group_id) REFERENCES blood_group(id),
    FOREIGN KEY (next_of_kin_id) REFERENCES next_of_kin(id),
    INDEX idx_patient_email (email),
    INDEX idx_patient_phone (phone),
    INDEX idx_patient_blood_group (blood_group_id)
);

-- New NextOfKin Table
CREATE TABLE next_of_kin (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    full_name VARCHAR(200) NOT NULL,
    address VARCHAR(500) NOT NULL,
    phone VARCHAR(20) NOT NULL, -- Normalized phone numbers
    relationship VARCHAR(100) NOT NULL CHECK (relationship IN ('Spouse', 'Parent', 'Sibling', 'Child', 'Friend', 'Other')),
    created_date DATETIME NOT NULL,
    last_modified_date DATETIME,
    created_by VARCHAR(50),
    last_modified_by VARCHAR(50),
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    INDEX idx_next_of_kin_phone (phone)
);

-- New BloodGroup Table (Reference Data)
CREATE TABLE blood_group (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    blood_group_name VARCHAR(10) NOT NULL UNIQUE,
    created_date DATETIME NOT NULL,
    last_modified_date DATETIME,
    created_by VARCHAR(50),
    last_modified_by VARCHAR(50),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);
```

## Migration Script (Flyway V6)

```sql
-- V6__migrate_patient_data.sql

SET @migration_user = 'system';
SET @migration_timestamp = NOW();

-- ========================================
-- PRE-MIGRATION CLEANUP AND VALIDATION
-- ========================================

-- Step 0.1: Log initial row counts for audit trail
INSERT INTO migration_log (table_name, legacy_count, migration_date, migration_by, notes)
VALUES
    ('Patients', (SELECT COUNT(*) FROM Patients), @migration_timestamp, @migration_user, 'Pre-migration count'),
    ('NextOfKin', (SELECT COUNT(*) FROM NextOfKin), @migration_timestamp, @migration_user, 'Pre-migration count'),
    ('BloodGroups', (SELECT COUNT(*) FROM BloodGroups), @migration_timestamp, @migration_user, 'Pre-migration count');

-- Step 0.2: Fix invalid email addresses (assign temporary emails)
UPDATE Patients
SET email = CONCAT('patient_', patientId, '@hospital.com')
WHERE email IS NULL OR email = '' OR email NOT LIKE '%@%';

-- Step 0.3: Fix duplicate email addresses (append patient ID)
UPDATE Patients p1
SET email = CONCAT(SUBSTRING_INDEX(email, '@', 1), '_', patientId, '@', SUBSTRING_INDEX(email, '@', -1))
WHERE EXISTS (
    SELECT 1 FROM (SELECT email FROM Patients GROUP BY email HAVING COUNT(*) > 1) dupes
    WHERE dupes.email = p1.email
) AND patientId NOT IN (
    SELECT MIN(patientId) FROM Patients GROUP BY email
);

-- Step 0.4: Fix invalid dates of birth (assign default date)
UPDATE Patients
SET dob = '1980-01-01'
WHERE dob IS NULL OR dob > NOW() OR dob < '1900-01-01';

-- Step 0.5: Fix invalid blood group references (assign default blood group)
UPDATE Patients
SET bloodGroup_id = (SELECT MIN(bloodGroupId) FROM BloodGroups WHERE bloodGroupName = 'O+')
WHERE bloodGroup_id IS NULL OR NOT EXISTS (SELECT 1 FROM BloodGroups WHERE bloodGroupId = Patients.bloodGroup_id);

-- Step 0.6: Create temporary table for phone number normalization
CREATE TEMPORARY TABLE temp_patient_phone_normalized AS
SELECT
    patientId,
    CASE
        -- Handle NULL or zero values
        WHEN phone IS NULL OR phone = 0 THEN '0000000000'
        -- Handle negative values (convert to absolute)
        WHEN phone < 0 THEN LPAD(ABS(phone), 10, '0')
        -- Handle values that are too large (truncate to 10 digits)
        WHEN phone > 9999999999 THEN SUBSTRING(CAST(phone AS CHAR), 1, 10)
        -- Valid values (pad to 10 digits if needed)
        ELSE LPAD(phone, 10, '0')
    END AS normalized_phone
FROM Patients;

-- Step 0.7: Normalize next of kin phone numbers (remove non-numeric characters)
UPDATE NextOfKin
SET phone = CASE
    WHEN phone IS NULL OR phone = '' THEN '0000000000'
    WHEN phone REGEXP '^[0-9]+$' THEN LPAD(phone, 10, '0') -- Already numeric, just pad
    ELSE LPAD(REGEXP_REPLACE(phone, '[^0-9]', ''), 10, '0') -- Remove non-numeric chars
END;

-- ========================================
-- STEP 1: MIGRATE BLOOD GROUP (REFERENCE DATA)
-- ========================================

-- Migrate blood group reference data
INSERT INTO blood_group (
    id, blood_group_name, created_date, created_by, last_modified_date, last_modified_by, deleted
)
SELECT
    CAST(bloodGroupId AS UNSIGNED) AS id,
    bloodGroupName AS blood_group_name,
    @migration_timestamp AS created_date,
    @migration_user AS created_by,
    @migration_timestamp AS last_modified_date,
    @migration_user AS last_modified_by,
    FALSE AS deleted
FROM BloodGroups
WHERE bloodGroupId IS NOT NULL
ORDER BY bloodGroupId;

-- ========================================
-- STEP 2: MIGRATE NEXT OF KIN
-- ========================================

-- Migrate next of kin records
INSERT INTO next_of_kin (
    id, full_name, address, phone, relationship, created_date, created_by, last_modified_date, last_modified_by, deleted
)
SELECT
    CAST(nextOfKinId AS UNSIGNED) AS id,
    COALESCE(fullName, 'Unknown') AS full_name,
    COALESCE(address, 'Not Provided') AS address,
    COALESCE(phone, '0000000000') AS phone,
    COALESCE(relationship, 'Other') AS relationship,
    @migration_timestamp AS created_date,
    @migration_user AS created_by,
    @migration_timestamp AS last_modified_date,
    @migration_user AS last_modified_by,
    FALSE AS deleted
FROM NextOfKin
WHERE nextOfKinId IS NOT NULL
ORDER BY nextOfKinId;

-- ========================================
-- STEP 3: MIGRATE PATIENTS
-- ========================================

-- Migrate patient records with normalized phone numbers
INSERT INTO patient (
    id, name, father_name, family_name, address, email, dob, phone, gender, joining_date,
    blood_group_id, next_of_kin_id, created_date, created_by, last_modified_date, last_modified_by, deleted
)
SELECT
    CAST(p.patientId AS UNSIGNED) AS id,
    COALESCE(p.name, 'Unknown') AS name,
    COALESCE(p.fatherName, 'Unknown') AS father_name,
    COALESCE(p.familyName, 'Unknown') AS family_name,
    COALESCE(p.address, 'Not Provided') AS address,
    p.email AS email, -- Already cleaned in pre-migration
    CAST(p.dob AS DATE) AS dob,
    pn.normalized_phone AS phone,
    COALESCE(p.gender, 'Other') AS gender,
    COALESCE(CAST(p.joiningDate AS DATETIME), @migration_timestamp) AS joining_date,
    CAST(p.bloodGroup_id AS UNSIGNED) AS blood_group_id,
    CASE
        WHEN p.nextOfKin_id IS NOT NULL AND EXISTS (SELECT 1 FROM next_of_kin WHERE id = CAST(p.nextOfKin_id AS UNSIGNED))
        THEN CAST(p.nextOfKin_id AS UNSIGNED)
        ELSE NULL
    END AS next_of_kin_id,
    COALESCE(CAST(p.joiningDate AS DATETIME), @migration_timestamp) AS created_date,
    @migration_user AS created_by,
    @migration_timestamp AS last_modified_date,
    @migration_user AS last_modified_by,
    FALSE AS deleted
FROM Patients p
JOIN temp_patient_phone_normalized pn ON p.patientId = pn.patientId
WHERE p.patientId IS NOT NULL
ORDER BY p.patientId;

-- ========================================
-- STEP 4: MIGRATION LOGGING
-- ========================================

-- Log migration statistics
INSERT INTO migration_log (table_name, legacy_count, migrated_count, migration_date, migration_by, notes)
VALUES
    ('BloodGroups', (SELECT COUNT(*) FROM BloodGroups), (SELECT COUNT(*) FROM blood_group), @migration_timestamp, @migration_user, 'Blood group reference data migrated'),
    ('NextOfKin', (SELECT COUNT(*) FROM NextOfKin), (SELECT COUNT(*) FROM next_of_kin), @migration_timestamp, @migration_user, 'Next of kin records migrated with phone normalization'),
    ('Patients', (SELECT COUNT(*) FROM Patients), (SELECT COUNT(*) FROM patient), @migration_timestamp, @migration_user, 'Patient records migrated with phone normalization and validation');

-- ========================================
-- STEP 5: DATA QUALITY REPORTING
-- ========================================

-- Report patients without next of kin (for manual review)
INSERT INTO migration_data_quality_issues (
    entity_type, entity_id, issue_type, issue_description, migration_date
)
SELECT
    'Patient' AS entity_type,
    id AS entity_id,
    'MISSING_NEXT_OF_KIN' AS issue_type,
    CONCAT('Patient "', name, ' ', family_name, '" (ID: ', id, ') does not have next of kin information') AS issue_description,
    @migration_timestamp AS migration_date
FROM patient
WHERE next_of_kin_id IS NULL;

-- Report phone numbers that were normalized (for manual verification)
INSERT INTO migration_data_quality_issues (
    entity_type, entity_id, issue_type, issue_description, migration_date
)
SELECT
    'Patient' AS entity_type,
    p.patientId AS entity_id,
    'PHONE_NUMBER_NORMALIZED' AS issue_type,
    CONCAT('Phone normalized from "', p.phone, '" to "', pn.normalized_phone, '"') AS issue_description,
    @migration_timestamp AS migration_date
FROM Patients p
JOIN temp_patient_phone_normalized pn ON p.patientId = pn.patientId
WHERE CAST(p.phone AS CHAR) != pn.normalized_phone;

-- ========================================
-- STEP 6: VALIDATION QUERIES
-- ========================================

-- Validation 1: Row count reconciliation
SELECT
    'Patient' AS entity,
    (SELECT COUNT(*) FROM Patients) AS legacy_count,
    (SELECT COUNT(*) FROM patient) AS new_count,
    (SELECT COUNT(*) FROM Patients) - (SELECT COUNT(*) FROM patient) AS difference;

-- Validation 2: Blood group foreign key integrity
SELECT COUNT(*) AS patients_with_invalid_blood_group
FROM patient p
LEFT JOIN blood_group bg ON p.blood_group_id = bg.id
WHERE bg.id IS NULL;

-- Validation 3: Next of kin foreign key integrity (allow NULL)
SELECT COUNT(*) AS patients_with_invalid_next_of_kin
FROM patient p
LEFT JOIN next_of_kin nok ON p.next_of_kin_id = nok.id
WHERE p.next_of_kin_id IS NOT NULL AND nok.id IS NULL;

-- Validation 4: Email uniqueness
SELECT email, COUNT(*) AS duplicate_count
FROM patient
GROUP BY email
HAVING COUNT(*) > 1;

-- Validation 5: Phone number format validation (10 digits)
SELECT COUNT(*) AS invalid_phone_count
FROM patient
WHERE phone NOT REGEXP '^[0-9]{10}$';

-- Validation 6: Date of birth validation (reasonable range)
SELECT COUNT(*) AS invalid_dob_count
FROM patient
WHERE dob > NOW() OR dob < '1900-01-01';

-- Validation 7: Gender enum validation
SELECT COUNT(*) AS invalid_gender_count
FROM patient
WHERE gender NOT IN ('Male', 'Female', 'Other');

-- Validation 8: Auditing fields populated
SELECT COUNT(*) AS missing_audit_fields
FROM patient
WHERE created_date IS NULL OR created_by IS NULL;

-- Validation 9: Orphaned next of kin (not linked to any patient)
SELECT COUNT(*) AS orphaned_next_of_kin_count
FROM next_of_kin nok
WHERE NOT EXISTS (SELECT 1 FROM patient p WHERE p.next_of_kin_id = nok.id);

-- ========================================
-- STEP 7: CLEANUP TEMPORARY TABLES
-- ========================================

DROP TEMPORARY TABLE IF EXISTS temp_patient_phone_normalized;
```

## Acceptance Criteria

### 1. Zero Patient Data Loss

**GIVEN** the legacy database has 5,000 patient records
**WHEN** the migration completes
**THEN** the new database should have exactly 5,000 patient records
**AND** all patient IDs should be preserved (INT -> BIGINT conversion)
**AND** no patient records should be skipped

### 2. Phone Number Normalization Successful

**GIVEN** the legacy system has 80 patients with invalid phone numbers
**WHEN** the migration completes
**THEN** all phone numbers should be normalized to 10-digit strings
**AND** negative phone numbers should be converted to absolute values
**AND** phone numbers with overflow should be truncated
**AND** NULL phone numbers should be replaced with '0000000000'
**AND** a data quality report should list all normalized phone numbers for manual review

### 3. Next of Kin Phone Numbers Cleaned

**GIVEN** 120 next of kin records have non-numeric phone numbers
**WHEN** the migration completes
**THEN** all next of kin phone numbers should contain only digits
**AND** phone numbers like "123-456-7890" should become "1234567890"
**AND** phone numbers like "(555) 123-4567" should become "5551234567"
**AND** phone numbers like "N/A" should become "0000000000"

### 4. Missing Next of Kin Handled

**GIVEN** 150 patients do not have next of kin records
**WHEN** the migration completes
**THEN** these patients should still be migrated successfully
**AND** their next_of_kin_id field should be NULL
**AND** a data quality report should list all patients without next of kin
**AND** no foreign key violation errors should occur

### 5. Email Address Cleanup

**GIVEN** 200 patients have NULL or invalid email addresses
**WHEN** the migration completes
**THEN** all patients should have valid email addresses
**AND** NULL emails should be replaced with 'patient_{id}@hospital.com'
**AND** duplicate emails should have patient ID appended
**AND** all emails should contain '@' symbol

### 6. Blood Group Foreign Key Integrity

**GIVEN** 10 patients have invalid blood group references
**WHEN** the migration completes
**THEN** all patients should have valid blood_group_id references
**AND** patients with invalid references should be assigned default blood group 'O+'
**AND** zero orphaned blood group foreign keys should exist

### 7. Date of Birth Validation

**GIVEN** 15 patients have invalid date of birth values
**WHEN** the migration completes
**THEN** all patients should have valid DOB within range 1900-01-01 to NOW()
**AND** future dates should be replaced with '1980-01-01'
**AND** dates before 1900 should be replaced with '1980-01-01'

### 8. Auditing Fields Populated

**GIVEN** the new schema has auditing fields
**WHEN** the migration completes
**THEN** all patient records should have created_date populated
**AND** all patient records should have created_by = 'system'
**AND** all next_of_kin records should have auditing fields populated
**AND** all blood_group records should have auditing fields populated

### 9. Data Quality Report Generated

**GIVEN** the migration involves data cleaning and normalization
**WHEN** the migration completes
**THEN** a data quality report should be created in migration_data_quality_issues table
**AND** the report should list all patients without next of kin
**AND** the report should list all phone numbers that were normalized
**AND** the report should include entity ID and issue description

### 10. Validation Queries Pass

**GIVEN** the migration completes
**WHEN** I run the validation queries
**THEN** row count difference should be 0
**AND** zero patients should have invalid blood group foreign keys
**AND** zero patients should have invalid next of kin foreign keys (excluding NULL)
**AND** zero duplicate email addresses should exist
**AND** all phone numbers should match the 10-digit pattern
**AND** all dates of birth should be within valid range
**AND** all gender values should be in ('Male', 'Female', 'Other')

## Business Rules to Preserve

1. **Patient Demographics Accuracy:** All patient name, address, and DOB information must be preserved exactly
2. **Blood Group Integrity:** Every patient must have a valid blood group reference (default to 'O+' if missing)
3. **Next of Kin Optional:** Patients are allowed to not have next of kin (NULL value permitted)
4. **Phone Number Format:** Phone numbers must be normalized to 10-digit strings without formatting characters
5. **Email Uniqueness:** Each patient must have a unique email address (append ID if duplicate)
6. **Joining Date Preservation:** Patient joining date must match the legacy system
7. **Gender Enum Validation:** Gender must be one of 'Male', 'Female', or 'Other'
8. **Date of Birth Validation:** DOB must be within reasonable range (1900-01-01 to NOW())
9. **HIPAA Compliance:** Patient data must be migrated securely with full audit trail
10. **Data Quality Reporting:** All data cleaning actions must be logged for manual review

## Testing Requirements

### Pre-Migration Tests

```java
@SpringBootTest
@Sql(scripts = "/test-data/legacy-patient-data.sql")
class PatientMigrationPreparationTest {

    @Autowired
    private JdbcTemplate legacyJdbcTemplate;

    @Test
    void legacyPatients_ShouldHaveExpectedRowCount() {
        Integer patientCount = legacyJdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM Patients",
            Integer.class
        );
        assertThat(patientCount).isGreaterThan(0);
    }

    @Test
    void legacyPatients_ShouldHaveInvalidPhoneNumbers() {
        // Verify the migration script will handle these
        Integer invalidPhoneCount = legacyJdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM Patients WHERE phone IS NULL OR phone < 0 OR phone > 9999999999",
            Integer.class
        );
        assertThat(invalidPhoneCount).isGreaterThan(0);
    }

    @Test
    void legacyNextOfKin_ShouldHaveNonNumericPhones() {
        // Verify the migration script will clean these
        Integer nonNumericPhoneCount = legacyJdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM NextOfKin WHERE phone NOT REGEXP '^[0-9]+$'",
            Integer.class
        );
        assertThat(nonNumericPhoneCount).isGreaterThan(0);
    }

    @Test
    void legacyPatients_ShouldHaveMissingNextOfKin() {
        Integer missingNextOfKinCount = legacyJdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM Patients WHERE nextOfKin_id IS NULL",
            Integer.class
        );
        assertThat(missingNextOfKinCount).isGreaterThan(0);
    }
}
```

### Post-Migration Tests

```java
@SpringBootTest
@Transactional
class PatientMigrationValidationTest {

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private NextOfKinRepository nextOfKinRepository;

    @Autowired
    private BloodGroupRepository bloodGroupRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migration_ShouldPreserveAllPatientRecords() {
        Integer legacyCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM Patients",
            Integer.class
        );

        Long newCount = patientRepository.count();

        assertThat(newCount).isEqualTo(legacyCount);
    }

    @Test
    void migration_ShouldNormalizeAllPhoneNumbers() {
        // All phone numbers should be 10-digit strings
        List<Patient> patients = patientRepository.findAll();

        patients.forEach(patient -> {
            assertThat(patient.getPhone()).matches("^[0-9]{10}$");
        });
    }

    @Test
    void migration_ShouldCleanNextOfKinPhoneNumbers() {
        // All next of kin phone numbers should be numeric
        List<NextOfKin> nextOfKins = nextOfKinRepository.findAll();

        nextOfKins.forEach(nok -> {
            assertThat(nok.getPhone()).matches("^[0-9]+$");
        });
    }

    @Test
    void migration_ShouldHandleMissingNextOfKin() {
        // Patients without next of kin should have NULL reference
        List<Patient> patientsWithoutNextOfKin = patientRepository.findByNextOfKinIsNull();

        assertThat(patientsWithoutNextOfKin).isNotEmpty(); // Should have some
    }

    @Test
    void migration_ShouldPreserveForeignKeys() {
        // Check for orphaned patients (invalid blood_group_id)
        Integer orphanCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM patient p " +
            "LEFT JOIN blood_group bg ON p.blood_group_id = bg.id " +
            "WHERE bg.id IS NULL",
            Integer.class
        );

        assertThat(orphanCount).isZero();
    }

    @Test
    void migration_ShouldEnsureEmailUniqueness() {
        // Check for duplicate emails
        List<Patient> patients = patientRepository.findAll();
        Set<String> emails = new HashSet<>();

        patients.forEach(patient -> {
            assertThat(emails.add(patient.getEmail()))
                .as("Email %s should be unique", patient.getEmail())
                .isTrue();
        });
    }

    @Test
    void migration_ShouldValidateDateOfBirth() {
        // All DOBs should be within valid range
        List<Patient> patients = patientRepository.findAll();

        LocalDate minDate = LocalDate.of(1900, 1, 1);
        LocalDate maxDate = LocalDate.now();

        patients.forEach(patient -> {
            assertThat(patient.getDateOfBirth())
                .isAfterOrEqualTo(minDate)
                .isBeforeOrEqualTo(maxDate);
        });
    }

    @Test
    void migration_ShouldPopulateAuditingFields() {
        List<Patient> patients = patientRepository.findAll();

        patients.forEach(patient -> {
            assertThat(patient.getCreatedDate()).isNotNull();
            assertThat(patient.getCreatedBy()).isEqualTo("system");
            assertThat(patient.getDeleted()).isFalse();
        });
    }

    @Test
    void migration_ShouldGenerateDataQualityReport() {
        // Verify data quality issues were logged
        Integer issueCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM migration_data_quality_issues " +
            "WHERE entity_type = 'Patient' AND migration_date >= CURDATE()",
            Integer.class
        );

        assertThat(issueCount).isGreaterThan(0); // Should have logged some issues
    }

    @Test
    void migration_ShouldValidateGenderEnum() {
        // All gender values should be in enum
        List<Patient> patients = patientRepository.findAll();

        patients.forEach(patient -> {
            assertThat(patient.getGender())
                .isIn("Male", "Female", "Other");
        });
    }
}
```

### Data Transformation Unit Tests

```java
@SpringBootTest
class PatientDataTransformationTest {

    @Test
    void normalizePhoneNumber_ShouldHandleNullValues() {
        String result = PatientDataTransformer.normalizePhone(null);
        assertThat(result).isEqualTo("0000000000");
    }

    @Test
    void normalizePhoneNumber_ShouldHandleNegativeValues() {
        String result = PatientDataTransformer.normalizePhone(-1234567890L);
        assertThat(result).isEqualTo("1234567890");
    }

    @Test
    void normalizePhoneNumber_ShouldHandleOverflowValues() {
        String result = PatientDataTransformer.normalizePhone(12345678901234L);
        assertThat(result).hasSize(10);
    }

    @Test
    void normalizePhoneNumber_ShouldPadShortNumbers() {
        String result = PatientDataTransformer.normalizePhone(123456789L);
        assertThat(result).isEqualTo("0123456789");
    }

    @Test
    void cleanNextOfKinPhone_ShouldRemoveHyphens() {
        String result = PatientDataTransformer.cleanPhone("123-456-7890");
        assertThat(result).isEqualTo("1234567890");
    }

    @Test
    void cleanNextOfKinPhone_ShouldRemoveParentheses() {
        String result = PatientDataTransformer.cleanPhone("(555) 123-4567");
        assertThat(result).isEqualTo("5551234567");
    }

    @Test
    void cleanNextOfKinPhone_ShouldHandleNonNumeric() {
        String result = PatientDataTransformer.cleanPhone("N/A");
        assertThat(result).isEqualTo("0000000000");
    }

    @Test
    void validateEmail_ShouldGenerateDefaultForNull() {
        String result = PatientDataTransformer.validateEmail(null, 123);
        assertThat(result).isEqualTo("patient_123@hospital.com");
    }

    @Test
    void validateEmail_ShouldGenerateDefaultForInvalid() {
        String result = PatientDataTransformer.validateEmail("notanemail", 123);
        assertThat(result).isEqualTo("patient_123@hospital.com");
    }

    @Test
    void validateEmail_ShouldPreserveValidEmail() {
        String result = PatientDataTransformer.validateEmail("john.doe@example.com", 123);
        assertThat(result).isEqualTo("john.doe@example.com");
    }

    @Test
    void validateDateOfBirth_ShouldReplaceNullWithDefault() {
        LocalDate result = PatientDataTransformer.validateDob(null);
        assertThat(result).isEqualTo(LocalDate.of(1980, 1, 1));
    }

    @Test
    void validateDateOfBirth_ShouldReplaceFutureDateWithDefault() {
        LocalDate futureDate = LocalDate.now().plusYears(1);
        LocalDate result = PatientDataTransformer.validateDob(futureDate);
        assertThat(result).isEqualTo(LocalDate.of(1980, 1, 1));
    }

    @Test
    void validateDateOfBirth_ShouldReplaceOldDateWithDefault() {
        LocalDate oldDate = LocalDate.of(1850, 1, 1);
        LocalDate result = PatientDataTransformer.validateDob(oldDate);
        assertThat(result).isEqualTo(LocalDate.of(1980, 1, 1));
    }

    @Test
    void validateDateOfBirth_ShouldPreserveValidDate() {
        LocalDate validDate = LocalDate.of(1990, 5, 15);
        LocalDate result = PatientDataTransformer.validateDob(validDate);
        assertThat(result).isEqualTo(validDate);
    }
}
```

### Integration Tests

```java
@SpringBootTest
@Sql(scripts = {
    "/test-data/reset-database.sql",
    "/test-data/legacy-patient-data.sql",
    "/db/migration/V6__migrate_patient_data.sql"
})
class PatientMigrationIntegrationTest {

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void fullMigration_ShouldCompleteSuccessfully() {
        // Verify migration completed without errors
        Integer newPatientCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM patient",
            Integer.class
        );

        assertThat(newPatientCount).isGreaterThan(0);
    }

    @Test
    void fullMigration_ShouldPassAllValidationQueries() {
        // Run all validation queries from migration script

        // Validation 1: Row count
        Map<String, Object> rowCountResult = jdbcTemplate.queryForMap(
            "SELECT (SELECT COUNT(*) FROM Patients) AS legacy_count, " +
            "(SELECT COUNT(*) FROM patient) AS new_count"
        );
        assertThat(rowCountResult.get("legacy_count")).isEqualTo(rowCountResult.get("new_count"));

        // Validation 2: Blood group foreign keys
        Integer invalidBloodGroup = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM patient p " +
            "LEFT JOIN blood_group bg ON p.blood_group_id = bg.id " +
            "WHERE bg.id IS NULL",
            Integer.class
        );
        assertThat(invalidBloodGroup).isZero();

        // Validation 3: Email uniqueness
        Integer duplicateEmails = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM (SELECT email, COUNT(*) AS cnt FROM patient GROUP BY email HAVING cnt > 1) dupes",
            Integer.class
        );
        assertThat(duplicateEmails).isZero();

        // Validation 4: Phone format
        Integer invalidPhones = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM patient WHERE phone NOT REGEXP '^[0-9]{10}$'",
            Integer.class
        );
        assertThat(invalidPhones).isZero();
    }

    @Test
    void fullMigration_ShouldCreateDataQualityReport() {
        // Verify data quality issues table has entries
        Integer issueCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM migration_data_quality_issues WHERE entity_type = 'Patient'",
            Integer.class
        );

        assertThat(issueCount).isGreaterThan(0);
    }

    @Test
    void fullMigration_ShouldAllowQueryingPatients() {
        // Verify JPA repository works with migrated data
        List<Patient> patients = patientRepository.findAll();

        assertThat(patients).isNotEmpty();
        assertThat(patients.get(0).getId()).isNotNull();
        assertThat(patients.get(0).getName()).isNotNull();
    }
}
```

### Test Coverage Target
- Pre-migration validation: 100% of data quality issues identified
- Post-migration validation: 100% of business rules verified
- Data transformation logic: 100% code coverage
- Integration tests: End-to-end migration success

## Rollback Plan

### Scenario 1: Migration Fails During Execution

**If migration fails during phone number normalization:**

1. Stop migration immediately
2. Check error logs to identify which step failed
3. Drop migrated tables:
   ```sql
   DROP TABLE IF EXISTS patient;
   DROP TABLE IF EXISTS next_of_kin;
   DROP TABLE IF EXISTS blood_group;
   ```
4. Fix migration script based on error
5. Retry migration on sandbox environment
6. Once successful, retry on production

### Scenario 2: Data Quality Issues Discovered After Migration

**If invalid phone numbers or missing next of kin discovered:**

1. Query migration_data_quality_issues table for specifics
2. Create hotfix migration script to correct specific issues:
   ```sql
   -- V6.1__fix_patient_data_quality.sql
   UPDATE patient
   SET phone = '0000000000'
   WHERE phone NOT REGEXP '^[0-9]{10}$';
   ```
3. Apply hotfix script
4. Re-run validation queries
5. Update data quality report

### Scenario 3: Foreign Key Violations

**If orphaned foreign keys found after migration:**

1. Query validation results to identify orphaned records
2. Create hotfix script to assign default references:
   ```sql
   UPDATE patient
   SET blood_group_id = (SELECT id FROM blood_group WHERE blood_group_name = 'O+')
   WHERE blood_group_id NOT IN (SELECT id FROM blood_group);
   ```
3. Apply hotfix and re-validate

### Scenario 4: Complete Rollback Required

**If migration cannot be fixed:**

1. Put application in maintenance mode
2. Drop new tables: `DROP TABLE patient, next_of_kin, blood_group;`
3. Restore legacy database from backup (if modified)
4. Reconfigure application to use legacy database
5. Schedule migration retry for later date

## Definition of Done

- [ ] Migration strategy document reviewed and approved
- [ ] Flyway migration script V6 created and tested
- [ ] Phone number normalization logic implemented and tested
- [ ] Next of kin phone cleaning logic implemented and tested
- [ ] Email validation logic implemented and tested
- [ ] Data quality issue logging table created
- [ ] Pre-migration cleanup scripts tested on sandbox data
- [ ] Post-migration validation queries created and tested
- [ ] Pre-migration tests written and passing (4 tests)
- [ ] Post-migration tests written and passing (10 tests)
- [ ] Data transformation unit tests written and passing (12 tests)
- [ ] Integration tests written and passing (4 tests)
- [ ] Migration tested on sandbox database with production data copy
- [ ] Migration performance benchmarked (< 10 minutes for 5,000 records)
- [ ] Rollback procedure documented and tested
- [ ] Data quality report reviewed by stakeholders
- [ ] Patients without next of kin identified and approved
- [ ] Normalized phone numbers spot-checked by data stewards
- [ ] HIPAA compliance checklist completed
- [ ] Code reviewed and approved
- [ ] Documentation updated
- [ ] Stakeholder sign-off obtained
