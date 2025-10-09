# HMS-DOM-006: RoomType Entity Migration to Spring Data JPA

## Story Information

- **Story ID:** HMS-DOM-006
- **Title:** Migrate RoomType Entity from Hibernate 4 to Spring Data JPA
- **Module:** Facility Management
- **Phase:** 2 (Domain Model Migration)
- **Priority:** High
- **Estimated Effort:** 1.5 hours
- **Dependencies:** HMS-INF-002 (Database Configuration)

## Description

Migrate RoomType reference entity to modern JPA for categorizing hospital rooms (ICU, General Ward, Private Room, etc.) with pricing information.

## Current State (Legacy)

```java
@Entity
@Table(name = "RoomTypes")
public class RoomType implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "roomTypeId")
    private Integer roomTypeId;

    private String description;
    private String roomType;
}
```

**Problems:** No pricing, no validation, missing useful fields.

## Target State

```java
@Entity
@Table(name = "room_type", indexes = {
    @Index(name = "idx_room_type_name", columnList = "type_name", unique = true)
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@ToString @EqualsAndHashCode(of = "id")
public class RoomType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Room type name is required")
    @Size(max = 50)
    @Column(name = "type_name", nullable = false, unique = true, length = 50)
    private String typeName;

    @Size(max = 500)
    @Column(name = "description", length = 500)
    private String description;

    @NotNull(message = "Daily rate is required")
    @DecimalMin(value = "0.0", inclusive = false)
    @Digits(integer = 8, fraction = 2)
    @Column(name = "daily_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal dailyRate;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}
```

## Acceptance Criteria

1. Type name must be unique (ICU, General, Private, etc.)
2. Daily rate stored as BigDecimal for exact pricing
3. Description explains room type features
4. isActive flag for discontinued room types

## Business Rules

1. **Unique Room Types:** Cannot have duplicate type names
2. **Pricing Required:** Every room type has daily rate
3. **Active Types:** Only active types available for new bookings
4. **Standard Types:** ICU, General Ward, Private Room, Semi-Private, VIP Suite

## Database Migration

```sql
-- V2_6__migrate_room_type_table.sql
ALTER TABLE RoomTypes RENAME TO room_type;
ALTER TABLE room_type
    CHANGE COLUMN roomTypeId id BIGINT AUTO_INCREMENT,
    CHANGE COLUMN roomType type_name VARCHAR(50) NOT NULL,
    ADD COLUMN daily_rate DECIMAL(10,2) NOT NULL DEFAULT 100.00,
    ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE;

CREATE UNIQUE INDEX idx_room_type_name ON room_type(type_name);

-- Insert standard room types if not exist
INSERT IGNORE INTO room_type (type_name, description, daily_rate, is_active) VALUES
('ICU', 'Intensive Care Unit', 500.00, TRUE),
('General Ward', 'General patient ward', 100.00, TRUE),
('Private Room', 'Single occupancy private room', 250.00, TRUE),
('Semi-Private', 'Two-bed semi-private room', 150.00, TRUE),
('VIP Suite', 'Luxury suite with amenities', 800.00, TRUE);
```

## Definition of Done

- [ ] RoomType entity migrated
- [ ] Unique constraint on type_name
- [ ] Daily rate with BigDecimal
- [ ] Database migration with seed data
- [ ] RoomTypeDTO created
- [ ] Unit tests passing
