# HMS-DOM-003: Doctor Entity Migration to Spring Data JPA

## Story Information

- **Story ID:** HMS-DOM-003
- **Title:** Migrate Doctor Entity from Hibernate 4 to Spring Data JPA
- **Module:** Doctor Management
- **Phase:** 2 (Domain Model Migration)
- **Priority:** High
- **Estimated Effort:** 2 hours
- **Dependencies:** HMS-DOM-001 (Employee Entity)

## Description

As a developer, I want to migrate the Doctor entity from Hibernate 4.3.1 to modern Spring Data JPA, ensuring it properly extends Employee and maintains the JOINED inheritance strategy for type-specific functionality.

## Current State (Legacy Entity)

```java
// Doctor.java - Hibernate 4.3.1
@Entity
@Table(name = "Doctor")
@PrimaryKeyJoinColumn(name = "EmployeeId")
public class Doctor extends Employee implements Serializable {
    // No additional fields currently
    // Inherits all from Employee
}
```

**Problems with Current Implementation:**
- Table name uses PascalCase ("Doctor")
- Join column name uses PascalCase ("EmployeeId")
- No doctor-specific fields (specialization, license number, etc.)
- Missing validation
- No indexes

## Target State (Modern JPA Entity)

```java
// Doctor.java - Modern Spring Data JPA
package com.hospital.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(
    name = "doctor",
    indexes = {
        @Index(name = "idx_doctor_specialization", columnList = "specialization"),
        @Index(name = "idx_doctor_license", columnList = "license_number", unique = true)
    }
)
@PrimaryKeyJoinColumn(name = "employee_id")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class Doctor extends Employee {

    @NotBlank(message = "Specialization is required")
    @Size(max = 100, message = "Specialization must not exceed 100 characters")
    @Column(name = "specialization", nullable = false, length = 100)
    private String specialization;

    @NotBlank(message = "License number is required")
    @Size(max = 50, message = "License number must not exceed 50 characters")
    @Column(name = "license_number", nullable = false, unique = true, length = 50)
    private String licenseNumber;

    @Column(name = "consultation_fee", precision = 10, scale = 2)
    private Double consultationFee;

    @Column(name = "available_for_consultation", nullable = false)
    @Builder.Default
    private Boolean availableForConsultation = true;

    @Size(max = 500, message = "Bio must not exceed 500 characters")
    @Column(name = "bio", length = 500)
    private String bio;
}
```

## Acceptance Criteria

### 1. Inheritance Strategy

**GIVEN** the Doctor entity
**WHEN** I check its inheritance mapping
**THEN** it should:
- Extend Employee class
- Use @PrimaryKeyJoinColumn(name = "employee_id")
- Share the same ID as Employee (JOINED table strategy)
- Inherit all Employee fields and relationships

### 2. Doctor-Specific Fields

**GIVEN** a Doctor entity
**WHEN** I create a new doctor
**THEN** it should have:
- specialization (required, max 100 chars)
- licenseNumber (required, unique, max 50 chars)
- consultationFee (optional, decimal)
- availableForConsultation (boolean, default true)
- bio (optional, max 500 chars)

### 3. License Number Uniqueness

**GIVEN** a doctor with license "DOC123456" exists
**WHEN** I try to create another doctor with same license
**THEN** the system should:
- Reject with unique constraint violation
- Have unique index on license_number

### 4. Validation Constraints

**GIVEN** a Doctor instance
**WHEN** validation is triggered
**THEN** it should enforce:
- @NotBlank on specialization and licenseNumber
- @Size limits on all string fields
- Inherit all Employee validations

### 5. Query Optimization

**GIVEN** the Doctor table
**WHEN** I query by specialization
**THEN** it should:
- Use idx_doctor_specialization index
- Perform efficiently for large datasets

## Technical Implementation

### Database Migration Script

```sql
-- V2_3__migrate_doctor_table.sql

-- Rename table and columns
ALTER TABLE Doctor RENAME TO doctor;

ALTER TABLE doctor
    CHANGE COLUMN EmployeeId employee_id BIGINT;

-- Add new doctor-specific fields
ALTER TABLE doctor
    ADD COLUMN specialization VARCHAR(100) NOT NULL DEFAULT 'General Practice',
    ADD COLUMN license_number VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN consultation_fee DECIMAL(10,2) DEFAULT NULL,
    ADD COLUMN available_for_consultation BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN bio VARCHAR(500) DEFAULT NULL;

-- Create indexes
CREATE UNIQUE INDEX idx_doctor_license ON doctor(license_number);
CREATE INDEX idx_doctor_specialization ON doctor(specialization);

-- Update existing records with temporary default values
UPDATE doctor SET license_number = CONCAT('LIC', employee_id) WHERE license_number = 'PENDING';
```

### Doctor DTO

```java
package com.hospital.module.employee.dto;

import lombok.*;

@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class DoctorDTO extends EmployeeDTO {

    private String specialization;
    private String licenseNumber;
    private Double consultationFee;
    private Boolean availableForConsultation;
    private String bio;
}
```

## Business Rules to Preserve

1. **Inheritance:** Doctor IS-A Employee (all employee rules apply)
2. **License Uniqueness:** License number must be unique across all doctors
3. **Specialization Required:** Every doctor must have a specialization
4. **Default Availability:** New doctors are available for consultation by default
5. **Fee Optional:** Consultation fee is optional (some doctors may not charge)

## Testing Requirements

```java
@DataJpaTest
class DoctorEntityTest {

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void doctor_ShouldInheritFromEmployee() {
        // Arrange
        Category category = createAndSaveCategory();

        Doctor doctor = new Doctor();
        doctor.setFirstName("Ahmed");
        doctor.setFatherName("Hassan");
        doctor.setFamilyName("Omar");
        doctor.setUsername("dr.ahmed");
        doctor.setEmail("ahmed@hospital.com");
        doctor.setPassword("password");
        doctor.setAddress("123 Medical St");
        doctor.setGender("Male");
        doctor.setPhone("1234567890");
        doctor.setJoinDate(LocalDateTime.now());
        doctor.setDateOfBirth(LocalDate.of(1980, 5, 15));
        doctor.setCategory(category);
        doctor.setSpecialization("Cardiology");
        doctor.setLicenseNumber("DOC123456");

        // Act
        Doctor saved = entityManager.persistAndFlush(doctor);

        // Assert
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getFirstName()).isEqualTo("Ahmed");
        assertThat(saved.getSpecialization()).isEqualTo("Cardiology");
    }

    @Test
    void doctor_WithDuplicateLicense_ShouldFail() {
        // Arrange
        Category category = createAndSaveCategory();

        Doctor doctor1 = createDoctor(category, "DOC999888");
        entityManager.persistAndFlush(doctor1);

        Doctor doctor2 = createDoctor(category, "DOC999888"); // Same license

        // Act & Assert
        assertThatThrownBy(() -> entityManager.persistAndFlush(doctor2))
                .isInstanceOf(PersistenceException.class);
    }

    private Category createAndSaveCategory() {
        Category cat = new Category();
        cat.setCategoryName("Medical");
        return entityManager.persistAndFlush(cat);
    }

    private Doctor createDoctor(Category category, String license) {
        Doctor doctor = new Doctor();
        doctor.setFirstName("Test");
        doctor.setFatherName("Test");
        doctor.setFamilyName("Doctor");
        doctor.setUsername("test" + System.nanoTime());
        doctor.setEmail("test" + System.nanoTime() + "@test.com");
        doctor.setPassword("password");
        doctor.setAddress("123 St");
        doctor.setGender("Male");
        doctor.setPhone("1234567890");
        doctor.setJoinDate(LocalDateTime.now());
        doctor.setDateOfBirth(LocalDate.of(1980, 1, 1));
        doctor.setCategory(category);
        doctor.setSpecialization("General");
        doctor.setLicenseNumber(license);
        return doctor;
    }
}
```

## Definition of Done

- [ ] Doctor entity extends Employee with JOINED inheritance
- [ ] All doctor-specific fields added with validation
- [ ] Database migration script created and tested
- [ ] Unique index on license_number
- [ ] Index on specialization for queries
- [ ] DoctorDTO created extending EmployeeDTO
- [ ] Unit tests written and passing
- [ ] Integration test verifies inheritance works
- [ ] Code review completed
- [ ] Documentation updated
