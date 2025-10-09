# HMS-DOM-001: Employee Entity Migration to Modern JPA

## Story Information

- **Story ID:** HMS-DOM-001
- **Title:** Migrate Employee Entity from Hibernate 4 to Modern JPA/Hibernate 6
- **Module:** Domain Model - Employee
- **Phase:** 2 (Domain Model Migration)
- **Priority:** Critical
- **Estimated Effort:** 4 hours
- **Dependencies:** HMS-INF-001 (Spring Boot Setup), HMS-INF-002 (Database Config)

## Description

As a developer, I want to migrate the Employee entity from Hibernate 4.3.1 annotations to modern JPA/Hibernate 6.5 with proper relationships, auditing, and validation, so that it follows Spring Boot best practices and enables Spring Data JPA repositories.

## Current State (Legacy Entity)

```java
// Employee.java - Hibernate 4.3.1
@Entity
@Table(name = "Employee")
@Inheritance(strategy = InheritanceType.JOINED)
public class Employee implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "EmployeeId")
    private int employeeId;

    @Column(name = "FirstName")
    private String firstName;

    @Column(name = "FatherName")
    private String fatherName;

    @Column(name = "FamilyName")
    private String familyName;

    @Column(name = "Username")
    private String username;

    @Column(name = "Email")
    private String email;

    @Column(name = "Password")
    private String password;

    @Column(name = "Photo")
    private String photo;

    @Column(name = "Address")
    private String address;

    @Column(name = "Gender")
    private String gender;

    @Column(name = "Phone")
    private String phone;

    @Column(name = "JoinDate")
    @Temporal(TemporalType.TIMESTAMP)
    private Date joinDate;

    @Column(name = "DOB")
    @Temporal(TemporalType.DATE)
    private Date dob;

    @ManyToOne
    @JoinColumn(name = "CategoryID")
    private Category category;

    @OneToMany(mappedBy = "employee", cascade = CascadeType.ALL)
    private List<Qualification> qualifications;

    @OneToMany(mappedBy = "employee", cascade = CascadeType.ALL)
    private List<WorkExperince> workExperinces;

    // Getters and setters...
}
```

**Problems with Current Implementation:**
- Uses `int` primitive for ID (can't represent null)
- Uses legacy `java.util.Date` (not timezone-aware)
- No auditing fields (createdBy, createdDate, etc.)
- No soft delete support
- Column names don't follow Java naming conventions
- No validation annotations
- No indexes on frequently queried columns (email, username)
- Typo in WorkExperince (should be WorkExperience)
- No `@ToString` or equals/hashCode methods
- Uses `CascadeType.ALL` which includes REMOVE (dangerous)

## Target State (Modern JPA Entity)

```java
// Employee.java - Modern JPA/Hibernate 6
@Entity
@Table(
    name = "employee",
    indexes = {
        @Index(name = "idx_employee_email", columnList = "email", unique = true),
        @Index(name = "idx_employee_username", columnList = "username", unique = true),
        @Index(name = "idx_employee_category", columnList = "category_id")
    }
)
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"password", "photo", "qualifications", "workExperiences"})
@EqualsAndHashCode(of = "id")
@EntityListeners(AuditingEntityListener.class)
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "First name is required")
    @Size(max = 100)
    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @NotBlank(message = "Father name is required")
    @Size(max = 100)
    @Column(name = "father_name", nullable = false, length = 100)
    private String fatherName;

    @NotBlank(message = "Family name is required")
    @Size(max = 100)
    @Column(name = "family_name", nullable = false, length = 100)
    private String familyName;

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50)
    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @NotBlank(message = "Password is required")
    @Column(name = "password", nullable = false, length = 255)
    private String password;

    @Lob
    @Column(name = "photo", columnDefinition = "LONGTEXT")
    private String photo;

    @NotBlank(message = "Address is required")
    @Size(max = 500)
    @Column(name = "address", nullable = false, length = 500)
    private String address;

    @NotBlank(message = "Gender is required")
    @Pattern(regexp = "^(Male|Female|Other)$")
    @Column(name = "gender", nullable = false, length = 10)
    private String gender;

    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$")
    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "join_date", nullable = false, updatable = false)
    private LocalDateTime joinDate;

    @NotNull(message = "Date of birth is required")
    @Past(message = "Date of birth must be in the past")
    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    @NotNull(message = "Category is required")
    private Category category;

    @OneToMany(
        mappedBy = "employee",
        cascade = {CascadeType.PERSIST, CascadeType.MERGE},
        orphanRemoval = true
    )
    @Builder.Default
    private List<Qualification> qualifications = new ArrayList<>();

    @OneToMany(
        mappedBy = "employee",
        cascade = {CascadeType.PERSIST, CascadeType.MERGE},
        orphanRemoval = true
    )
    @Builder.Default
    private List<WorkExperience> workExperiences = new ArrayList<>();

    @CreatedDate
    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDateTime createdDate;

    @LastModifiedDate
    @Column(name = "last_modified_date")
    private LocalDateTime lastModifiedDate;

    @CreatedBy
    @Column(name = "created_by", length = 50, updatable = false)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "last_modified_by", length = 50)
    private String lastModifiedBy;

    @Column(name = "deleted", nullable = false)
    @Builder.Default
    private Boolean deleted = false;

    // Helper methods for bidirectional relationships
    public void addQualification(Qualification qualification) {
        qualifications.add(qualification);
        qualification.setEmployee(this);
    }

    public void removeQualification(Qualification qualification) {
        qualifications.remove(qualification);
        qualification.setEmployee(null);
    }

    public void addWorkExperience(WorkExperience workExperience) {
        workExperiences.add(workExperience);
        workExperience.setEmployee(this);
    }

    public void removeWorkExperience(WorkExperience workExperience) {
        workExperiences.remove(workExperience);
        workExperience.setEmployee(null);
    }
}
```

## Acceptance Criteria

### 1. Entity Annotations

**GIVEN** the Employee entity class
**WHEN** I inspect its annotations
**THEN** it should have:
- @Entity annotation
- @Table with name "employee" (lowercase)
- @Inheritance(strategy = InheritanceType.JOINED)
- Lombok annotations (@Getter, @Setter, @NoArgsConstructor, @AllArgsConstructor, @Builder)
- @EntityListeners(AuditingEntityListener.class) for auditing

### 2. Primary Key

**GIVEN** the Employee entity
**WHEN** I check the ID field
**THEN** it should:
- Use Long type (not int)
- Have @Id and @GeneratedValue(strategy = GenerationType.IDENTITY)
- Be named "id" (not "employeeId")

### 3. Date/Time Fields

**GIVEN** the Employee entity
**WHEN** I check date fields
**THEN** they should:
- Use LocalDateTime for joinDate (not java.util.Date)
- Use LocalDate for dateOfBirth (not Date)
- Have proper column definitions

### 4. Validation Annotations

**GIVEN** the Employee entity fields
**WHEN** I check for validation
**THEN** each field should have appropriate constraints:
- @NotBlank for required String fields
- @Email for email field
- @Pattern for phone and gender
- @Past for dateOfBirth
- @Size for length constraints

### 5. Database Indexes

**GIVEN** the @Table annotation
**WHEN** I check for indexes
**THEN** it should have:
- Unique index on email
- Unique index on username
- Index on category_id (foreign key)

### 6. Relationship Mappings

**GIVEN** the Employee entity relationships
**WHEN** I check cascade types
**THEN** they should:
- Use {CascadeType.PERSIST, CascadeType.MERGE} (not ALL)
- Have orphanRemoval = true for qualifications and workExperiences
- Use FetchType.LAZY for category (avoid N+1 queries)

### 7. Auditing Fields

**GIVEN** the Employee entity
**WHEN** an employee is created or updated
**THEN** auditing fields should be automatically populated:
- createdDate (set on creation)
- lastModifiedDate (updated on modification)
- createdBy (username of creator)
- lastModifiedBy (username of last modifier)

### 8. Soft Delete Support

**GIVEN** the Employee entity
**WHEN** I check for soft delete
**THEN** it should have:
- deleted Boolean field (default false)
- Support for marking as deleted without physical deletion

### 9. Bidirectional Relationship Helpers

**GIVEN** the Employee entity
**WHEN** I add a qualification or work experience
**THEN** helper methods should:
- Add the child entity to the collection
- Set the parent reference on the child
- Maintain bidirectional consistency

### 10. Equals and HashCode

**GIVEN** two Employee instances
**WHEN** I compare them
**THEN** equals() and hashCode() should:
- Be based only on ID field
- Handle null IDs properly (transient entities)

## Technical Implementation

### Database Migration Script (Flyway)

```sql
-- V2_1__modernize_employee_table.sql

-- Rename table to lowercase
ALTER TABLE Employee RENAME TO employee;

-- Rename columns to snake_case
ALTER TABLE employee
    CHANGE COLUMN EmployeeId id BIGINT AUTO_INCREMENT,
    CHANGE COLUMN FirstName first_name VARCHAR(100) NOT NULL,
    CHANGE COLUMN FatherName father_name VARCHAR(100) NOT NULL,
    CHANGE COLUMN FamilyName family_name VARCHAR(100) NOT NULL,
    CHANGE COLUMN Username username VARCHAR(50) NOT NULL,
    CHANGE COLUMN Email email VARCHAR(255) NOT NULL,
    CHANGE COLUMN Password password VARCHAR(255) NOT NULL,
    CHANGE COLUMN Photo photo LONGTEXT,
    CHANGE COLUMN Address address VARCHAR(500) NOT NULL,
    CHANGE COLUMN Gender gender VARCHAR(10) NOT NULL,
    CHANGE COLUMN Phone phone VARCHAR(20) NOT NULL,
    CHANGE COLUMN JoinDate join_date DATETIME NOT NULL,
    CHANGE COLUMN DOB date_of_birth DATE NOT NULL,
    CHANGE COLUMN CategoryID category_id BIGINT NOT NULL;

-- Add new auditing columns
ALTER TABLE employee
    ADD COLUMN created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP AFTER date_of_birth,
    ADD COLUMN last_modified_date DATETIME DEFAULT NULL AFTER created_date,
    ADD COLUMN created_by VARCHAR(50) DEFAULT NULL AFTER last_modified_date,
    ADD COLUMN last_modified_by VARCHAR(50) DEFAULT NULL AFTER created_by,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE AFTER last_modified_by;

-- Add indexes for performance
CREATE UNIQUE INDEX idx_employee_email ON employee(email);
CREATE UNIQUE INDEX idx_employee_username ON employee(username);
CREATE INDEX idx_employee_category ON employee(category_id);
CREATE INDEX idx_employee_deleted ON employee(deleted);

-- Update existing records to set created_date = join_date
UPDATE employee SET created_date = join_date WHERE created_date IS NULL;
```

### JPA Auditing Configuration

```java
package com.hospital.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorProvider")
public class JpaAuditingConfig {

    @Bean
    public AuditorAware<String> auditorProvider() {
        return () -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()
                    || authentication.getPrincipal().equals("anonymousUser")) {
                return Optional.of("system");
            }
            return Optional.of(authentication.getName());
        };
    }
}
```

### Entity Subclasses Update

```java
// Doctor.java
@Entity
@Table(name = "doctor")
@PrimaryKeyJoinColumn(name = "employee_id")
public class Doctor extends Employee {
    // Doctor-specific fields if any
}

// Nurse.java
@Entity
@Table(name = "nurse")
@PrimaryKeyJoinColumn(name = "employee_id")
public class Nurse extends Employee {
    // Nurse-specific fields if any
}

// Similarly for Pharmacist, Receptionist, Accountant, Lab, Xray
```

## Business Rules to Preserve

1. **Email Uniqueness:** Email must be unique across all employees
2. **Username Uniqueness:** Username must be unique across all employees
3. **Password Security:** Password stored as encrypted string (BCrypt hash)
4. **Join Date Immutability:** Join date should not be changed after creation
5. **Category Required:** Every employee must belong to a category
6. **Inheritance:** Employee types (Doctor, Nurse, etc.) use JOINED table inheritance
7. **Qualification Ownership:** Qualifications belong to employee (orphan removal)
8. **Work Experience Ownership:** Work experiences belong to employee (orphan removal)
9. **Photo Storage:** Photo stored as Base64 LONGTEXT
10. **Soft Delete:** Deleted employees remain in database with deleted=true flag

## Testing Requirements

### Unit Tests

```java
@DataJpaTest
class EmployeeEntityTest {

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void employee_WhenSaved_ShouldGenerateId() {
        // Arrange
        Category category = new Category();
        category.setCategoryName("Test Category");
        entityManager.persist(category);

        Employee employee = Employee.builder()
                .firstName("John")
                .fatherName("Michael")
                .familyName("Doe")
                .username("johndoe")
                .email("john@test.com")
                .password("encodedPassword")
                .address("123 Main St")
                .gender("Male")
                .phone("1234567890")
                .joinDate(LocalDateTime.now())
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .category(category)
                .build();

        // Act
        Employee saved = entityManager.persistAndFlush(employee);

        // Assert
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getId()).isGreaterThan(0L);
    }

    @Test
    void employee_WhenSavedWithQualifications_ShouldCascadePersist() {
        // Arrange
        Category category = new Category();
        category.setCategoryName("Test Category");
        entityManager.persist(category);

        Qualification qualification = Qualification.builder()
                .instituteName("Harvard")
                .qualificationName("MD")
                .degree("Medicine")
                .qualificationDate("2020-06-01")
                .build();

        Employee employee = Employee.builder()
                .firstName("Jane")
                .fatherName("Robert")
                .familyName("Smith")
                .username("janesmith")
                .email("jane@test.com")
                .password("encodedPassword")
                .address("456 Oak Ave")
                .gender("Female")
                .phone("0987654321")
                .joinDate(LocalDateTime.now())
                .dateOfBirth(LocalDate.of(1985, 5, 15))
                .category(category)
                .build();

        employee.addQualification(qualification);

        // Act
        Employee saved = entityManager.persistAndFlush(employee);

        // Assert
        assertThat(saved.getQualifications()).hasSize(1);
        assertThat(saved.getQualifications().get(0).getId()).isNotNull();
        assertThat(saved.getQualifications().get(0).getEmployee()).isEqualTo(saved);
    }

    @Test
    void employee_WhenQualificationRemoved_ShouldOrphanRemove() {
        // Arrange
        Category category = new Category();
        category.setCategoryName("Test Category");
        entityManager.persist(category);

        Qualification qualification = Qualification.builder()
                .instituteName("MIT")
                .qualificationName("PhD")
                .degree("Computer Science")
                .qualificationDate("2018-05-20")
                .build();

        Employee employee = Employee.builder()
                .firstName("Alex")
                .fatherName("Thomas")
                .familyName("Johnson")
                .username("alexjohnson")
                .email("alex@test.com")
                .password("encodedPassword")
                .address("789 Elm St")
                .gender("Male")
                .phone("1122334455")
                .joinDate(LocalDateTime.now())
                .dateOfBirth(LocalDate.of(1988, 8, 10))
                .category(category)
                .build();

        employee.addQualification(qualification);
        Employee saved = entityManager.persistAndFlush(employee);
        Long qualificationId = saved.getQualifications().get(0).getId();

        entityManager.clear();

        // Act
        Employee loaded = entityManager.find(Employee.class, saved.getId());
        loaded.getQualifications().clear();
        entityManager.flush();
        entityManager.clear();

        // Assert
        Qualification orphan = entityManager.find(Qualification.class, qualificationId);
        assertThat(orphan).isNull(); // Should be deleted due to orphanRemoval
    }

    @Test
    void employee_EqualsAndHashCode_ShouldBeBasedOnId() {
        // Arrange
        Employee emp1 = Employee.builder().id(1L).build();
        Employee emp2 = Employee.builder().id(1L).build();
        Employee emp3 = Employee.builder().id(2L).build();

        // Assert
        assertThat(emp1).isEqualTo(emp2);
        assertThat(emp1).isNotEqualTo(emp3);
        assertThat(emp1.hashCode()).isEqualTo(emp2.hashCode());
    }
}
```

### Integration Tests

```java
@SpringBootTest
@Transactional
class EmployeeAuditingTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    @WithMockUser(username = "admin")
    void employee_WhenCreated_ShouldPopulateAuditFields() {
        // Arrange
        Category category = new Category();
        category.setCategoryName("Audit Test Category");
        category = categoryRepository.save(category);

        Employee employee = Employee.builder()
                .firstName("Audit")
                .fatherName("Test")
                .familyName("User")
                .username("audituser")
                .email("audit@test.com")
                .password("password")
                .address("Audit Address")
                .gender("Male")
                .phone("9999999999")
                .joinDate(LocalDateTime.now())
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .category(category)
                .build();

        // Act
        Employee saved = employeeRepository.save(employee);

        // Assert
        assertThat(saved.getCreatedDate()).isNotNull();
        assertThat(saved.getCreatedBy()).isEqualTo("admin");
        assertThat(saved.getLastModifiedDate()).isNotNull();
        assertThat(saved.getLastModifiedBy()).isEqualTo("admin");
    }
}
```

### Test Coverage Target
- 100% coverage for entity class (excluding Lombok-generated code)
- All relationship scenarios tested

## Rollback Plan

1. **Database Rollback Script:**
   ```sql
   -- Revert to original table structure if needed
   -- This should only be used if migration causes critical issues
   ```

2. **Code Rollback:**
   - Keep legacy Employee.java in separate branch
   - Can revert commit if entity causes issues
   - Flyway will handle database schema rollback

3. **Data Migration Rollback:**
   - Backup database before migration
   - Test migration on staging environment first
   - Verify all data integrity after migration

## Definition of Done

- [ ] Employee entity class updated with modern JPA annotations
- [ ] Lombok annotations added (@Getter, @Setter, @Builder, etc.)
- [ ] LocalDate/LocalDateTime used instead of java.util.Date
- [ ] Validation annotations added to all fields
- [ ] Database indexes defined in @Table annotation
- [ ] Auditing fields added (createdDate, createdBy, etc.)
- [ ] Soft delete field added (deleted Boolean)
- [ ] Cascade types changed from ALL to PERSIST/MERGE
- [ ] orphanRemoval = true for child collections
- [ ] Helper methods added for bidirectional relationships
- [ ] equals() and hashCode() based on ID
- [ ] Flyway migration script created and tested
- [ ] JPA auditing configuration created
- [ ] All entity subclasses updated (Doctor, Nurse, etc.)
- [ ] Unit tests written and passing
- [ ] Integration tests written and passing
- [ ] Database migration tested on staging
- [ ] No data loss verified after migration
- [ ] Code reviewed and approved
- [ ] Documentation updated
