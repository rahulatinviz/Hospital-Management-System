# HMS-DOM-002: Patient Entity Migration to Spring Data JPA

## Story Information

- **Story ID:** HMS-DOM-002
- **Title:** Migrate Patient Entity from Hibernate 4 to Spring Data JPA
- **Module:** Patient Management
- **Phase:** 2 (Domain Model Migration)
- **Priority:** Critical
- **Estimated Effort:** 3 hours
- **Dependencies:** HMS-INF-002 (Database Configuration), HMS-DOM-014 (BloodGroup Entity), HMS-DOM-017 (NextOfKin Entity)

## Description

As a developer, I want to migrate the Patient entity from Hibernate 4.3.1 to modern Spring Data JPA with proper relationships, validation, and indexing, so that patient data can be managed with type safety, query optimization, and business rule enforcement at the entity level.

## Current State (Legacy Entity)

```java
// Patient.java - Hibernate 4.3.1
@Entity
@Table(name = "Patients")
public class Patient implements java.io.Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "patientId")
    private Integer patientId;

    private String address;

    @Temporal(TemporalType.DATE)
    private Date dob;

    private String email;
    private String familyName;
    private String fatherName;
    private String gender;
    private Date joiningDate;
    private String name;
    private long phone;

    @OneToOne(fetch = FetchType.EAGER, targetEntity = BloodGroup.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "bloodGroup_id")
    private BloodGroup bloodGroup;

    @OneToOne(fetch = FetchType.EAGER, targetEntity = NextOfKin.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "nextOfKin_id")
    private NextOfKin nextOfKin;

    // Getters and setters...
}
```

**Problems with Current Implementation:**
- Uses `Integer` for ID (can be null, causing NPE risks)
- Uses legacy `java.util.Date` instead of LocalDate/LocalDateTime
- EAGER fetching for relationships (N+1 query problem)
- `CascadeType.ALL` includes REMOVE (dangerous - deleting patient deletes blood group!)
- No validation annotations
- No indexes on email, phone (frequent search criteria)
- Uses `long` primitive for phone (can't store international format)
- No auditing fields
- Table name "Patients" inconsistent with conventions
- No soft delete support

## Target State (Modern JPA Entity)

```java
// Patient.java - Modern Spring Data JPA
package com.hospital.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "patient",
    indexes = {
        @Index(name = "idx_patient_email", columnList = "email", unique = true),
        @Index(name = "idx_patient_phone", columnList = "phone"),
        @Index(name = "idx_patient_name", columnList = "first_name, family_name"),
        @Index(name = "idx_patient_blood_group", columnList = "blood_group_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"bloodGroup", "nextOfKin"})
@EqualsAndHashCode(of = "id")
@EntityListeners(AuditingEntityListener.class)
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name must not exceed 100 characters")
    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @NotBlank(message = "Father name is required")
    @Size(max = 100, message = "Father name must not exceed 100 characters")
    @Column(name = "father_name", nullable = false, length = 100)
    private String fatherName;

    @NotBlank(message = "Family name is required")
    @Size(max = 100, message = "Family name must not exceed 100 characters")
    @Column(name = "family_name", nullable = false, length = 100)
    private String familyName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @NotNull(message = "Date of birth is required")
    @Past(message = "Date of birth must be in the past")
    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @NotBlank(message = "Gender is required")
    @Pattern(regexp = "^(Male|Female|Other)$", message = "Gender must be Male, Female, or Other")
    @Column(name = "gender", nullable = false, length = 10)
    private String gender;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Invalid phone number format")
    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @NotBlank(message = "Address is required")
    @Size(max = 500, message = "Address must not exceed 500 characters")
    @Column(name = "address", nullable = false, length = 500)
    private String address;

    @Column(name = "registration_date", nullable = false, updatable = false)
    private LocalDateTime registrationDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "blood_group_id", nullable = false)
    @NotNull(message = "Blood group is required")
    private BloodGroup bloodGroup;

    @OneToOne(
        mappedBy = "patient",
        cascade = {CascadeType.PERSIST, CascadeType.MERGE},
        orphanRemoval = true,
        fetch = FetchType.LAZY
    )
    private NextOfKin nextOfKin;

    @CreatedDate
    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDateTime createdDate;

    @LastModifiedDate
    @Column(name = "last_modified_date")
    private LocalDateTime lastModifiedDate;

    @Column(name = "deleted", nullable = false)
    @Builder.Default
    private Boolean deleted = false;

    // Helper method for bidirectional relationship
    public void setNextOfKin(NextOfKin nextOfKin) {
        if (nextOfKin == null) {
            if (this.nextOfKin != null) {
                this.nextOfKin.setPatient(null);
            }
        } else {
            nextOfKin.setPatient(this);
        }
        this.nextOfKin = nextOfKin;
    }

    @PrePersist
    protected void onCreate() {
        if (registrationDate == null) {
            registrationDate = LocalDateTime.now();
        }
    }
}
```

## Acceptance Criteria

### 1. Entity Structure and Annotations

**GIVEN** the Patient entity class
**WHEN** I inspect its structure
**THEN** it should:
- Use `Long` for primary key (not Integer)
- Have `@Entity` and `@Table(name = "patient")` annotations
- Include Lombok annotations for boilerplate reduction
- Have `@EntityListeners(AuditingEntityListener.class)` for audit support

### 2. Field Type Modernization

**GIVEN** the Patient entity fields
**WHEN** I check field types
**THEN** they should:
- Use `LocalDate` for dateOfBirth (not java.util.Date)
- Use `LocalDateTime` for registrationDate and audit fields
- Use `String` for phone (not long primitive)
- Use `Boolean` object for deleted flag (not primitive)

### 3. Validation Constraints

**GIVEN** a patient instance with invalid data
**WHEN** validation is triggered
**THEN** it should enforce:
- @NotBlank on firstName, fatherName, familyName, email, gender, phone, address
- @Email on email field
- @Past on dateOfBirth (cannot be future date)
- @Pattern on gender (Male|Female|Other only)
- @Pattern on phone (10-15 digits with optional +)
- @Size limits on text fields

### 4. Database Indexes

**GIVEN** the @Table annotation
**WHEN** I check index definitions
**THEN** it should have:
- Unique index on email (idx_patient_email)
- Index on phone for search (idx_patient_phone)
- Composite index on firstName+familyName (idx_patient_name)
- Index on blood_group_id foreign key (idx_patient_blood_group)

### 5. Relationship with BloodGroup

**GIVEN** a patient with blood group
**WHEN** I save the patient
**THEN** it should:
- Use @ManyToOne relationship (not @OneToOne - blood groups are reusable)
- Fetch blood group LAZILY (not eagerly)
- NOT cascade delete to blood group
- Enforce NOT NULL constraint on blood_group_id

### 6. Relationship with NextOfKin

**GIVEN** a patient with next of kin
**WHEN** I manage the relationship
**THEN** it should:
- Use @OneToOne bidirectional mapping
- Set mappedBy = "patient" on Patient side
- Cascade PERSIST and MERGE (not REMOVE or ALL)
- Use orphanRemoval = true (deleting patient deletes next of kin)
- Fetch LAZILY to avoid unnecessary queries

### 7. Bidirectional Relationship Helper

**GIVEN** I set a NextOfKin on a Patient
**WHEN** using the setNextOfKin() helper method
**THEN** it should:
- Set the patient reference on NextOfKin automatically
- Handle null values correctly
- Remove old nextOfKin reference if replaced

### 8. Audit Fields Auto-Population

**GIVEN** a new patient is created
**WHEN** the patient is saved
**THEN** audit fields should:
- Automatically populate createdDate with current timestamp
- Automatically populate lastModifiedDate
- Be non-updatable for createdDate

### 9. Registration Date Auto-Set

**GIVEN** a new patient without explicit registrationDate
**WHEN** the patient is persisted (@PrePersist)
**THEN** registrationDate should:
- Be automatically set to current LocalDateTime
- Be immutable (updatable = false)

### 10. Soft Delete Support

**GIVEN** a patient in the system
**WHEN** the patient is "deleted"
**THEN** the system should:
- Set deleted = true (not physically delete)
- Keep all patient data in database
- Default deleted to false for new patients

### 11. Email Uniqueness Constraint

**GIVEN** a patient with email "john@example.com" exists
**WHEN** I try to create another patient with same email
**THEN** database should:
- Reject the operation with unique constraint violation
- Have unique index enforcing this at database level

### 12. Column Naming Convention

**GIVEN** all Patient entity fields
**WHEN** mapped to database columns
**THEN** column names should:
- Use snake_case (first_name, not firstName or FirstName)
- Be lowercase (patient, not Patient or PATIENT)
- Match Spring Boot naming conventions

## Technical Implementation

### Database Migration Script (Flyway)

```sql
-- V2_2__migrate_patient_table.sql

-- Rename table to lowercase
ALTER TABLE Patients RENAME TO patient;

-- Modify ID column
ALTER TABLE patient
    CHANGE COLUMN patientId id BIGINT AUTO_INCREMENT;

-- Rename and modify columns to snake_case
ALTER TABLE patient
    ADD COLUMN first_name VARCHAR(100) AFTER id,
    ADD COLUMN father_name VARCHAR(100) AFTER first_name,
    ADD COLUMN family_name VARCHAR(100) AFTER father_name;

-- Migrate existing name data (assuming name was "FirstName FamilyName")
UPDATE patient
SET
    first_name = SUBSTRING_INDEX(name, ' ', 1),
    family_name = SUBSTRING_INDEX(name, ' ', -1),
    father_name = fatherName
WHERE name IS NOT NULL;

-- Drop old columns and rename
ALTER TABLE patient
    DROP COLUMN name,
    DROP COLUMN fatherName,
    DROP COLUMN familyName;

-- Rename other columns
ALTER TABLE patient
    CHANGE COLUMN dob date_of_birth DATE NOT NULL,
    CHANGE COLUMN joiningDate registration_date DATETIME NOT NULL,
    CHANGE COLUMN bloodGroup_id blood_group_id BIGINT NOT NULL,
    CHANGE COLUMN nextOfKin_id next_of_kin_id BIGINT;

-- Modify phone to VARCHAR
ALTER TABLE patient
    MODIFY COLUMN phone VARCHAR(20) NOT NULL;

-- Add email and address constraints
ALTER TABLE patient
    MODIFY COLUMN email VARCHAR(255) NOT NULL,
    MODIFY COLUMN address VARCHAR(500) NOT NULL;

-- Add new audit columns
ALTER TABLE patient
    ADD COLUMN created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP AFTER next_of_kin_id,
    ADD COLUMN last_modified_date DATETIME DEFAULT NULL AFTER created_date,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE AFTER last_modified_date;

-- Create indexes
CREATE UNIQUE INDEX idx_patient_email ON patient(email);
CREATE INDEX idx_patient_phone ON patient(phone);
CREATE INDEX idx_patient_name ON patient(first_name, family_name);
CREATE INDEX idx_patient_blood_group ON patient(blood_group_id);
CREATE INDEX idx_patient_deleted ON patient(deleted);

-- Set initial created_date to registration_date for existing records
UPDATE patient SET created_date = registration_date WHERE created_date IS NULL;
```

### Patient DTO

```java
package com.hospital.module.patient.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientDTO {

    private Long id;
    private String firstName;
    private String fatherName;
    private String familyName;
    private String email;
    private LocalDate dateOfBirth;
    private String gender;
    private String phone;
    private String address;
    private LocalDateTime registrationDate;
    private BloodGroupDTO bloodGroup;
    private NextOfKinDTO nextOfKin;

    // Computed field
    private Integer age;

    public Integer getAge() {
        if (dateOfBirth != null) {
            return LocalDate.now().getYear() - dateOfBirth.getYear();
        }
        return null;
    }
}
```

### Patient Mapper (MapStruct)

```java
package com.hospital.module.patient.mapper;

import com.hospital.domain.entity.Patient;
import com.hospital.module.patient.dto.PatientDTO;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface PatientMapper {

    @Mapping(target = "age", expression = "java(calculateAge(patient.getDateOfBirth()))")
    PatientDTO toDTO(Patient patient);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "registrationDate", ignore = true)
    @Mapping(target = "createdDate", ignore = true)
    @Mapping(target = "lastModifiedDate", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    Patient toEntity(PatientDTO dto);

    default Integer calculateAge(java.time.LocalDate dateOfBirth) {
        if (dateOfBirth != null) {
            return java.time.LocalDate.now().getYear() - dateOfBirth.getYear();
        }
        return null;
    }
}
```

### Create Patient Request DTO

```java
package com.hospital.module.patient.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreatePatientRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name must not exceed 100 characters")
    private String firstName;

    @NotBlank(message = "Father name is required")
    @Size(max = 100, message = "Father name must not exceed 100 characters")
    private String fatherName;

    @NotBlank(message = "Family name is required")
    @Size(max = 100, message = "Family name must not exceed 100 characters")
    private String familyName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotNull(message = "Date of birth is required")
    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    @NotBlank(message = "Gender is required")
    @Pattern(regexp = "^(Male|Female|Other)$", message = "Gender must be Male, Female, or Other")
    private String gender;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Invalid phone number format")
    private String phone;

    @NotBlank(message = "Address is required")
    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    @NotNull(message = "Blood group ID is required")
    private Long bloodGroupId;

    @Valid
    private NextOfKinDTO nextOfKin;
}
```

## Business Rules to Preserve

From `ReceptioniestListener.java` and `Patient.java`:

1. **Email Uniqueness:** Patient email must be unique across all patients
2. **Required Fields:** firstName, fatherName, familyName, email, dateOfBirth, gender, phone, address are mandatory
3. **Blood Group Required:** Every patient must be assigned a blood group
4. **Next of Kin Required:** Every patient must have next of kin contact information
5. **Registration Date Auto-Set:** Registration date is automatically set to current timestamp on creation
6. **Phone Format:** Phone must be numeric (10-15 digits), optional + prefix for international
7. **Gender Values:** Gender restricted to "Male", "Female", or "Other"
8. **Date of Birth Constraint:** Date of birth must be in the past (cannot register unborn patients)
9. **Age Calculation:** Patient age is calculated from date of birth for reporting
10. **Cascade to Next of Kin:** Deleting patient should delete their next of kin (orphan removal)
11. **Blood Group Independence:** Deleting patient should NOT delete blood group (it's a reference type)
12. **Soft Delete:** Patients are marked as deleted (deleted=true) not physically removed

## Testing Requirements

### Unit Tests

```java
package com.hospital.domain.entity;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest
class PatientEntityTest {

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void patient_WhenSaved_ShouldGenerateId() {
        // Arrange
        BloodGroup bloodGroup = createAndSaveBloodGroup("O+");

        Patient patient = Patient.builder()
                .firstName("Ahmed")
                .fatherName("Hassan")
                .familyName("Ali")
                .email("ahmed.ali@example.com")
                .dateOfBirth(LocalDate.of(1990, 5, 15))
                .gender("Male")
                .phone("1234567890")
                .address("123 Cairo Street")
                .registrationDate(LocalDateTime.now())
                .bloodGroup(bloodGroup)
                .build();

        // Act
        Patient saved = entityManager.persistAndFlush(patient);

        // Assert
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getId()).isGreaterThan(0L);
    }

    @Test
    void patient_WhenSavedWithNextOfKin_ShouldCascadePersist() {
        // Arrange
        BloodGroup bloodGroup = createAndSaveBloodGroup("A+");

        NextOfKin nextOfKin = NextOfKin.builder()
                .name("Fatima Ali")
                .relationship("Sister")
                .phone("0987654321")
                .address("456 Alexandria St")
                .build();

        Patient patient = Patient.builder()
                .firstName("Mohammed")
                .fatherName("Ibrahim")
                .familyName("Ahmed")
                .email("mohammed@example.com")
                .dateOfBirth(LocalDate.of(1985, 3, 20))
                .gender("Male")
                .phone("1122334455")
                .address("789 Giza Ave")
                .registrationDate(LocalDateTime.now())
                .bloodGroup(bloodGroup)
                .build();

        patient.setNextOfKin(nextOfKin);

        // Act
        Patient saved = entityManager.persistAndFlush(patient);
        entityManager.clear();

        // Assert
        Patient loaded = entityManager.find(Patient.class, saved.getId());
        assertThat(loaded.getNextOfKin()).isNotNull();
        assertThat(loaded.getNextOfKin().getName()).isEqualTo("Fatima Ali");
        assertThat(loaded.getNextOfKin().getPatient()).isEqualTo(loaded);
    }

    @Test
    void patient_WhenNextOfKinRemoved_ShouldOrphanRemove() {
        // Arrange
        BloodGroup bloodGroup = createAndSaveBloodGroup("B+");

        NextOfKin nextOfKin = NextOfKin.builder()
                .name("Sarah Hassan")
                .relationship("Mother")
                .phone("5544332211")
                .address("321 Luxor Road")
                .build();

        Patient patient = Patient.builder()
                .firstName("Layla")
                .fatherName("Khalid")
                .familyName("Omar")
                .email("layla@example.com")
                .dateOfBirth(LocalDate.of(1992, 7, 10))
                .gender("Female")
                .phone("6677889900")
                .address("654 Aswan St")
                .registrationDate(LocalDateTime.now())
                .bloodGroup(bloodGroup)
                .build();

        patient.setNextOfKin(nextOfKin);
        Patient saved = entityManager.persistAndFlush(patient);
        Long nextOfKinId = saved.getNextOfKin().getId();

        entityManager.clear();

        // Act
        Patient loaded = entityManager.find(Patient.class, saved.getId());
        loaded.setNextOfKin(null);
        entityManager.flush();
        entityManager.clear();

        // Assert
        NextOfKin orphan = entityManager.find(NextOfKin.class, nextOfKinId);
        assertThat(orphan).isNull(); // Should be deleted due to orphanRemoval
    }

    @Test
    void patient_WhenDeleted_ShouldNotDeleteBloodGroup() {
        // Arrange
        BloodGroup bloodGroup = createAndSaveBloodGroup("AB+");

        Patient patient = Patient.builder()
                .firstName("Omar")
                .fatherName("Youssef")
                .familyName("Mahmoud")
                .email("omar@example.com")
                .dateOfBirth(LocalDate.of(1988, 11, 25))
                .gender("Male")
                .phone("9988776655")
                .address("987 Suez Canal Road")
                .registrationDate(LocalDateTime.now())
                .bloodGroup(bloodGroup)
                .build();

        Patient saved = entityManager.persistAndFlush(patient);
        Long bloodGroupId = saved.getBloodGroup().getId();

        entityManager.clear();

        // Act
        Patient loaded = entityManager.find(Patient.class, saved.getId());
        entityManager.remove(loaded);
        entityManager.flush();
        entityManager.clear();

        // Assert
        BloodGroup stillExists = entityManager.find(BloodGroup.class, bloodGroupId);
        assertThat(stillExists).isNotNull(); // Blood group should still exist
    }

    @Test
    void patient_RegistrationDate_ShouldAutoSetOnPrePersist() {
        // Arrange
        BloodGroup bloodGroup = createAndSaveBloodGroup("O-");

        Patient patient = Patient.builder()
                .firstName("Nour")
                .fatherName("Ali")
                .familyName("Farouk")
                .email("nour@example.com")
                .dateOfBirth(LocalDate.of(1995, 2, 14))
                .gender("Female")
                .phone("1231231234")
                .address("111 Port Said St")
                .bloodGroup(bloodGroup)
                // NO registrationDate set
                .build();

        // Act
        Patient saved = entityManager.persistAndFlush(patient);

        // Assert
        assertThat(saved.getRegistrationDate()).isNotNull();
        assertThat(saved.getRegistrationDate()).isBefore(LocalDateTime.now().plusSeconds(1));
    }

    @Test
    void patient_SoftDelete_ShouldMarkAsDeleted() {
        // Arrange
        BloodGroup bloodGroup = createAndSaveBloodGroup("A-");

        Patient patient = Patient.builder()
                .firstName("Hana")
                .fatherName("Karim")
                .familyName("Nasser")
                .email("hana@example.com")
                .dateOfBirth(LocalDate.of(1993, 9, 5))
                .gender("Female")
                .phone("4564564567")
                .address("222 Mansoura Ave")
                .registrationDate(LocalDateTime.now())
                .bloodGroup(bloodGroup)
                .deleted(false)
                .build();

        Patient saved = entityManager.persistAndFlush(patient);
        entityManager.clear();

        // Act
        Patient loaded = entityManager.find(Patient.class, saved.getId());
        loaded.setDeleted(true);
        entityManager.flush();
        entityManager.clear();

        // Assert
        Patient softDeleted = entityManager.find(Patient.class, saved.getId());
        assertThat(softDeleted).isNotNull();
        assertThat(softDeleted.getDeleted()).isTrue();
    }

    @Test
    void patient_EqualsAndHashCode_ShouldBeBasedOnId() {
        // Arrange
        Patient patient1 = Patient.builder().id(1L).build();
        Patient patient2 = Patient.builder().id(1L).build();
        Patient patient3 = Patient.builder().id(2L).build();

        // Assert
        assertThat(patient1).isEqualTo(patient2);
        assertThat(patient1).isNotEqualTo(patient3);
        assertThat(patient1.hashCode()).isEqualTo(patient2.hashCode());
    }

    private BloodGroup createAndSaveBloodGroup(String type) {
        BloodGroup bg = new BloodGroup();
        bg.setBloodType(type);
        return entityManager.persistAndFlush(bg);
    }
}
```

### Validation Tests

```java
package com.hospital.domain.entity;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

class PatientValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setup() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void patient_WithValidData_ShouldPassValidation() {
        // Arrange
        BloodGroup bloodGroup = new BloodGroup();
        bloodGroup.setId(1L);
        bloodGroup.setBloodType("O+");

        Patient patient = Patient.builder()
                .firstName("Ali")
                .fatherName("Hassan")
                .familyName("Omar")
                .email("ali@example.com")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .gender("Male")
                .phone("1234567890")
                .address("123 Test Street")
                .registrationDate(LocalDateTime.now())
                .bloodGroup(bloodGroup)
                .build();

        // Act
        Set<ConstraintViolation<Patient>> violations = validator.validate(patient);

        // Assert
        assertThat(violations).isEmpty();
    }

    @Test
    void patient_WithBlankFirstName_ShouldFailValidation() {
        // Arrange
        Patient patient = Patient.builder()
                .firstName("")
                .fatherName("Hassan")
                .familyName("Omar")
                .email("test@example.com")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .gender("Male")
                .phone("1234567890")
                .address("123 Test Street")
                .build();

        // Act
        Set<ConstraintViolation<Patient>> violations = validator.validate(patient);

        // Assert
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getMessage().contains("First name is required"));
    }

    @Test
    void patient_WithInvalidEmail_ShouldFailValidation() {
        // Arrange
        Patient patient = Patient.builder()
                .firstName("Ali")
                .fatherName("Hassan")
                .familyName("Omar")
                .email("not-an-email")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .gender("Male")
                .phone("1234567890")
                .address("123 Test Street")
                .build();

        // Act
        Set<ConstraintViolation<Patient>> violations = validator.validate(patient);

        // Assert
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getMessage().contains("Email must be valid"));
    }

    @Test
    void patient_WithFutureDateOfBirth_ShouldFailValidation() {
        // Arrange
        Patient patient = Patient.builder()
                .firstName("Ali")
                .fatherName("Hassan")
                .familyName("Omar")
                .email("ali@example.com")
                .dateOfBirth(LocalDate.now().plusDays(1))
                .gender("Male")
                .phone("1234567890")
                .address("123 Test Street")
                .build();

        // Act
        Set<ConstraintViolation<Patient>> violations = validator.validate(patient);

        // Assert
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getMessage().contains("Date of birth must be in the past"));
    }

    @Test
    void patient_WithInvalidGender_ShouldFailValidation() {
        // Arrange
        Patient patient = Patient.builder()
                .firstName("Ali")
                .fatherName("Hassan")
                .familyName("Omar")
                .email("ali@example.com")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .gender("Invalid")
                .phone("1234567890")
                .address("123 Test Street")
                .build();

        // Act
        Set<ConstraintViolation<Patient>> violations = validator.validate(patient);

        // Assert
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getMessage().contains("Gender must be Male, Female, or Other"));
    }

    @Test
    void patient_WithInvalidPhoneFormat_ShouldFailValidation() {
        // Arrange
        Patient patient = Patient.builder()
                .firstName("Ali")
                .fatherName("Hassan")
                .familyName("Omar")
                .email("ali@example.com")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .gender("Male")
                .phone("123") // Too short
                .address("123 Test Street")
                .build();

        // Act
        Set<ConstraintViolation<Patient>> violations = validator.validate(patient);

        // Assert
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getMessage().contains("Invalid phone number format"));
    }
}
```

### Test Coverage Target
- **Unit Tests:** 95%+ coverage for entity class
- **Validation Tests:** All validation annotations tested
- **Relationship Tests:** All cascade and orphan removal scenarios

## Rollback Plan

1. **Phase 1 Rollback (Migration Script Fails):**
   - Flyway automatically rolls back failed migrations
   - Restore from database backup if needed
   - Fix migration script issues before retry

2. **Phase 2 Rollback (Entity Has Issues):**
   - Keep legacy Patient.java in `legacy_backup/` folder
   - Feature flag: `feature.patient.use-new-entity=false`
   - Revert commit and fix issues

3. **Data Integrity Verification:**
   ```sql
   -- Verify no data loss after migration
   SELECT COUNT(*) FROM patient;
   SELECT COUNT(*) FROM patient WHERE email IS NULL OR first_name IS NULL;
   SELECT COUNT(*) FROM patient WHERE blood_group_id IS NULL;
   ```

## Definition of Done

- [ ] Patient entity class updated with Jakarta Persistence annotations
- [ ] All fields use modern Java types (LocalDate, LocalDateTime, String for phone)
- [ ] Validation annotations added to all required fields
- [ ] Database indexes defined in @Table annotation
- [ ] BloodGroup relationship changed to @ManyToOne with LAZY fetch
- [ ] NextOfKin relationship uses orphanRemoval = true
- [ ] Cascade types changed from ALL to PERSIST/MERGE
- [ ] Bidirectional relationship helper method for NextOfKin
- [ ] @PrePersist method for auto-setting registrationDate
- [ ] Soft delete field added (deleted Boolean)
- [ ] Audit fields added (createdDate, lastModifiedDate)
- [ ] equals() and hashCode() based on ID
- [ ] Flyway migration script created and tested on staging
- [ ] PatientDTO and CreatePatientRequest DTOs created
- [ ] PatientMapper (MapStruct) created with age calculation
- [ ] Unit tests written and passing (10+ tests)
- [ ] Validation tests written and passing (6+ tests)
- [ ] No data loss verified after migration
- [ ] All relationships tested (cascade, orphan removal, lazy loading)
- [ ] Code review completed and approved
- [ ] Documentation updated in project wiki
