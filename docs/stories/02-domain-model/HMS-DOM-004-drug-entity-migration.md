# HMS-DOM-004: Drug Entity Migration to Spring Data JPA

## Story Information

- **Story ID:** HMS-DOM-004
- **Title:** Migrate Drug Entity from Hibernate 4 to Spring Data JPA
- **Module:** Pharmacy Management
- **Phase:** 2 (Domain Model Migration)
- **Priority:** Critical
- **Estimated Effort:** 3 hours
- **Dependencies:** HMS-INF-002 (Database Configuration), HMS-DOM-001 (Employee Entity)

## Description

As a developer, I want to migrate the Drug entity from Hibernate 4.3.1 to modern Spring Data JPA with proper inventory tracking, expiration management, and validation, so that pharmacy operations can be managed safely with stock alerts and audit trails.

## Current State (Legacy Entity)

```java
// Drug.java - Hibernate 4.3.1
@Entity
@Table(name = "Drugs")
public class Drug implements java.io.Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "drugId")
    private Integer drugId;

    private double cost;
    private String name;
    private int quantity;
    private Date drug_expired;
    private Date startDate;

    @OneToOne(fetch = FetchType.EAGER, targetEntity = Employee.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    // Getters and setters...
}
```

**Problems with Current Implementation:**
- Uses Integer for ID and int for quantity (can't be null)
- Uses double for cost (precision issues with currency)
- EAGER fetching for employee relationship
- CascadeType.ALL will delete employee if drug deleted (wrong!)
- No validation on quantity (can be negative)
- No stock alert threshold
- No batch/lot number tracking
- Uses java.util.Date instead of LocalDate
- Table name "Drugs" inconsistent
- Column name "drug_expired" inconsistent

## Target State (Modern JPA Entity)

```java
// Drug.java - Modern Spring Data JPA
package com.hospital.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "drug",
    indexes = {
        @Index(name = "idx_drug_name", columnList = "drug_name"),
        @Index(name = "idx_drug_expiry", columnList = "expiry_date"),
        @Index(name = "idx_drug_quantity", columnList = "quantity_in_stock"),
        @Index(name = "idx_drug_employee", columnList = "added_by_employee_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"addedByEmployee"})
@EqualsAndHashCode(of = "id")
@EntityListeners(AuditingEntityListener.class)
public class Drug {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Drug name is required")
    @Size(max = 200, message = "Drug name must not exceed 200 characters")
    @Column(name = "drug_name", nullable = false, length = 200)
    private String drugName;

    @Size(max = 100, message = "Generic name must not exceed 100 characters")
    @Column(name = "generic_name", length = 100)
    private String genericName;

    @NotNull(message = "Unit cost is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Unit cost must be greater than 0")
    @Digits(integer = 8, fraction = 2, message = "Invalid cost format")
    @Column(name = "unit_cost", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitCost;

    @NotNull(message = "Quantity is required")
    @Min(value = 0, message = "Quantity cannot be negative")
    @Column(name = "quantity_in_stock", nullable = false)
    private Integer quantityInStock;

    @NotNull(message = "Reorder level is required")
    @Min(value = 0, message = "Reorder level cannot be negative")
    @Column(name = "reorder_level", nullable = false)
    @Builder.Default
    private Integer reorderLevel = 10;

    @Size(max = 100, message = "Batch number must not exceed 100 characters")
    @Column(name = "batch_number", length = 100)
    private String batchNumber;

    @NotNull(message = "Manufacture date is required")
    @PastOrPresent(message = "Manufacture date cannot be in the future")
    @Column(name = "manufacture_date", nullable = false)
    private LocalDate manufactureDate;

    @NotNull(message = "Expiry date is required")
    @Future(message = "Expiry date must be in the future")
    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Column(name = "description", length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "added_by_employee_id", nullable = false)
    @NotNull(message = "Employee who added drug is required")
    private Employee addedByEmployee;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @CreatedDate
    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDateTime createdDate;

    @LastModifiedDate
    @Column(name = "last_modified_date")
    private LocalDateTime lastModifiedDate;

    @Column(name = "deleted", nullable = false)
    @Builder.Default
    private Boolean deleted = false;

    // Business logic methods
    @Transient
    public boolean isExpired() {
        return LocalDate.now().isAfter(expiryDate);
    }

    @Transient
    public boolean isLowStock() {
        return quantityInStock <= reorderLevel;
    }

    @Transient
    public boolean isOutOfStock() {
        return quantityInStock == 0;
    }

    @Transient
    public long getDaysUntilExpiry() {
        return java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
    }

    public void reduceStock(Integer quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity to reduce cannot be negative");
        }
        if (quantityInStock < quantity) {
            throw new IllegalStateException("Insufficient stock. Available: " + quantityInStock + ", Requested: " + quantity);
        }
        this.quantityInStock -= quantity;
    }

    public void increaseStock(Integer quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity to add cannot be negative");
        }
        this.quantityInStock += quantity;
    }
}
```

## Acceptance Criteria

### 1. Currency Precision

**GIVEN** a drug with unit cost
**WHEN** I store and retrieve the cost
**THEN** it should:
- Use BigDecimal (not double)
- Store with precision 10, scale 2
- Never lose precision in calculations

### 2. Stock Management

**GIVEN** a drug with quantityInStock = 50
**WHEN** I call reduceStock(30)
**THEN** quantityInStock should become 20

**GIVEN** a drug with quantityInStock = 5
**WHEN** I call reduceStock(10)
**THEN** it should throw IllegalStateException

### 3. Stock Alert Logic

**GIVEN** a drug with quantityInStock = 8 and reorderLevel = 10
**WHEN** I call isLowStock()
**THEN** it should return true

**GIVEN** a drug with quantityInStock = 0
**WHEN** I call isOutOfStock()
**THEN** it should return true

### 4. Expiry Date Validation

**GIVEN** a new drug with expiryDate in the past
**WHEN** validation is triggered
**THEN** it should fail with "@Future" violation

**GIVEN** a drug with expiryDate = 2025-12-31
**WHEN** I call isExpired() on 2026-01-01
**THEN** it should return true

### 5. Employee Relationship

**GIVEN** a drug added by an employee
**WHEN** I delete the drug
**THEN** employee should NOT be deleted (no cascade)

**WHEN** I load the drug
**THEN** employee should be LAZY loaded

### 6. Batch Number Tracking

**GIVEN** drugs with different batch numbers
**WHEN** I query by batch number
**THEN** I should find all drugs from that batch

### 7. Active Drug Management

**GIVEN** a discontinued drug
**WHEN** I set isActive = false
**THEN** it should be excluded from active inventory searches

## Technical Implementation

### Database Migration Script

```sql
-- V2_4__migrate_drug_table.sql

-- Rename table
ALTER TABLE Drugs RENAME TO drug;

-- Modify ID column
ALTER TABLE drug
    CHANGE COLUMN drugId id BIGINT AUTO_INCREMENT;

-- Rename and modify columns
ALTER TABLE drug
    ADD COLUMN drug_name VARCHAR(200) NOT NULL,
    ADD COLUMN generic_name VARCHAR(100) DEFAULT NULL,
    CHANGE COLUMN cost unit_cost DECIMAL(10,2) NOT NULL,
    CHANGE COLUMN quantity quantity_in_stock INT NOT NULL DEFAULT 0,
    ADD COLUMN reorder_level INT NOT NULL DEFAULT 10,
    ADD COLUMN batch_number VARCHAR(100) DEFAULT NULL,
    CHANGE COLUMN startDate manufacture_date DATE NOT NULL,
    CHANGE COLUMN drug_expired expiry_date DATE NOT NULL,
    ADD COLUMN description VARCHAR(500) DEFAULT NULL,
    CHANGE COLUMN employee_id added_by_employee_id BIGINT NOT NULL,
    ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE;

-- Migrate existing name data
UPDATE drug SET drug_name = name WHERE name IS NOT NULL;
ALTER TABLE drug DROP COLUMN name;

-- Add audit columns
ALTER TABLE drug
    ADD COLUMN created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN last_modified_date DATETIME DEFAULT NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

-- Create indexes
CREATE INDEX idx_drug_name ON drug(drug_name);
CREATE INDEX idx_drug_expiry ON drug(expiry_date);
CREATE INDEX idx_drug_quantity ON drug(quantity_in_stock);
CREATE INDEX idx_drug_employee ON drug(added_by_employee_id);
CREATE INDEX idx_drug_active ON drug(is_active);
CREATE INDEX idx_drug_batch ON drug(batch_number);

-- Set initial reorder levels based on current stock
UPDATE drug SET reorder_level = GREATEST(5, FLOOR(quantity_in_stock * 0.2));
```

### Drug DTOs

```java
// DrugDTO.java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugDTO {
    private Long id;
    private String drugName;
    private String genericName;
    private BigDecimal unitCost;
    private Integer quantityInStock;
    private Integer reorderLevel;
    private String batchNumber;
    private LocalDate manufactureDate;
    private LocalDate expiryDate;
    private String description;
    private EmployeeDTO addedByEmployee;
    private Boolean isActive;

    // Computed fields
    private Boolean isExpired;
    private Boolean isLowStock;
    private Boolean isOutOfStock;
    private Long daysUntilExpiry;
}

// CreateDrugRequest.java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateDrugRequest {

    @NotBlank(message = "Drug name is required")
    @Size(max = 200)
    private String drugName;

    @Size(max = 100)
    private String genericName;

    @NotNull(message = "Unit cost is required")
    @DecimalMin(value = "0.01", message = "Unit cost must be at least 0.01")
    private BigDecimal unitCost;

    @NotNull(message = "Initial quantity is required")
    @Min(value = 0, message = "Quantity cannot be negative")
    private Integer quantityInStock;

    @NotNull(message = "Reorder level is required")
    @Min(value = 0)
    private Integer reorderLevel;

    private String batchNumber;

    @NotNull(message = "Manufacture date is required")
    @PastOrPresent
    private LocalDate manufactureDate;

    @NotNull(message = "Expiry date is required")
    @Future(message = "Expiry date must be in the future")
    private LocalDate expiryDate;

    private String description;
}

// UpdateStockRequest.java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateStockRequest {

    @NotNull(message = "Drug ID is required")
    private Long drugId;

    @NotNull(message = "Quantity is required")
    private Integer quantity;

    @NotBlank(message = "Operation type is required")
    @Pattern(regexp = "^(ADD|REDUCE)$", message = "Operation must be ADD or REDUCE")
    private String operation;

    private String reason;
}
```

## Business Rules to Preserve

From `PharmatiestListener.java` and `Drug.java`:

1. **Stock Cannot Be Negative:** Quantity in stock must always be >= 0
2. **Cost Precision:** Drug costs must be stored with exact decimal precision
3. **Expiry Date Future:** Expiry date must be in the future when drug is added
4. **Reorder Alert:** System alerts when stock falls to or below reorder level
5. **Batch Tracking:** Drugs must have batch numbers for recall purposes
6. **Employee Accountability:** Every drug entry must track who added it
7. **Stock Reduction Validation:** Cannot reduce stock below zero
8. **Active Drug Filter:** Inactive drugs should not appear in sales/prescription lists
9. **Manufacture Before Expiry:** Manufacture date must be before expiry date
10. **Low Stock Warning:** System warns when stock <= reorder level

## Testing Requirements

```java
@DataJpaTest
class DrugEntityTest {

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void drug_reduceStock_ShouldDecreaseQuantity() {
        // Arrange
        Drug drug = createDrug(50);

        // Act
        drug.reduceStock(30);

        // Assert
        assertThat(drug.getQuantityInStock()).isEqualTo(20);
    }

    @Test
    void drug_reduceStock_WithInsufficientStock_ShouldThrowException() {
        // Arrange
        Drug drug = createDrug(5);

        // Act & Assert
        assertThatThrownBy(() -> drug.reduceStock(10))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    void drug_isLowStock_WhenBelowReorderLevel_ShouldReturnTrue() {
        // Arrange
        Drug drug = Drug.builder()
                .quantityInStock(8)
                .reorderLevel(10)
                .build();

        // Act
        boolean lowStock = drug.isLowStock();

        // Assert
        assertThat(lowStock).isTrue();
    }

    @Test
    void drug_isExpired_WhenPastExpiryDate_ShouldReturnTrue() {
        // Arrange
        Drug drug = Drug.builder()
                .expiryDate(LocalDate.now().minusDays(1))
                .build();

        // Act
        boolean expired = drug.isExpired();

        // Assert
        assertThat(expired).isTrue();
    }

    @Test
    void drug_increaseStock_ShouldAddQuantity() {
        // Arrange
        Drug drug = createDrug(10);

        // Act
        drug.increaseStock(20);

        // Assert
        assertThat(drug.getQuantityInStock()).isEqualTo(30);
    }

    @Test
    void drug_WithValidData_ShouldPassValidation() {
        // Arrange
        Employee employee = createAndSaveEmployee();

        Drug drug = Drug.builder()
                .drugName("Paracetamol")
                .genericName("Acetaminophen")
                .unitCost(new BigDecimal("2.50"))
                .quantityInStock(100)
                .reorderLevel(20)
                .batchNumber("BATCH2025001")
                .manufactureDate(LocalDate.now().minusMonths(6))
                .expiryDate(LocalDate.now().plusYears(2))
                .addedByEmployee(employee)
                .build();

        // Act
        Drug saved = entityManager.persistAndFlush(drug);

        // Assert
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getUnitCost()).isEqualByComparingTo(new BigDecimal("2.50"));
    }

    @Test
    void drug_getDaysUntilExpiry_ShouldCalculateCorrectly() {
        // Arrange
        LocalDate futureDate = LocalDate.now().plusDays(30);
        Drug drug = Drug.builder()
                .expiryDate(futureDate)
                .build();

        // Act
        long days = drug.getDaysUntilExpiry();

        // Assert
        assertThat(days).isEqualTo(30);
    }

    private Drug createDrug(int quantity) {
        return Drug.builder()
                .drugName("Test Drug")
                .unitCost(new BigDecimal("10.00"))
                .quantityInStock(quantity)
                .reorderLevel(10)
                .manufactureDate(LocalDate.now().minusMonths(1))
                .expiryDate(LocalDate.now().plusYears(1))
                .build();
    }

    private Employee createAndSaveEmployee() {
        Category category = new Category();
        category.setCategoryName("Pharmacy");
        entityManager.persistAndFlush(category);

        Employee employee = new Employee();
        employee.setFirstName("Test");
        employee.setFatherName("Test");
        employee.setFamilyName("Pharmacist");
        employee.setUsername("testpharm");
        employee.setEmail("pharm@test.com");
        employee.setPassword("password");
        employee.setAddress("123 St");
        employee.setGender("Male");
        employee.setPhone("1234567890");
        employee.setJoinDate(LocalDateTime.now());
        employee.setDateOfBirth(LocalDate.of(1985, 1, 1));
        employee.setCategory(category);
        return entityManager.persistAndFlush(employee);
    }
}

@SpringBootTest
@Transactional
class DrugValidationTest {

    @Autowired
    private Validator validator;

    @Test
    void drug_WithFutureManufactureDate_ShouldFailValidation() {
        // Arrange
        Drug drug = Drug.builder()
                .drugName("Test Drug")
                .unitCost(new BigDecimal("10.00"))
                .quantityInStock(50)
                .reorderLevel(10)
                .manufactureDate(LocalDate.now().plusDays(1))
                .expiryDate(LocalDate.now().plusYears(1))
                .build();

        // Act
        Set<ConstraintViolation<Drug>> violations = validator.validate(drug);

        // Assert
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
            v.getMessage().contains("Manufacture date cannot be in the future"));
    }

    @Test
    void drug_WithPastExpiryDate_ShouldFailValidation() {
        // Arrange
        Drug drug = Drug.builder()
                .drugName("Test Drug")
                .unitCost(new BigDecimal("10.00"))
                .quantityInStock(50)
                .reorderLevel(10)
                .manufactureDate(LocalDate.now().minusYears(2))
                .expiryDate(LocalDate.now().minusDays(1))
                .build();

        // Act
        Set<ConstraintViolation<Drug>> violations = validator.validate(drug);

        // Assert
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
            v.getMessage().contains("Expiry date must be in the future"));
    }

    @Test
    void drug_WithNegativeCost_ShouldFailValidation() {
        // Arrange
        Drug drug = Drug.builder()
                .drugName("Test Drug")
                .unitCost(new BigDecimal("-5.00"))
                .quantityInStock(50)
                .reorderLevel(10)
                .manufactureDate(LocalDate.now().minusMonths(6))
                .expiryDate(LocalDate.now().plusYears(1))
                .build();

        // Act
        Set<ConstraintViolation<Drug>> violations = validator.validate(drug);

        // Assert
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v ->
            v.getMessage().contains("Unit cost must be greater than 0"));
    }
}
```

## Definition of Done

- [ ] Drug entity class created with all fields
- [ ] BigDecimal used for currency (not double)
- [ ] Integer used for quantities with validation (not int)
- [ ] LocalDate used for dates (not java.util.Date)
- [ ] Employee relationship uses @ManyToOne with LAZY fetch
- [ ] No cascade to Employee (independent lifecycle)
- [ ] Validation annotations on all fields
- [ ] Business logic methods: isExpired(), isLowStock(), reduceStock(), increaseStock()
- [ ] Database indexes on name, expiry, quantity, employee
- [ ] Flyway migration script tested
- [ ] DrugDTO, CreateDrugRequest, UpdateStockRequest created
- [ ] Unit tests for all business logic methods (7+ tests)
- [ ] Validation tests for constraints (3+ tests)
- [ ] Integration test for persistence
- [ ] Code review completed
- [ ] Documentation updated
