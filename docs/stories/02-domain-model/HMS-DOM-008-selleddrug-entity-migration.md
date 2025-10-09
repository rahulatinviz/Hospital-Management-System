# HMS-DOM-008: SelledDrug Entity Migration to Spring Data JPA

## Story Information

- **Story ID:** HMS-DOM-008
- **Title:** Migrate SelledDrug Entity from Hibernate 4 to Spring Data JPA
- **Module:** Pharmacy Sales
- **Phase:** 2 (Domain Model Migration)
- **Priority:** Critical
- **Estimated Effort:** 3 hours
- **Dependencies:** HMS-DOM-004 (Drug), HMS-DOM-002 (Patient), HMS-DOM-001 (Employee)

## Description

Migrate drug sales/dispensing records with proper relationships to Drug, Patient, and Employee (pharmacist), including quantity tracking, pricing, and transaction timestamps.

## Current State (Legacy)

```java
@Entity
@Table(name = "SelledDrugs")
public class SelledDrug implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "selledDrugId")
    private Integer selledDrugId;

    private Date dateOfSell;
    private int quantitySelled;

    @OneToOne(fetch = FetchType.EAGER, targetEntity = Drug.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "drug_id")
    private Drug drug;

    @OneToOne(fetch = FetchType.EAGER, targetEntity = Patient.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "patient_id")
    private Patient patient;

    @OneToOne(fetch = FetchType.EAGER, targetEntity = Employee.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "employee_id")
    private Employee employee;
}
```

**Problems:** EAGER fetch, Cascade.ALL dangerous, typo "Selled", no pricing, int primitive, OneToOne should be ManyToOne.

## Target State

```java
@Entity
@Table(name = "drug_sale", indexes = {
    @Index(name = "idx_sale_drug", columnList = "drug_id"),
    @Index(name = "idx_sale_patient", columnList = "patient_id"),
    @Index(name = "idx_sale_employee", columnList = "pharmacist_id"),
    @Index(name = "idx_sale_date", columnList = "sale_date")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@ToString(exclude = {"drug", "patient", "pharmacist"})
@EqualsAndHashCode(of = "id")
@EntityListeners(AuditingEntityListener.class)
public class DrugSale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "drug_id", nullable = false)
    @NotNull(message = "Drug is required")
    private Drug drug;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", nullable = false)
    @NotNull(message = "Patient is required")
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pharmacist_id", nullable = false)
    @NotNull(message = "Pharmacist is required")
    private Employee pharmacist;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    @Column(name = "quantity_sold", nullable = false)
    private Integer quantitySold;

    @NotNull(message = "Unit price is required")
    @DecimalMin(value = "0.0", inclusive = false)
    @Digits(integer = 8, fraction = 2)
    @Column(name = "unit_price_at_sale", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPriceAtSale;

    @NotNull(message = "Total amount is required")
    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "discount_amount", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "final_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal finalAmount;

    @NotNull(message = "Sale date is required")
    @PastOrPresent(message = "Sale date cannot be in future")
    @Column(name = "sale_date", nullable = false)
    private LocalDateTime saleDate;

    @Size(max = 500)
    @Column(name = "prescription_reference", length = 500)
    private String prescriptionReference;

    @Size(max = 1000)
    @Column(name = "notes", length = 1000)
    private String notes;

    @CreatedDate
    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDateTime createdDate;

    @Column(name = "deleted", nullable = false)
    @Builder.Default
    private Boolean deleted = false;

    @PrePersist
    protected void onCreate() {
        if (saleDate == null) {
            saleDate = LocalDateTime.now();
        }
        calculateAmounts();
    }

    @PreUpdate
    protected void onUpdate() {
        calculateAmounts();
    }

    private void calculateAmounts() {
        this.totalAmount = unitPriceAtSale.multiply(BigDecimal.valueOf(quantitySold));
        this.finalAmount = totalAmount.subtract(discountAmount != null ? discountAmount : BigDecimal.ZERO);
    }

    @Transient
    public BigDecimal getDiscountPercentage() {
        if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return discountAmount.multiply(BigDecimal.valueOf(100))
                .divide(totalAmount, 2, RoundingMode.HALF_UP);
    }
}
```

## Acceptance Criteria

1. All relationships use @ManyToOne with LAZY fetch (no cascade)
2. Quantity validation: minimum 1
3. Pricing: unitPriceAtSale, totalAmount, discountAmount, finalAmount all BigDecimal
4. Auto-calculate totalAmount = unitPrice × quantity
5. Auto-calculate finalAmount = totalAmount - discount
6. Sale date defaults to current timestamp
7. Prescription reference for tracking doctor orders
8. Cannot modify sale after creation (immutable transaction record)

## Business Rules

1. **Transaction Immutability:** Drug sales are financial transactions and should not be editable after creation
2. **Stock Reduction:** Selling drugs must reduce drug inventory (handled in service layer)
3. **Price Snapshot:** Record drug price at time of sale (prices may change later)
4. **Discount Validation:** Discount cannot exceed total amount
5. **Quantity Validation:** Cannot sell negative or zero quantity
6. **Pharmacist Accountability:** Every sale must track which pharmacist dispensed
7. **Patient Association:** Sales linked to patient for billing and history

## Database Migration

```sql
-- V2_8__migrate_selleddrug_table.sql
ALTER TABLE SelledDrugs RENAME TO drug_sale;
ALTER TABLE drug_sale
    CHANGE COLUMN selledDrugId id BIGINT AUTO_INCREMENT,
    CHANGE COLUMN dateOfSell sale_date DATETIME NOT NULL,
    CHANGE COLUMN quantitySelled quantity_sold INT NOT NULL,
    CHANGE COLUMN employee_id pharmacist_id BIGINT NOT NULL,
    ADD COLUMN unit_price_at_sale DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN total_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN discount_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN final_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN prescription_reference VARCHAR(500) DEFAULT NULL,
    ADD COLUMN notes VARCHAR(1000) DEFAULT NULL,
    ADD COLUMN created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX idx_sale_drug ON drug_sale(drug_id);
CREATE INDEX idx_sale_patient ON drug_sale(patient_id);
CREATE INDEX idx_sale_employee ON drug_sale(pharmacist_id);
CREATE INDEX idx_sale_date ON drug_sale(sale_date);

-- Update existing records with calculated amounts
UPDATE drug_sale ds
JOIN drug d ON ds.drug_id = d.id
SET
    ds.unit_price_at_sale = d.unit_cost,
    ds.total_amount = d.unit_cost * ds.quantity_sold,
    ds.final_amount = d.unit_cost * ds.quantity_sold;
```

## Testing

```java
@Test
void drugSale_onCreate_ShouldCalculateAmounts() {
    DrugSale sale = DrugSale.builder()
        .quantitySold(5)
        .unitPriceAtSale(new BigDecimal("10.50"))
        .discountAmount(new BigDecimal("5.00"))
        .build();

    sale.calculateAmounts();

    assertThat(sale.getTotalAmount()).isEqualByComparingTo(new BigDecimal("52.50"));
    assertThat(sale.getFinalAmount()).isEqualByComparingTo(new BigDecimal("47.50"));
}

@Test
void drugSale_getDiscountPercentage_ShouldCalculateCorrectly() {
    DrugSale sale = DrugSale.builder()
        .totalAmount(new BigDecimal("100.00"))
        .discountAmount(new BigDecimal("15.00"))
        .build();

    BigDecimal percentage = sale.getDiscountPercentage();

    assertThat(percentage).isEqualByComparingTo(new BigDecimal("15.00"));
}

@Test
void drugSale_WithZeroQuantity_ShouldFailValidation() {
    DrugSale sale = DrugSale.builder()
        .quantitySold(0)
        .build();

    Set<ConstraintViolation<DrugSale>> violations = validator.validate(sale);

    assertThat(violations).isNotEmpty();
    assertThat(violations).anyMatch(v -> v.getMessage().contains("Quantity must be at least 1"));
}
```

## Definition of Done

- [ ] DrugSale entity created with all fields
- [ ] All relationships are @ManyToOne with LAZY fetch
- [ ] BigDecimal for all currency fields
- [ ] Amount calculation logic in @PrePersist/@PreUpdate
- [ ] Database migration with data preservation
- [ ] DrugSaleDTO and CreateDrugSaleRequest created
- [ ] Unit tests passing (5+ tests)
- [ ] Validation tests passing
- [ ] Code review completed
