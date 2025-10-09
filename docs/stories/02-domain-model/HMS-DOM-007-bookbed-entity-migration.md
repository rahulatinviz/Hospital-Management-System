# HMS-DOM-007: BookBed Entity Migration to Spring Data JPA

## Story Information

- **Story ID:** HMS-DOM-007
- **Title:** Migrate BookBed Entity from Hibernate 4 to Spring Data JPA
- **Module:** Bed Management
- **Phase:** 2 (Domain Model Migration)
- **Priority:** Critical
- **Estimated Effort:** 3 hours
- **Dependencies:** HMS-DOM-002 (Patient), HMS-DOM-005 (Room)

## Description

Migrate bed booking entity with proper relationships to Patient and Room, including check-in/check-out tracking, billing integration, and status management.

## Current State

```java
@Entity
@Table(name = "BookBeds")
public class BookBed implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "bedId")
    private Integer bedId;

    private Date datePlaced;
    private String departement;
    private boolean status;

    @OneToOne(fetch = FetchType.EAGER, targetEntity = Patient.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "patient_id")
    private Patient patient;

    @OneToOne(fetch = FetchType.EAGER, targetEntity = Room.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "room_id")
    private Room room;
}
```

**Problems:** EAGER fetch, CascadeType.ALL dangerous, typo "departement", boolean status unclear, no check-out date, no billing.

## Target State

```java
@Entity
@Table(name = "bed_booking", indexes = {
    @Index(name = "idx_booking_patient", columnList = "patient_id"),
    @Index(name = "idx_booking_room", columnList = "room_id"),
    @Index(name = "idx_booking_status", columnList = "booking_status"),
    @Index(name = "idx_booking_checkin", columnList = "check_in_date")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@ToString(exclude = {"patient", "room"})
@EqualsAndHashCode(of = "id")
@EntityListeners(AuditingEntityListener.class)
public class BedBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", nullable = false)
    @NotNull(message = "Patient is required")
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    @NotNull(message = "Room is required")
    private Room room;

    @NotNull(message = "Check-in date is required")
    @PastOrPresent(message = "Check-in date cannot be in future")
    @Column(name = "check_in_date", nullable = false)
    private LocalDateTime checkInDate;

    @Column(name = "check_out_date")
    private LocalDateTime checkOutDate;

    @NotBlank(message = "Department is required")
    @Size(max = 100)
    @Column(name = "department", nullable = false, length = 100)
    private String department;

    @NotNull(message = "Booking status is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "booking_status", nullable = false, length = 20)
    private BookingStatus bookingStatus;

    @Size(max = 1000)
    @Column(name = "notes", length = 1000)
    private String notes;

    @Column(name = "total_amount", precision = 10, scale = 2)
    private BigDecimal totalAmount;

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
    public Long getDaysStayed() {
        LocalDateTime endDate = checkOutDate != null ? checkOutDate : LocalDateTime.now();
        return java.time.temporal.ChronoUnit.DAYS.between(checkInDate, endDate);
    }

    @Transient
    public BigDecimal calculateCharges() {
        if (room == null || room.getRoomType() == null) {
            return BigDecimal.ZERO;
        }
        long days = getDaysStayed();
        if (days < 1) days = 1; // Minimum 1 day charge
        return room.getRoomType().getDailyRate().multiply(BigDecimal.valueOf(days));
    }

    public void checkOut() {
        if (bookingStatus == BookingStatus.CHECKED_OUT) {
            throw new IllegalStateException("Booking already checked out");
        }
        this.checkOutDate = LocalDateTime.now();
        this.bookingStatus = BookingStatus.CHECKED_OUT;
        this.totalAmount = calculateCharges();
        this.room.releaseBed();
    }

    @PrePersist
    protected void onCreate() {
        if (bookingStatus == null) {
            bookingStatus = BookingStatus.ACTIVE;
        }
        if (checkInDate == null) {
            checkInDate = LocalDateTime.now();
        }
    }
}

public enum BookingStatus {
    RESERVED,    // Booking made but not checked in
    ACTIVE,      // Currently occupying bed
    CHECKED_OUT, // Completed stay
    CANCELLED    // Booking cancelled before check-in
}
```

## Acceptance Criteria

1. Patient and Room use @ManyToOne (one patient can have multiple bookings over time)
2. Booking status tracked: RESERVED, ACTIVE, CHECKED_OUT, CANCELLED
3. Check-in and check-out dates tracked
4. Total charges calculated based on room type daily rate × days stayed
5. checkOut() method releases bed in room and calculates final charges
6. getDaysStayed() calculates duration
7. Cannot check out already checked-out booking

## Business Rules

1. **One Active Booking Per Patient:** Patient can only have one ACTIVE booking at a time
2. **Room Capacity:** Room must have available bed when booking
3. **Minimum Charge:** Always charge at least 1 day even for same-day check-out
4. **Auto Check-in:** If check-in date not specified, use current timestamp
5. **Billing Integration:** totalAmount calculated on check-out
6. **Bed Release:** Check-out must release bed back to room

## Database Migration

```sql
-- V2_7__migrate_bookbed_table.sql
ALTER TABLE BookBeds RENAME TO bed_booking;
ALTER TABLE bed_booking
    CHANGE COLUMN bedId id BIGINT AUTO_INCREMENT,
    CHANGE COLUMN datePlaced check_in_date DATETIME NOT NULL,
    CHANGE COLUMN departement department VARCHAR(100) NOT NULL,
    DROP COLUMN status,
    ADD COLUMN check_out_date DATETIME DEFAULT NULL,
    ADD COLUMN booking_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN notes VARCHAR(1000) DEFAULT NULL,
    ADD COLUMN total_amount DECIMAL(10,2) DEFAULT NULL,
    ADD COLUMN created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN last_modified_date DATETIME DEFAULT NULL,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX idx_booking_patient ON bed_booking(patient_id);
CREATE INDEX idx_booking_room ON bed_booking(room_id);
CREATE INDEX idx_booking_status ON bed_booking(booking_status);
CREATE INDEX idx_booking_checkin ON bed_booking(check_in_date);
```

## Testing

```java
@Test
void bedBooking_checkOut_ShouldSetCheckOutDateAndCalculateCharges() {
    RoomType roomType = RoomType.builder().dailyRate(new BigDecimal("100.00")).build();
    Room room = Room.builder().roomType(roomType).currentOccupancy(1).capacity(2).build();

    BedBooking booking = BedBooking.builder()
        .checkInDate(LocalDateTime.now().minusDays(3))
        .room(room)
        .bookingStatus(BookingStatus.ACTIVE)
        .build();

    booking.checkOut();

    assertThat(booking.getCheckOutDate()).isNotNull();
    assertThat(booking.getBookingStatus()).isEqualTo(BookingStatus.CHECKED_OUT);
    assertThat(booking.getTotalAmount()).isEqualByComparingTo(new BigDecimal("300.00"));
}

@Test
void bedBooking_getDaysStayed_ShouldCalculateCorrectly() {
    BedBooking booking = BedBooking.builder()
        .checkInDate(LocalDateTime.now().minusDays(5))
        .checkOutDate(LocalDateTime.now())
        .build();

    assertThat(booking.getDaysStayed()).isEqualTo(5);
}

@Test
void bedBooking_checkOut_WhenAlreadyCheckedOut_ShouldThrowException() {
    BedBooking booking = BedBooking.builder()
        .bookingStatus(BookingStatus.CHECKED_OUT)
        .build();

    assertThatThrownBy(() -> booking.checkOut())
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("already checked out");
}
```

## Definition of Done

- [ ] BedBooking entity created with all fields
- [ ] BookingStatus enum created
- [ ] Relationships changed to @ManyToOne
- [ ] Business logic methods implemented
- [ ] Database migration tested
- [ ] DTOs created
- [ ] Unit tests passing (5+ tests)
- [ ] Code review completed
