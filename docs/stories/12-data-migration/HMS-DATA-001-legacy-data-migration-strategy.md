# HMS-DATA-001: Legacy Data Migration Strategy

## Story Information

- **Story ID:** HMS-DATA-001
- **Title:** Establish Comprehensive Legacy Data Migration Strategy and ETL Framework
- **Module:** Data Migration
- **Phase:** 12 (Data Migration)
- **Priority:** CRITICAL
- **Estimated Effort:** 8 hours
- **Dependencies:** HMS-DOM-025 (All Entity Migrations Complete)
- **Risk Level:** HIGH - Data Integrity Critical

## Description

As a migration architect, I want a comprehensive data migration strategy and ETL framework, so that we can safely migrate all data from the legacy Hospital Management System to the new Spring Boot system with zero data loss, validated data integrity, and rollback capability.

## Current State (Legacy System)

```properties
# Legacy Database Configuration (hibernate.cfg.xml)
<property name="hibernate.connection.url">jdbc:mysql://localhost:3306/hospital_db</property>
<property name="hibernate.dialect">org.hibernate.dialect.MySQL5Dialect</property>

# Legacy Database Schema Characteristics:
- Table names: PascalCase (Employee, Patient, Drug, etc.)
- Column names: PascalCase (EmployeeId, FirstName, JoinDate, etc.)
- ID type: INT (32-bit signed integer)
- Date type: java.util.Date (legacy, not timezone-aware)
- No auditing fields (created_date, created_by, etc.)
- No soft delete support (deleted flag)
- Foreign key naming: Inconsistent (CategoryID, employee_id, patientId)
- Indexes: Missing on frequently queried columns
- Data quality issues: NULL values in required fields, invalid emails, orphaned records
```

**Legacy Database Statistics (Estimated):**
- **Employee:** ~500 records (6 employee types: Doctor, Nurse, Pharmacist, Receptionist, Accountant, Admin)
- **Patient:** ~5,000 records
- **Drug:** ~300 records
- **SelledDrug:** ~10,000 records (⚠️ Some deleted by invoice generation bug)
- **BookBed:** ~2,000 records
- **Disease:** ~3,000 records
- **Message:** ~1,500 records
- **Qualification:** ~800 records
- **WorkExperience:** ~600 records
- **Room:** ~100 records
- **RoomType:** ~10 records
- **Category:** ~10 records
- **BloodGroup:** ~8 records
- **NextOfKin:** ~5,000 records

**Total Records:** ~28,000 records across 25 tables

## Target State (Spring Boot Schema)

```properties
# New Spring Boot Configuration (application.yml)
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/hospital_db_v2
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: validate # Never auto-create in production
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQL8Dialect

# New Database Schema Characteristics:
- Table names: snake_case singular (employee, patient, drug, etc.)
- Column names: snake_case (id, first_name, join_date, etc.)
- ID type: BIGINT (64-bit signed integer)
- Date type: DATETIME (LocalDateTime), DATE (LocalDate) - timezone-aware
- Auditing fields: created_date, last_modified_date, created_by, last_modified_by
- Soft delete: deleted BOOLEAN flag (default false)
- Foreign keys: snake_case with _id suffix (category_id, employee_id, patient_id)
- Indexes: Comprehensive indexes on foreign keys, unique constraints, search columns
- Data quality: NOT NULL constraints, CHECK constraints, UNIQUE constraints
```

## Migration Strategy Overview

### Phase 1: Pre-Migration (Preparation)

**Objectives:**
1. Backup legacy database
2. Analyze data quality issues
3. Create new Spring Boot schema
4. Develop migration scripts
5. Test migration on sandbox environment

**Duration:** 1 week

### Phase 2: Data Transformation (ETL)

**Objectives:**
1. Extract data from legacy schema
2. Transform data to match new schema
3. Load data into new schema
4. Validate data integrity
5. Reconcile record counts

**Duration:** 1 week

### Phase 3: Validation & Testing

**Objectives:**
1. Run data integrity checks
2. Validate business rules
3. Test application with migrated data
4. Performance testing with production data volume
5. UAT with stakeholders

**Duration:** 1 week

### Phase 4: Production Cutover

**Objectives:**
1. Schedule maintenance window
2. Backup production database
3. Run migration scripts
4. Validate migration success
5. Deploy new application
6. Monitor for issues

**Duration:** 1 day (maintenance window: 8 hours)

## Technical Implementation

### Migration Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                  LEGACY SYSTEM (Source)                     │
│  Database: hospital_db (MySQL 8.0)                          │
│  Schema: PascalCase, INT IDs, java.util.Date                │
└──────────────────────┬──────────────────────────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────────────────────────┐
│              MIGRATION SCRIPTS (Flyway + Custom)            │
│                                                              │
│  1. Schema Migration (Flyway):                              │
│     - V1__create_schema.sql (Spring Boot DDL)               │
│     - V2__add_indexes.sql                                   │
│     - V3__add_constraints.sql                               │
│                                                              │
│  2. Data Migration (Custom SQL):                            │
│     - V4__migrate_reference_data.sql                        │
│     - V5__migrate_employee_data.sql                         │
│     - V6__migrate_patient_data.sql                          │
│     - V7__migrate_pharmacy_data.sql                         │
│     - V8__migrate_clinical_data.sql                         │
│     - V9__migrate_billing_data.sql                          │
│     - V10__migrate_messaging_data.sql                       │
│                                                              │
│  3. Validation Scripts (SQL):                               │
│     - validate_row_counts.sql                               │
│     - validate_referential_integrity.sql                    │
│     - validate_business_rules.sql                           │
└──────────────────────┬──────────────────────────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────────────────────────┐
│              NEW SYSTEM (Target)                             │
│  Database: hospital_db_v2 (MySQL 8.0)                       │
│  Schema: snake_case, BIGINT IDs, LocalDateTime              │
└─────────────────────────────────────────────────────────────┘
```

### Migration Script Template

```sql
-- V5__migrate_employee_data.sql

-- ========================================
-- EMPLOYEE DATA MIGRATION
-- ========================================
-- Migrates Employee table from legacy schema to new schema
-- Transformations:
-- - EmployeeId (INT) -> id (BIGINT)
-- - PascalCase columns -> snake_case columns
-- - JoinDate (DATE) -> join_date (DATETIME)
-- - Add auditing fields (created_date, created_by, etc.)
-- ========================================

SET @migration_user = 'system';
SET @migration_timestamp = NOW();

-- Step 1: Migrate base Employee table
INSERT INTO employee (
    id,
    first_name,
    father_name,
    family_name,
    username,
    email,
    password,
    photo,
    address,
    gender,
    phone,
    join_date,
    date_of_birth,
    category_id,
    created_date,
    created_by,
    last_modified_date,
    last_modified_by,
    deleted
)
SELECT
    CAST(EmployeeId AS UNSIGNED) AS id,
    FirstName,
    FatherName,
    FamilyName,
    Username,
    Email,
    Password, -- Already encrypted in legacy system
    Photo,
    Address,
    Gender,
    Phone,
    CAST(JoinDate AS DATETIME) AS join_date,
    CAST(DOB AS DATE) AS date_of_birth,
    CAST(CategoryID AS UNSIGNED) AS category_id,
    COALESCE(CAST(JoinDate AS DATETIME), @migration_timestamp) AS created_date,
    @migration_user AS created_by,
    @migration_timestamp AS last_modified_date,
    @migration_user AS last_modified_by,
    FALSE AS deleted
FROM Employee
WHERE EmployeeId IS NOT NULL
  AND Email IS NOT NULL -- Skip invalid records
ORDER BY EmployeeId;

-- Step 2: Log migration statistics
INSERT INTO migration_log (table_name, legacy_count, migrated_count, migration_date, migration_by)
VALUES ('Employee', (SELECT COUNT(*) FROM Employee), (SELECT COUNT(*) FROM employee), @migration_timestamp, @migration_user);

-- Step 3: Validate migration
SELECT
    'Employee' AS table_name,
    (SELECT COUNT(*) FROM Employee) AS legacy_count,
    (SELECT COUNT(*) FROM employee) AS new_count,
    (SELECT COUNT(*) FROM Employee) - (SELECT COUNT(*) FROM employee) AS missing_records;
```

### Data Transformation Rules

#### Rule 1: ID Conversion (INT → BIGINT)

```sql
-- Legacy: INT (EmployeeId)
-- New: BIGINT (id)

-- Safe conversion (no data loss):
CAST(EmployeeId AS UNSIGNED)

-- Validation: Ensure no negative IDs in legacy system
SELECT COUNT(*) FROM Employee WHERE EmployeeId < 0; -- Should be 0
```

#### Rule 2: Column Name Transformation (PascalCase → snake_case)

```sql
-- Legacy: FirstName, FatherName, FamilyName
-- New: first_name, father_name, family_name

-- Use explicit column mapping in INSERT statements
```

#### Rule 3: Date Conversion (java.util.Date → LocalDateTime/LocalDate)

```sql
-- Legacy: JoinDate (DATE)
-- New: join_date (DATETIME)

-- Conversion:
CAST(JoinDate AS DATETIME) AS join_date

-- Legacy: DOB (DATE)
-- New: date_of_birth (DATE)

-- Conversion:
CAST(DOB AS DATE) AS date_of_birth
```

#### Rule 4: Add Auditing Fields

```sql
-- New fields that don't exist in legacy:
created_date = COALESCE(JoinDate, NOW()) -- Use existing date or migration timestamp
created_by = 'system' -- Migration script user
last_modified_date = NOW() -- Migration timestamp
last_modified_by = 'system' -- Migration script user
deleted = FALSE -- All migrated records start as not deleted
```

#### Rule 5: Handle NULL Values

```sql
-- Required fields in new schema that may be NULL in legacy:

-- Strategy 1: Skip invalid records (with logging)
WHERE Email IS NOT NULL AND Username IS NOT NULL

-- Strategy 2: Provide default values
COALESCE(Phone, 'UNKNOWN') AS phone

-- Strategy 3: Manual cleanup before migration
UPDATE Employee SET Email = CONCAT('employee_', EmployeeId, '@hospital.com')
WHERE Email IS NULL;
```

#### Rule 6: Handle Orphaned Records

```sql
-- Find orphaned records (foreign key violations):
SELECT e.EmployeeId, e.CategoryID
FROM Employee e
LEFT JOIN Category c ON e.CategoryID = c.CategoryId
WHERE c.CategoryId IS NULL;

-- Strategy 1: Skip orphaned records
INSERT INTO employee (...)
SELECT ...
FROM Employee e
INNER JOIN Category c ON e.CategoryID = c.CategoryId; -- Only valid foreign keys

-- Strategy 2: Assign default category
UPDATE Employee e
SET e.CategoryID = (SELECT MIN(CategoryId) FROM Category)
WHERE NOT EXISTS (SELECT 1 FROM Category c WHERE c.CategoryId = e.CategoryID);
```

### Migration Script Execution Order

```yaml
# Flyway migration execution order (automatically managed by Flyway)

# Phase 1: Schema Creation
V1__create_schema.sql                    # Create all tables (Spring Boot DDL)
V2__add_indexes.sql                      # Add performance indexes
V3__add_constraints.sql                  # Add foreign keys, unique constraints

# Phase 2: Reference Data Migration (No Dependencies)
V4__migrate_reference_data.sql           # Migrate: Category, BloodGroup, RoomType, ShiftTime

# Phase 3: Core Entity Migration (Order Matters)
V5__migrate_employee_data.sql            # Migrate: Employee, Qualification, WorkExperience
V6__migrate_patient_data.sql             # Migrate: Patient, NextOfKin
V7__migrate_room_data.sql                # Migrate: Room
V8__migrate_drug_data.sql                # Migrate: Drug

# Phase 4: Transactional Data Migration (Depends on Core Entities)
V9__migrate_pharmacy_data.sql            # Migrate: SoldDrug (sold_drug)
V10__migrate_clinical_data.sql           # Migrate: Disease (disease)
V11__migrate_billing_data.sql            # Migrate: BookBed (book_bed)
V12__migrate_messaging_data.sql          # Migrate: Message
V13__migrate_lab_xray_data.sql           # Migrate: Lab, Xray
V14__migrate_nurse_service_time.sql      # Migrate: NurseServiceTime

# Phase 5: Validation
V15__validate_migration.sql              # Run validation queries
```

### Data Validation Framework

```sql
-- validate_migration.sql

-- ========================================
-- DATA MIGRATION VALIDATION SCRIPT
-- ========================================

-- 1. Row Count Validation
SELECT
    'Employee' AS table_name,
    (SELECT COUNT(*) FROM Employee) AS legacy_count,
    (SELECT COUNT(*) FROM employee) AS new_count,
    (SELECT COUNT(*) FROM Employee) - (SELECT COUNT(*) FROM employee) AS difference
UNION ALL
SELECT
    'Patient',
    (SELECT COUNT(*) FROM Patient),
    (SELECT COUNT(*) FROM patient),
    (SELECT COUNT(*) FROM Patient) - (SELECT COUNT(*) FROM patient)
UNION ALL
SELECT
    'Drug',
    (SELECT COUNT(*) FROM Drug),
    (SELECT COUNT(*) FROM drug),
    (SELECT COUNT(*) FROM Drug) - (SELECT COUNT(*) FROM drug);

-- 2. Primary Key Validation (No Duplicates)
SELECT 'employee' AS table_name, id, COUNT(*) AS duplicate_count
FROM employee
GROUP BY id
HAVING COUNT(*) > 1;

-- 3. Foreign Key Validation (No Orphans)
SELECT 'employee -> category' AS fk_check, COUNT(*) AS orphan_count
FROM employee e
LEFT JOIN category c ON e.category_id = c.id
WHERE c.id IS NULL;

-- 4. Data Quality Validation
SELECT
    'Employee - NULL Emails' AS issue,
    COUNT(*) AS count
FROM employee
WHERE email IS NULL OR email = '';

-- 5. Business Rule Validation
SELECT
    'Employee - Duplicate Emails' AS issue,
    email,
    COUNT(*) AS count
FROM employee
GROUP BY email
HAVING COUNT(*) > 1;

-- 6. Date Range Validation
SELECT
    'Employee - Invalid Join Dates' AS issue,
    COUNT(*) AS count
FROM employee
WHERE join_date > NOW() OR join_date < '2000-01-01';
```

## Acceptance Criteria

### 1. Zero Data Loss

**GIVEN** the legacy database has 28,000 records across 25 tables
**WHEN** the migration completes
**THEN** the new database should have 28,000+ records (accounting for reference data)
**AND** the row count difference should be 0 for each table
**AND** all primary key IDs should be preserved (INT -> BIGINT conversion)

### 2. Referential Integrity Maintained

**GIVEN** the legacy system has foreign key relationships
**WHEN** the migration completes
**THEN** all foreign key constraints should pass validation
**AND** there should be zero orphaned records
**AND** all parent-child relationships should be preserved

### 3. Data Quality Improved

**GIVEN** the legacy system has data quality issues (NULL emails, invalid dates)
**WHEN** the migration completes
**THEN** all required fields should have non-NULL values
**AND** all email addresses should be valid
**AND** all dates should be within valid ranges
**AND** all phone numbers should match the validation pattern

### 4. Auditing Fields Populated

**GIVEN** the new schema has auditing fields
**WHEN** the migration completes
**THEN** all records should have `created_date` populated
**AND** all records should have `created_by = 'system'`
**AND** all records should have `last_modified_date` populated
**AND** all records should have `deleted = false`

### 5. Employee Polymorphism Preserved

**GIVEN** the legacy system has 6 employee types (Doctor, Nurse, etc.)
**WHEN** the migration completes
**THEN** each employee should be in the correct subtype table
**AND** JPA inheritance (JOINED strategy) should work correctly
**AND** querying Employee should return all subtypes

### 6. Password Encryption Preserved

**GIVEN** legacy passwords are already BCrypt encrypted
**WHEN** the migration completes
**THEN** passwords should be copied as-is (no re-encryption)
**AND** users should be able to log in with existing passwords
**AND** password format should start with `$2a$` (BCrypt)

### 7. Migration Idempotency

**GIVEN** the migration scripts have been run once
**WHEN** the migration scripts are run again
**THEN** the migration should detect existing data
**AND** should skip already-migrated records
**AND** should NOT create duplicate records
**AND** should report "No new records to migrate"

### 8. Performance Acceptable

**GIVEN** 28,000 records to migrate
**WHEN** the migration runs
**THEN** the entire migration should complete in less than 30 minutes
**AND** individual table migrations should complete in less than 5 minutes
**AND** validation queries should complete in less than 2 minutes

### 9. Rollback Capability

**GIVEN** the migration fails or has data integrity issues
**WHEN** I execute the rollback procedure
**THEN** the new database should be dropped
**AND** the legacy database should remain untouched
**AND** the application should be able to reconnect to the legacy database
**AND** no data should be lost

### 10. Migration Log Created

**GIVEN** the migration completes
**WHEN** I query the migration_log table
**THEN** I should see entries for all 25 tables
**AND** each entry should include: table_name, legacy_count, migrated_count, migration_date, migration_by
**AND** I should be able to identify which tables had issues

## Business Rules to Preserve

1. **Primary Key Preservation:** Legacy IDs must be preserved in new system (INT -> BIGINT)
2. **Foreign Key Relationships:** All parent-child relationships must be maintained
3. **Employee Polymorphism:** Employee subtype tables (Doctor, Nurse, etc.) must be populated correctly
4. **Password Encryption:** Existing BCrypt passwords must work after migration
5. **Join Date Preservation:** Employee join dates must match legacy system
6. **Patient Demographics:** All patient information must be migrated accurately
7. **Drug Inventory:** Drug quantities and costs must match legacy system
8. **Sold Drug History:** All sold drug records must be preserved (including already-invoiced ones)
9. **Bed Booking History:** All bed booking records must be preserved
10. **Disease Tracking:** All disease records must be preserved with correct patient associations

## Testing Requirements

### Pre-Migration Tests

```java
@SpringBootTest
@Sql(scripts = "/test-data/legacy-data-sample.sql")
class MigrationPreparationTest {

    @Autowired
    private JdbcTemplate legacyJdbcTemplate;

    @Test
    void legacyDatabaseStructure_ShouldMatchExpectations() {
        // Verify legacy schema exists
        Integer tableCount = legacyJdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'hospital_db'",
            Integer.class
        );
        assertThat(tableCount).isEqualTo(25);
    }

    @Test
    void legacyData_ShouldHaveExpectedRowCounts() {
        Integer employeeCount = legacyJdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM Employee",
            Integer.class
        );
        assertThat(employeeCount).isGreaterThan(0);
    }
}
```

### Post-Migration Tests

```java
@SpringBootTest
@Transactional
class MigrationValidationTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migration_ShouldPreserveAllEmployeeRecords() {
        Integer legacyCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM Employee", // Legacy schema
            Integer.class
        );

        Long newCount = employeeRepository.count(); // New schema

        assertThat(newCount).isEqualTo(legacyCount);
    }

    @Test
    void migration_ShouldPreserveForeignKeys() {
        // Check for orphaned employees (invalid category_id)
        Integer orphanCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM employee e " +
            "LEFT JOIN category c ON e.category_id = c.id " +
            "WHERE c.id IS NULL",
            Integer.class
        );

        assertThat(orphanCount).isZero();
    }

    @Test
    void migration_ShouldPopulateAuditingFields() {
        List<Employee> employees = employeeRepository.findAll();

        employees.forEach(employee -> {
            assertThat(employee.getCreatedDate()).isNotNull();
            assertThat(employee.getCreatedBy()).isEqualTo("system");
            assertThat(employee.getDeleted()).isFalse();
        });
    }
}
```

### Test Coverage Target
- Pre-migration validation: 100% of tables
- Post-migration validation: 100% of tables
- Business rule validation: 100% of critical rules

## Rollback Plan

### Scenario 1: Migration Fails Midway

**If migration fails during execution:**

1. Stop migration immediately
2. Drop new database: `DROP DATABASE IF EXISTS hospital_db_v2;`
3. Verify legacy database integrity: `CHECK TABLE Employee, Patient, Drug;`
4. Fix migration scripts based on error logs
5. Retry migration on sandbox environment
6. Once successful, retry on production

### Scenario 2: Data Integrity Issues Discovered After Migration

**If data integrity issues found after migration completes:**

1. Put application in read-only mode
2. Run validation queries to identify specific issues
3. Create hotfix migration scripts to correct issues
4. Apply hotfix scripts
5. Re-run validation
6. Resume normal operations

### Scenario 3: Complete Rollback Required

**If migration cannot be fixed and rollback is necessary:**

1. Take application offline (maintenance mode)
2. Drop new database: `DROP DATABASE hospital_db_v2;`
3. Restore legacy database from backup (if modified)
4. Reconfigure application to use legacy database
5. Deploy legacy application version
6. Bring application online
7. Schedule migration retry for later date

## Definition of Done

- [ ] Migration strategy document approved by stakeholders
- [ ] Flyway migration scripts created for all 25 tables
- [ ] Data transformation rules documented
- [ ] Validation queries created
- [ ] Migration log table created
- [ ] Pre-migration tests written and passing
- [ ] Post-migration tests written and passing
- [ ] Migration tested on sandbox database with production data copy
- [ ] Migration performance benchmarked (< 30 minutes)
- [ ] Rollback procedure documented and tested
- [ ] Data backup procedures documented
- [ ] Migration runbook created for production execution
- [ ] Stakeholder training completed
- [ ] Data quality issues identified and documented
- [ ] Orphaned records identified and cleanup plan created
- [ ] NULL value handling strategy approved
- [ ] Migration schedule coordinated with stakeholders
- [ ] Maintenance window reserved
- [ ] Rollback decision criteria defined
- [ ] Post-migration validation checklist created
- [ ] Code reviewed and approved
- [ ] Documentation updated
