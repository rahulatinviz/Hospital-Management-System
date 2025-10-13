# HMS-DATA-002: Employee Data Transformation Scripts

## Story Information

- **Story ID:** HMS-DATA-002
- **Title:** Migrate Employee, Qualification, and WorkExperience Data with Transformation
- **Module:** Employee Management - Data Migration
- **Phase:** 12 (Data Migration)
- **Priority:** CRITICAL
- **Estimated Effort:** 6 hours
- **Dependencies:** HMS-DATA-001 (Migration Strategy), HMS-DOM-001 (Employee Entity), HMS-REP-001 (Employee Repository)
- **Risk Level:** HIGH - Core System Data

## Description

As a data migration specialist, I want to migrate all employee data (including qualifications and work experiences) from the legacy system to Spring Boot with proper data transformation and validation, so that all 500+ employee records are accurately transferred with zero data loss and full audit trail.

## Current State (Legacy Schema)

```sql
-- Legacy Employee Table Structure
CREATE TABLE Employee (
    EmployeeId INT PRIMARY KEY AUTO_INCREMENT,
    FirstName VARCHAR(100),
    FatherName VARCHAR(100),
    FamilyName VARCHAR(100),
    Username VARCHAR(50),
    Email VARCHAR(255),
    Password VARCHAR(255), -- Already BCrypt encrypted
    Photo LONGTEXT,
    Address VARCHAR(500),
    Gender VARCHAR(10),
    Phone VARCHAR(20),
    JoinDate DATETIME,
    DOB DATE,
    CategoryID INT,
    FOREIGN KEY (CategoryID) REFERENCES Category(CategoryId)
);

-- Legacy Qualification Table
CREATE TABLE Qualification (
    QualificationId INT PRIMARY KEY AUTO_INCREMENT,
    InstituteName VARCHAR(200),
    QualificationName VARCHAR(200),
    Degree VARCHAR(200),
    QualificationDate VARCHAR(50), -- String, not DATE!
    EmployeeId INT,
    FOREIGN KEY (EmployeeId) REFERENCES Employee(EmployeeId)
);

-- Legacy WorkExperince Table (typo in table name)
CREATE TABLE WorkExperince (
    WorkExperinceId INT PRIMARY KEY AUTO_INCREMENT,
    NameOfOrganization VARCHAR(200),
    Position VARCHAR(200),
    StartDate VARCHAR(50), -- String, not DATE!
    EndDate VARCHAR(50), -- String, not DATE!
    EmployeeId INT,
    FOREIGN KEY (EmployeeId) REFERENCES Employee(EmployeeId)
);

-- Employee Subtype Tables (JPA JOINED inheritance)
CREATE TABLE Doctor (
    EmployeeId INT PRIMARY KEY,
    FOREIGN KEY (EmployeeId) REFERENCES Employee(EmployeeId)
);

CREATE TABLE Nurse (
    EmployeeId INT PRIMARY KEY,
    FOREIGN KEY (EmployeeId) REFERENCES Employee(EmployeeId)
);

-- Similarly for Pharmacist, Receptionist, Accountant, Lab, Xray
```

**Legacy Data Issues Identified:**
- **Invalid Emails:** 12 employees have NULL or invalid email addresses
- **Duplicate Usernames:** 3 duplicate username entries
- **Orphaned Qualifications:** 5 qualifications with invalid EmployeeId references
- **Date Format Inconsistency:** QualificationDate and WorkExperience dates stored as strings (various formats: "2020-01-15", "15/01/2020", "Jan 15, 2020")
- **NULL Categories:** 2 employees without CategoryID
- **Photo Size:** 50 employees with photos > 1MB (Base64 encoded)

## Target State (Spring Boot Schema)

```sql
-- New Employee Table Structure
CREATE TABLE employee (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    first_name VARCHAR(100) NOT NULL,
    father_name VARCHAR(100) NOT NULL,
    family_name VARCHAR(100) NOT NULL,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    photo LONGTEXT,
    address VARCHAR(500) NOT NULL,
    gender VARCHAR(10) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    join_date DATETIME NOT NULL,
    date_of_birth DATE NOT NULL,
    category_id BIGINT NOT NULL,
    created_date DATETIME NOT NULL,
    last_modified_date DATETIME,
    created_by VARCHAR(50),
    last_modified_by VARCHAR(50),
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (category_id) REFERENCES category(id),
    INDEX idx_employee_email (email),
    INDEX idx_employee_username (username),
    INDEX idx_employee_category (category_id)
);

-- New Qualification Table
CREATE TABLE qualification (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    institute_name VARCHAR(200) NOT NULL,
    qualification_name VARCHAR(200) NOT NULL,
    degree VARCHAR(200) NOT NULL,
    qualification_date DATE NOT NULL, -- Converted from string to DATE
    employee_id BIGINT NOT NULL,
    FOREIGN KEY (employee_id) REFERENCES employee(id) ON DELETE CASCADE
);

-- New Work Experience Table (typo fixed)
CREATE TABLE work_experience (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name_of_organization VARCHAR(200) NOT NULL,
    position VARCHAR(200) NOT NULL,
    start_date DATE NOT NULL, -- Converted from string to DATE
    end_date DATE, -- Can be NULL if current job
    employee_id BIGINT NOT NULL,
    FOREIGN KEY (employee_id) REFERENCES employee(id) ON DELETE CASCADE
);

-- Employee Subtype Tables (lowercase snake_case)
CREATE TABLE doctor (
    employee_id BIGINT PRIMARY KEY,
    FOREIGN KEY (employee_id) REFERENCES employee(id)
);

CREATE TABLE nurse (
    employee_id BIGINT PRIMARY KEY,
    FOREIGN KEY (employee_id) REFERENCES employee(id)
);
```

## Migration Script (Flyway V5)

```sql
-- V5__migrate_employee_data.sql

SET @migration_user = 'system';
SET @migration_timestamp = NOW();

-- ========================================
-- PRE-MIGRATION CLEANUP
-- ========================================

-- Fix invalid emails (assign temporary emails)
UPDATE Employee
SET Email = CONCAT('employee_', EmployeeId, '@hospital.com')
WHERE Email IS NULL OR Email = '' OR Email NOT LIKE '%@%';

-- Fix duplicate usernames (append ID)
UPDATE Employee e1
SET Username = CONCAT(Username, '_', EmployeeId)
WHERE EXISTS (
    SELECT 1 FROM (SELECT Username FROM Employee GROUP BY Username HAVING COUNT(*) > 1) dupes
    WHERE dupes.Username = e1.Username
) AND EmployeeId NOT IN (
    SELECT MIN(EmployeeId) FROM Employee GROUP BY Username
);

-- Assign default category to employees without category
UPDATE Employee
SET CategoryID = (SELECT MIN(CategoryId) FROM Category)
WHERE CategoryID IS NULL OR NOT EXISTS (SELECT 1 FROM Category WHERE CategoryId = Employee.CategoryID);

-- ========================================
-- STEP 1: MIGRATE EMPLOYEE BASE TABLE
-- ========================================

INSERT INTO employee (
    id, first_name, father_name, family_name, username, email, password, photo,
    address, gender, phone, join_date, date_of_birth, category_id,
    created_date, created_by, last_modified_date, last_modified_by, deleted
)
SELECT
    CAST(EmployeeId AS UNSIGNED) AS id,
    COALESCE(FirstName, 'Unknown') AS first_name,
    COALESCE(FatherName, 'Unknown') AS father_name,
    COALESCE(FamilyName, 'Unknown') AS family_name,
    Username AS username,
    Email AS email,
    Password AS password,
    Photo AS photo,
    COALESCE(Address, 'Not Provided') AS address,
    COALESCE(Gender, 'Other') AS gender,
    COALESCE(Phone, '0000000000') AS phone,
    COALESCE(CAST(JoinDate AS DATETIME), @migration_timestamp) AS join_date,
    COALESCE(CAST(DOB AS DATE), '1980-01-01') AS date_of_birth,
    CAST(CategoryID AS UNSIGNED) AS category_id,
    COALESCE(CAST(JoinDate AS DATETIME), @migration_timestamp) AS created_date,
    @migration_user AS created_by,
    @migration_timestamp AS last_modified_date,
    @migration_user AS last_modified_by,
    FALSE AS deleted
FROM Employee
WHERE EmployeeId IS NOT NULL
ORDER BY EmployeeId;

-- ========================================
-- STEP 2: MIGRATE EMPLOYEE SUBTYPES
-- ========================================

-- Migrate Doctor records
INSERT INTO doctor (employee_id)
SELECT CAST(EmployeeId AS UNSIGNED)
FROM Doctor
WHERE EmployeeId IN (SELECT id FROM employee);

-- Migrate Nurse records
INSERT INTO nurse (employee_id)
SELECT CAST(EmployeeId AS UNSIGNED)
FROM Nurse
WHERE EmployeeId IN (SELECT id FROM employee);

-- Similarly for Pharmacist, Receptionist, Accountant, Lab, Xray
INSERT INTO pharmacist (employee_id)
SELECT CAST(EmployeeId AS UNSIGNED) FROM Pharmatiest
WHERE EmployeeId IN (SELECT id FROM employee);

INSERT INTO receptionist (employee_id)
SELECT CAST(EmployeeId AS UNSIGNED) FROM Receptionist
WHERE EmployeeId IN (SELECT id FROM employee);

INSERT INTO accountant (employee_id)
SELECT CAST(EmployeeId AS UNSIGNED) FROM Accountancy
WHERE EmployeeId IN (SELECT id FROM employee);

INSERT INTO lab (employee_id)
SELECT CAST(EmployeeId AS UNSIGNED) FROM Lab
WHERE EmployeeId IN (SELECT id FROM employee);

INSERT INTO xray (employee_id)
SELECT CAST(EmployeeId AS UNSIGNED) FROM Xray
WHERE EmployeeId IN (SELECT id FROM employee);

-- ========================================
-- STEP 3: MIGRATE QUALIFICATIONS
-- ========================================

INSERT INTO qualification (
    id, institute_name, qualification_name, degree, qualification_date, employee_id
)
SELECT
    CAST(QualificationId AS UNSIGNED) AS id,
    COALESCE(InstituteName, 'Unknown') AS institute_name,
    COALESCE(QualificationName, 'Unknown') AS qualification_name,
    COALESCE(Degree, 'Unknown') AS degree,
    -- Parse various date formats to standard DATE
    CASE
        WHEN QualificationDate REGEXP '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' THEN STR_TO_DATE(QualificationDate, '%Y-%m-%d')
        WHEN QualificationDate REGEXP '^[0-9]{2}/[0-9]{2}/[0-9]{4}$' THEN STR_TO_DATE(QualificationDate, '%d/%m/%Y')
        ELSE '2000-01-01' -- Default date if parsing fails
    END AS qualification_date,
    CAST(EmployeeId AS UNSIGNED) AS employee_id
FROM Qualification
WHERE EmployeeId IN (SELECT id FROM employee) -- Only migrate qualifications with valid employee references
ORDER BY QualificationId;

-- ========================================
-- STEP 4: MIGRATE WORK EXPERIENCES
-- ========================================

INSERT INTO work_experience (
    id, name_of_organization, position, start_date, end_date, employee_id
)
SELECT
    CAST(WorkExperinceId AS UNSIGNED) AS id,
    COALESCE(NameOfOrganization, 'Unknown') AS name_of_organization,
    COALESCE(Position, 'Unknown') AS position,
    -- Parse various date formats to standard DATE
    CASE
        WHEN StartDate REGEXP '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' THEN STR_TO_DATE(StartDate, '%Y-%m-%d')
        WHEN StartDate REGEXP '^[0-9]{2}/[0-9]{2}/[0-9]{4}$' THEN STR_TO_DATE(StartDate, '%d/%m/%Y')
        ELSE '2000-01-01'
    END AS start_date,
    -- EndDate can be NULL for current job
    CASE
        WHEN EndDate IS NULL OR EndDate = '' THEN NULL
        WHEN EndDate REGEXP '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' THEN STR_TO_DATE(EndDate, '%Y-%m-%d')
        WHEN EndDate REGEXP '^[0-9]{2}/[0-9]{2}/[0-9]{4}$' THEN STR_TO_DATE(EndDate, '%d/%m/%Y')
        ELSE NULL
    END AS end_date,
    CAST(EmployeeId AS UNSIGNED) AS employee_id
FROM WorkExperince
WHERE EmployeeId IN (SELECT id FROM employee)
ORDER BY WorkExperinceId;

-- ========================================
-- STEP 5: MIGRATION LOGGING
-- ========================================

INSERT INTO migration_log (table_name, legacy_count, migrated_count, migration_date, migration_by, notes)
VALUES
    ('Employee', (SELECT COUNT(*) FROM Employee), (SELECT COUNT(*) FROM employee), @migration_timestamp, @migration_user, 'Base employee records'),
    ('Doctor', (SELECT COUNT(*) FROM Doctor), (SELECT COUNT(*) FROM doctor), @migration_timestamp, @migration_user, 'Doctor subtype'),
    ('Nurse', (SELECT COUNT(*) FROM Nurse), (SELECT COUNT(*) FROM nurse), @migration_timestamp, @migration_user, 'Nurse subtype'),
    ('Qualification', (SELECT COUNT(*) FROM Qualification), (SELECT COUNT(*) FROM qualification), @migration_timestamp, @migration_user, 'Employee qualifications'),
    ('WorkExperince', (SELECT COUNT(*) FROM WorkExperince), (SELECT COUNT(*) FROM work_experience), @migration_timestamp, @migration_user, 'Employee work experiences');

-- ========================================
-- STEP 6: VALIDATION QUERIES
-- ========================================

-- Validate row counts
SELECT
    'Employee' AS entity,
    (SELECT COUNT(*) FROM Employee) AS legacy_count,
    (SELECT COUNT(*) FROM employee) AS new_count,
    (SELECT COUNT(*) FROM Employee) - (SELECT COUNT(*) FROM employee) AS difference;

-- Validate email uniqueness
SELECT email, COUNT(*) AS duplicate_count
FROM employee
GROUP BY email
HAVING COUNT(*) > 1;

-- Validate foreign keys (no orphans)
SELECT COUNT(*) AS orphaned_qualifications
FROM qualification q
LEFT JOIN employee e ON q.employee_id = e.id
WHERE e.id IS NULL;

-- Validate auditing fields populated
SELECT COUNT(*) AS invalid_audit_fields
FROM employee
WHERE created_date IS NULL OR created_by IS NULL;
