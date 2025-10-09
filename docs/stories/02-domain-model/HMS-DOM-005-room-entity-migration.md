# HMS-DOM-005: Room Entity Migration to Spring Data JPA

## Story Information

- **Story ID:** HMS-DOM-005
- **Title:** Migrate Room Entity from Hibernate 4 to Spring Data JPA
- **Module:** Facility Management
- **Phase:** 2 (Domain Model Migration)
- **Priority:** High
- **Estimated Effort:** 2 hours
- **Dependencies:** HMS-INF-002 (Database Configuration), HMS-DOM-006 (RoomType Entity)

## Description

Migrate Room entity to modern JPA with room type relationship, capacity tracking, and availability management for bed booking system.

## Current State (Legacy)

```java
@Entity
@Table(name = "Rooms")
public class Room implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "roomId")
    private Integer roomId;

    private int capacity;
    private String roomNumber;

    @OneToOne(fetch = FetchType.EAGER, targetEntity = RoomType.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "roomType_id")
    private RoomType roomType;
}
```

**Problems:** Integer ID, int capacity, EAGER fetch, CascadeType.ALL, no availability tracking, no validation.

## Target State

```java
@Entity
@Table(name = "room", indexes = {
    @Index(name = "idx_room_number", columnList = "room_number", unique = true),
    @Index(name = "idx_room_type", columnList = "room_type_id"),
    @Index(name = "idx_room_availability", columnList = "is_available")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@ToString(exclude = {"roomType"})
@EqualsAndHashCode(of = "id")
@EntityListeners(AuditingEntityListener.class)
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Room number is required")
    @Size(max = 20, message = "Room number must not exceed 20 characters")
    @Column(name = "room_number", nullable = false, unique = true, length = 20)
    private String roomNumber;

    @NotNull(message = "Capacity is required")
    @Min(value = 1, message = "Capacity must be at least 1")
    @Max(value = 10, message = "Capacity must not exceed 10")
    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    @NotNull(message = "Current occupancy is required")
    @Min(value = 0, message = "Occupancy cannot be negative")
    @Column(name = "current_occupancy", nullable = false)
    @Builder.Default
    private Integer currentOccupancy = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_type_id", nullable = false)
    @NotNull(message = "Room type is required")
    private RoomType roomType;

    @Column(name = "floor_number")
    private Integer floorNumber;

    @Size(max = 500)
    @Column(name = "amenities", length = 500)
    private String amenities;

    @Column(name = "is_available", nullable = false)
    @Builder.Default
    private Boolean isAvailable = true;

    @CreatedDate
    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDateTime createdDate;

    @LastModifiedDate
    @Column(name = "last_modified_date")
    private LocalDateTime lastModifiedDate;

    @Column(name = "deleted", nullable = false)
    @Builder.Default
    private Boolean deleted = false;

    @Transient
    public boolean isFull() {
        return currentOccupancy >= capacity;
    }

    @Transient
    public Integer getAvailableBeds() {
        return capacity - currentOccupancy;
    }

    public void occupyBed() {
        if (isFull()) {
            throw new IllegalStateException("Room is full");
        }
        this.currentOccupancy++;
        if (isFull()) {
            this.isAvailable = false;
        }
    }

    public void releaseBed() {
        if (currentOccupancy == 0) {
            throw new IllegalStateException("Room is empty");
        }
        this.currentOccupancy--;
        if (currentOccupancy < capacity) {
            this.isAvailable = true;
        }
    }
}
```

## Acceptance Criteria

1. Room number must be unique across hospital
2. Capacity validation: 1-10 beds
3. Current occupancy cannot exceed capacity
4. isAvailable auto-updates when room becomes full/empty
5. Room type relationship is LAZY loaded, no cascade
6. Business logic methods: isFull(), getAvailableBeds(), occupyBed(), releaseBed()

## Business Rules to Preserve

1. **Room Number Uniqueness:** No duplicate room numbers
2. **Capacity Limits:** Rooms have 1-10 bed capacity
3. **Occupancy Tracking:** System tracks how many beds are occupied
4. **Auto-Availability:** Room marked unavailable when full
5. **Room Type Required:** Every room must have a type (ICU, General, Private, etc.)
6. **Floor Organization:** Rooms organized by floor number for navigation

## Database Migration

```sql
-- V2_5__migrate_room_table.sql
ALTER TABLE Rooms RENAME TO room;
ALTER TABLE room
    CHANGE COLUMN roomId id BIGINT AUTO_INCREMENT,
    CHANGE COLUMN roomNumber room_number VARCHAR(20) NOT NULL,
    CHANGE COLUMN roomType_id room_type_id BIGINT NOT NULL,
    ADD COLUMN current_occupancy INT NOT NULL DEFAULT 0,
    ADD COLUMN floor_number INT DEFAULT NULL,
    ADD COLUMN amenities VARCHAR(500) DEFAULT NULL,
    ADD COLUMN is_available BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN last_modified_date DATETIME DEFAULT NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX idx_room_number ON room(room_number);
CREATE INDEX idx_room_type ON room(room_type_id);
CREATE INDEX idx_room_availability ON room(is_available);
```

## Testing Requirements

```java
@Test
void room_occupyBed_ShouldIncreaseOccupancy() {
    Room room = Room.builder().capacity(3).currentOccupancy(1).build();
    room.occupyBed();
    assertThat(room.getCurrentOccupancy()).isEqualTo(2);
}

@Test
void room_occupyBed_WhenFull_ShouldThrowException() {
    Room room = Room.builder().capacity(2).currentOccupancy(2).build();
    assertThatThrownBy(() -> room.occupyBed())
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("Room is full");
}

@Test
void room_releaseBed_ShouldDecreaseOccupancy() {
    Room room = Room.builder().capacity(3).currentOccupancy(2).build();
    room.releaseBed();
    assertThat(room.getCurrentOccupancy()).isEqualTo(1);
}

@Test
void room_isFull_WhenAtCapacity_ShouldReturnTrue() {
    Room room = Room.builder().capacity(2).currentOccupancy(2).build();
    assertThat(room.isFull()).isTrue();
}

@Test
void room_getAvailableBeds_ShouldCalculateCorrectly() {
    Room room = Room.builder().capacity(5).currentOccupancy(3).build();
    assertThat(room.getAvailableBeds()).isEqualTo(2);
}
```

## Definition of Done

- [ ] Room entity migrated with all fields
- [ ] Unique constraint on room_number
- [ ] Occupancy tracking logic implemented
- [ ] Business logic methods tested
- [ ] Database migration script tested
- [ ] RoomDTO created
- [ ] Unit tests passing (5+ tests)
- [ ] Code review completed
