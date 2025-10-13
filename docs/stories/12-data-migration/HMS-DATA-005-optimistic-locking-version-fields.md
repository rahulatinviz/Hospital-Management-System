# HMS-DATA-005: Add @Version Fields for Optimistic Locking

## Story Information

- **Story ID:** HMS-DATA-005
- **Title:** Implement Optimistic Locking with @Version Annotation for Concurrent Update Protection
- **Module:** Data Layer - Concurrency Control
- **Phase:** 12 (Data Migration)
- **Priority:** CRITICAL
- **Estimated Effort:** 3 hours
- **Dependencies:** HMS-DOM-017 (Room Entity), HMS-DOM-019 (Drug Entity), HMS-DATA-004 (Pharmacy Migration)
- **Risk Level:** HIGH - Race Conditions Identified

## Description

As a backend developer, I want to add `@Version` annotations to entities with high concurrency risk (Room and Drug), so that race conditions in bed booking and drug sales are prevented through optimistic locking, ensuring data integrity in multi-user scenarios.

## Problem Statement

Two critical race conditions have been identified in the legacy system:

### Race Condition 1: Concurrent Bed Booking

**Scenario:** Two receptionists simultaneously book the last available bed in a room.

```java
// ReceptioniestListener.java (lines 148-153)
// RACE CONDITION: Read-modify-write without synchronization

Room room = (Room) receptioniestDAO.getObject(roomID, Room.class);
room.setNumberOfAvailableBeds(room.getNumberOfAvailableBeds() - 1); // Thread 1 reads: 1, writes: 0
bookBed.setRoom(room);                                                // Thread 2 reads: 1, writes: 0

receptioniestDAO.saveObject(bookBed); // Both threads think they booked the last bed!
```

**Impact:** Both bookings succeed, resulting in `-1` available beds (overbooking).

### Race Condition 2: Concurrent Drug Sales

**Scenario:** Two pharmacists simultaneously sell the last unit of a drug.

```java
// PharmatiestListener.java (lines 176-181)
// RACE CONDITION: Read-modify-write without synchronization

if (quantity < drug.getQuantity()) { // Thread 1 reads: 1, Thread 2 reads: 1
    pharmatiestDAO.sellDrug(selledDrug);
    int quan = drug.getQuantity() - quantity; // Thread 1: 1 - 1 = 0, Thread 2: 1 - 1 = 0
    drug.setQuantity(quan);
    pharmatiestDAO.updateObject(drug); // Both threads think they sold the last unit!
}
```

**Impact:** Both sales succeed, resulting in `0` quantity but 2 units sold (inventory mismatch).

## Current State (Legacy Code)

```java
// Room.java (lines 1-88) - NO CONCURRENCY CONTROL
@Entity
@Table(name = "Rooms")
public class Room implements java.io.Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "roomId")
    private Integer roomId;

    private int numberOfBeds;
    private int numberOfAvailableBeds; // RACE CONDITION: No version field!

    // No @Version annotation
    // No optimistic locking
    // No concurrency protection
}
```

```java
// Drug.java (lines 1-115) - NO CONCURRENCY CONTROL
@Entity
@Table(name = "Drugs")
public class Drug implements java.io.Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "drugId")
    private Integer drugId;

    private int quantity; // RACE CONDITION: No version field!

    // No @Version annotation
    // No optimistic locking
    // No concurrency protection
}
```

**Legacy Code References:**
- Room entity: `src/main/java/com/hospital/models/Room.java` (lines 1-88)
- Drug entity: `src/main/java/com/hospital/models/Drug.java` (lines 1-115)
- Bed booking race condition: `src/main/java/com/hospital/actions/ReceptioniestListener.java` (lines 148-153)
- Drug sale race condition: `src/main/java/com/hospital/actions/PharmatiestListener.java` (lines 176-181)

## Target State (Spring Boot with Optimistic Locking)

```java
// Room.java - WITH OPTIMISTIC LOCKING
package com.hospital.domain;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "room")
@Data
public class Room extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_number", nullable = false, unique = true)
    private Integer roomNumber;

    @Column(name = "number_of_beds", nullable = false)
    private Integer numberOfBeds;

    @Column(name = "number_of_available_beds", nullable = false)
    private Integer numberOfAvailableBeds; // Protected by @Version

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    // OPTIMISTIC LOCKING: Version field
    @Version
    @Column(name = "version", nullable = false)
    private Long version; // Auto-incremented by JPA on each update

    // Auditing fields inherited from BaseEntity
    // created_date, last_modified_date, created_by, last_modified_by, deleted
}
```

```java
// Drug.java - WITH OPTIMISTIC LOCKING
package com.hospital.domain;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "drug")
@Data
public class Drug extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "cost", nullable = false, precision = 10, scale = 2)
    private BigDecimal cost;

    @Column(name = "quantity", nullable = false)
    private Integer quantity; // Protected by @Version

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "expiration_date", nullable = false)
    private LocalDate expirationDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    // OPTIMISTIC LOCKING: Version field
    @Version
    @Column(name = "version", nullable = false)
    private Long version; // Auto-incremented by JPA on each update

    // Auditing fields inherited from BaseEntity
}
```

## Database Migration Script (Flyway V8)

```sql
-- V8__add_version_fields_optimistic_locking.sql

-- ========================================
-- ADD VERSION FIELDS FOR OPTIMISTIC LOCKING
-- ========================================
-- Adds version column to entities with concurrency risks
-- Version is auto-incremented by JPA on each UPDATE
-- Prevents race conditions (lost updates)
-- ========================================

SET @migration_user = 'system';
SET @migration_timestamp = NOW();

-- ========================================
-- STEP 1: ADD VERSION COLUMN TO ROOM TABLE
-- ========================================

-- Add version column (default 0 for existing records)
ALTER TABLE room
ADD COLUMN version BIGINT NOT NULL DEFAULT 0
COMMENT 'Optimistic locking version (auto-incremented by JPA on updates)';

-- Create index on version for performance
CREATE INDEX idx_room_version ON room(version);

-- ========================================
-- STEP 2: ADD VERSION COLUMN TO DRUG TABLE
-- ========================================

-- Add version column (default 0 for existing records)
ALTER TABLE drug
ADD COLUMN version BIGINT NOT NULL DEFAULT 0
COMMENT 'Optimistic locking version (auto-incremented by JPA on updates)';

-- Create index on version for performance
CREATE INDEX idx_drug_version ON drug(version);

-- ========================================
-- STEP 3: MIGRATION LOGGING
-- ========================================

INSERT INTO migration_log (
    table_name,
    legacy_count,
    migrated_count,
    migration_date,
    migration_by,
    notes
)
VALUES
    ('room', (SELECT COUNT(*) FROM room), (SELECT COUNT(*) FROM room WHERE version = 0), @migration_timestamp, @migration_user, 'Added version column for optimistic locking (prevents bed booking race condition)'),
    ('drug', (SELECT COUNT(*) FROM drug), (SELECT COUNT(*) FROM drug WHERE version = 0), @migration_timestamp, @migration_user, 'Added version column for optimistic locking (prevents drug sale race condition)');

-- ========================================
-- STEP 4: VALIDATION QUERIES
-- ========================================

-- Validation 1: All rooms should have version = 0 initially
SELECT COUNT(*) AS rooms_with_invalid_version
FROM room
WHERE version != 0;

-- Validation 2: All drugs should have version = 0 initially
SELECT COUNT(*) AS drugs_with_invalid_version
FROM drug
WHERE version != 0;

-- Validation 3: Version column should be NOT NULL
SELECT
    TABLE_NAME,
    COLUMN_NAME,
    IS_NULLABLE,
    COLUMN_DEFAULT
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN ('room', 'drug')
  AND COLUMN_NAME = 'version';
```

## Service Layer Implementation with Optimistic Locking

### Bed Booking Service (WITH Optimistic Locking)

```java
package com.hospital.service;

import com.hospital.domain.Room;
import com.hospital.domain.BookBed;
import com.hospital.repository.RoomRepository;
import com.hospital.repository.BookBedRepository;
import com.hospital.exception.InsufficientBedsException;
import com.hospital.exception.ConcurrentUpdateException;
import jakarta.persistence.OptimisticLockException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BedBookingService {

    private final RoomRepository roomRepository;
    private final BookBedRepository bookBedRepository;

    /**
     * Books a bed for a patient with optimistic locking protection.
     *
     * Retries up to 3 times with exponential backoff if concurrent update detected.
     *
     * @param roomId The room ID
     * @param patientId The patient ID
     * @param department The department name
     * @return The created BookBed record
     * @throws InsufficientBedsException if no beds available
     * @throws ConcurrentUpdateException if retry limit exceeded
     */
    @Transactional
    @Retryable(
        retryFor = {OptimisticLockException.class, ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2)
    )
    public BookBed bookBed(Long roomId, Long patientId, String department) {
        log.info("Attempting to book bed in room {} for patient {}", roomId, patientId);

        // Fetch room with optimistic lock
        Room room = roomRepository.findById(roomId)
            .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + roomId));

        // Check bed availability
        if (room.getNumberOfAvailableBeds() <= 0) {
            log.warn("No beds available in room {}", roomId);
            throw new InsufficientBedsException(
                String.format("No beds available in room %d", roomId)
            );
        }

        // Decrement available beds (PROTECTED BY OPTIMISTIC LOCK)
        room.setNumberOfAvailableBeds(room.getNumberOfAvailableBeds() - 1);

        // Save room (version will be incremented automatically)
        // If another thread modified the room, OptimisticLockException is thrown
        try {
            room = roomRepository.save(room);
            log.info("Successfully decremented available beds in room {}. New count: {}",
                     roomId, room.getNumberOfAvailableBeds());
        } catch (OptimisticLockException | ObjectOptimisticLockingFailureException e) {
            log.warn("Concurrent update detected for room {}. Retry will be attempted.", roomId);
            throw e; // @Retryable will catch and retry
        }

        // Create bed booking record
        BookBed bookBed = new BookBed();
        bookBed.setRoom(room);
        bookBed.setPatient(patientRepository.getReferenceById(patientId));
        bookBed.setDepartment(department);
        bookBed.setDatePlaced(LocalDateTime.now());
        bookBed.setStatus(false);

        bookBed = bookBedRepository.save(bookBed);
        log.info("Bed booked successfully: {}", bookBed.getId());

        return bookBed;
    }

    /**
     * Cancels a bed booking and increments available beds.
     *
     * @param bookBedId The booking ID to cancel
     */
    @Transactional
    @Retryable(
        retryFor = {OptimisticLockException.class, ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2)
    )
    public void cancelBooking(Long bookBedId) {
        log.info("Cancelling bed booking {}", bookBedId);

        BookBed bookBed = bookBedRepository.findById(bookBedId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookBedId));

        Room room = bookBed.getRoom();

        // Increment available beds (PROTECTED BY OPTIMISTIC LOCK)
        room.setNumberOfAvailableBeds(room.getNumberOfAvailableBeds() + 1);

        try {
            roomRepository.save(room);
            log.info("Incremented available beds in room {}. New count: {}",
                     room.getId(), room.getNumberOfAvailableBeds());
        } catch (OptimisticLockException | ObjectOptimisticLockingFailureException e) {
            log.warn("Concurrent update detected for room {}. Retry will be attempted.", room.getId());
            throw e;
        }

        // Delete booking
        bookBedRepository.delete(bookBed);
        log.info("Bed booking cancelled successfully: {}", bookBedId);
    }
}
```

### Drug Sale Service (WITH Optimistic Locking)

```java
package com.hospital.service;

import com.hospital.domain.Drug;
import com.hospital.domain.SoldDrug;
import com.hospital.repository.DrugRepository;
import com.hospital.repository.SoldDrugRepository;
import com.hospital.exception.InsufficientStockException;
import com.hospital.exception.ExpiredDrugException;
import com.hospital.exception.ConcurrentUpdateException;
import jakarta.persistence.OptimisticLockException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class PharmacyService {

    private final DrugRepository drugRepository;
    private final SoldDrugRepository soldDrugRepository;
    private final NotificationService notificationService;

    private static final int LOW_STOCK_THRESHOLD = 50;

    /**
     * Sells a drug to a patient with optimistic locking protection.
     *
     * Retries up to 3 times with exponential backoff if concurrent update detected.
     *
     * @param drugId The drug ID
     * @param quantity The quantity to sell
     * @param patientId The patient ID
     * @param pharmacistId The pharmacist ID
     * @param treatmentStartDate Treatment start date
     * @param treatmentEndDate Treatment end date
     * @param dosagePerDay Dosage instructions
     * @return The created SoldDrug record
     * @throws InsufficientStockException if not enough stock
     * @throws ExpiredDrugException if drug is expired
     * @throws ConcurrentUpdateException if retry limit exceeded
     */
    @Transactional
    @Retryable(
        retryFor = {OptimisticLockException.class, ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2)
    )
    public SoldDrug sellDrug(
        Long drugId,
        Integer quantity,
        Long patientId,
        Long pharmacistId,
        LocalDate treatmentStartDate,
        LocalDate treatmentEndDate,
        String dosagePerDay
    ) {
        log.info("Attempting to sell {} units of drug {} to patient {}", quantity, drugId, patientId);

        // Fetch drug with optimistic lock
        Drug drug = drugRepository.findById(drugId)
            .orElseThrow(() -> new ResourceNotFoundException("Drug not found: " + drugId));

        // Validate drug is not expired
        if (drug.getExpirationDate().isBefore(LocalDate.now())) {
            log.warn("Attempt to sell expired drug {}: {}", drugId, drug.getName());
            throw new ExpiredDrugException(
                String.format("Drug '%s' expired on %s", drug.getName(), drug.getExpirationDate())
            );
        }

        // Validate sufficient stock (BUSINESS RULE: quantity < available stock)
        if (quantity >= drug.getQuantity()) {
            log.warn("Insufficient stock for drug {}: requested {}, available {}",
                     drugId, quantity, drug.getQuantity());
            throw new InsufficientStockException(
                String.format("Insufficient stock for drug '%s': requested %d, available %d",
                              drug.getName(), quantity, drug.getQuantity())
            );
        }

        // Decrement stock (PROTECTED BY OPTIMISTIC LOCK)
        int previousQuantity = drug.getQuantity();
        drug.setQuantity(previousQuantity - quantity);

        // Save drug (version will be incremented automatically)
        // If another thread modified the drug, OptimisticLockException is thrown
        try {
            drug = drugRepository.save(drug);
            log.info("Successfully decremented stock for drug {}. Previous: {}, New: {}",
                     drugId, previousQuantity, drug.getQuantity());
        } catch (OptimisticLockException | ObjectOptimisticLockingFailureException e) {
            log.warn("Concurrent update detected for drug {}. Retry will be attempted.", drugId);
            throw e; // @Retryable will catch and retry
        }

        // Check for low stock alert
        if (drug.getQuantity() <= LOW_STOCK_THRESHOLD) {
            log.warn("Low stock alert for drug {}: {} units remaining", drug.getName(), drug.getQuantity());
            notificationService.sendLowStockAlert(drug);
        }

        // Create sold drug record (NOT INVOICED YET)
        SoldDrug soldDrug = new SoldDrug();
        soldDrug.setDrug(drug);
        soldDrug.setPatient(patientRepository.getReferenceById(patientId));
        soldDrug.setPharmacist(pharmacistRepository.getReferenceById(pharmacistId));
        soldDrug.setQuantity(quantity);
        soldDrug.setSoldDate(LocalDate.now());
        soldDrug.setTreatmentStartDate(treatmentStartDate);
        soldDrug.setTreatmentEndDate(treatmentEndDate);
        soldDrug.setDosagePerDay(dosagePerDay);
        soldDrug.setInvoiced(false); // NOT YET INVOICED (fixes legacy bug)

        soldDrug = soldDrugRepository.save(soldDrug);
        log.info("Drug sale recorded successfully: {}", soldDrug.getId());

        return soldDrug;
    }
}
```

### Exception Handling

```java
package com.hospital.exception;

import jakarta.persistence.OptimisticLockException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Handles optimistic locking failures (after retry exhaustion).
     *
     * This exception is thrown when:
     * 1. Two threads try to update the same entity simultaneously
     * 2. The @Version field has been modified by another transaction
     * 3. All retry attempts have been exhausted
     *
     * User should retry the operation manually.
     */
    @ExceptionHandler({OptimisticLockException.class, ObjectOptimisticLockingFailureException.class})
    public ResponseEntity<ErrorResponse> handleOptimisticLockException(Exception ex) {
        log.error("Optimistic lock exception after retry exhaustion", ex);

        ErrorResponse error = ErrorResponse.builder()
            .status(HttpStatus.CONFLICT.value())
            .error("Concurrent Update Detected")
            .message("The resource you are trying to update was modified by another user. Please refresh and try again.")
            .timestamp(LocalDateTime.now())
            .build();

        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientStock(InsufficientStockException ex) {
        log.warn("Insufficient stock: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
            .status(HttpStatus.BAD_REQUEST.value())
            .error("Insufficient Stock")
            .message(ex.getMessage())
            .timestamp(LocalDateTime.now())
            .build();

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(InsufficientBedsException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientBeds(InsufficientBedsException ex) {
        log.warn("Insufficient beds: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
            .status(HttpStatus.BAD_REQUEST.value())
            .error("Insufficient Beds")
            .message(ex.getMessage())
            .timestamp(LocalDateTime.now())
            .build();

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }
}
```

## Acceptance Criteria

### 1. Version Column Added to Room Entity

**GIVEN** the Room entity has a concurrency risk
**WHEN** the migration completes
**THEN** the room table should have a `version` column
**AND** the column should be BIGINT NOT NULL DEFAULT 0
**AND** all existing room records should have version = 0
**AND** the Room entity should have `@Version` annotation

### 2. Version Column Added to Drug Entity

**GIVEN** the Drug entity has a concurrency risk
**WHEN** the migration completes
**THEN** the drug table should have a `version` column
**AND** the column should be BIGINT NOT NULL DEFAULT 0
**AND** all existing drug records should have version = 0
**AND** the Drug entity should have `@Version` annotation

### 3. Concurrent Bed Booking Prevented

**GIVEN** two receptionists simultaneously try to book the last bed
**WHEN** both requests execute at the same time
**THEN** only one booking should succeed
**AND** the other should receive OptimisticLockException
**AND** retry logic should attempt the failed booking again
**AND** if still no beds available, InsufficientBedsException should be thrown
**AND** available beds count should be accurate (never negative)

### 4. Concurrent Drug Sale Prevented

**GIVEN** two pharmacists simultaneously try to sell the last drug unit
**WHEN** both requests execute at the same time
**THEN** only one sale should succeed
**AND** the other should receive OptimisticLockException
**AND** retry logic should attempt the failed sale again
**AND** if still insufficient stock, InsufficientStockException should be thrown
**AND** drug quantity should be accurate (never negative)

### 5. Retry Logic Works Correctly

**GIVEN** an OptimisticLockException occurs
**WHEN** the retry logic executes
**THEN** the operation should be retried up to 3 times
**AND** exponential backoff should be applied (100ms, 200ms, 400ms)
**AND** if all retries fail, exception should be propagated to client
**AND** client should receive user-friendly error message

### 6. Version Incremented on Update

**GIVEN** a Room or Drug entity is updated
**WHEN** the entity is saved
**THEN** the version field should be automatically incremented by JPA
**AND** the version should increase by 1 on each save
**AND** concurrent updates should detect version mismatch

### 7. OptimisticLockException Thrown on Conflict

**GIVEN** two transactions update the same entity
**WHEN** the second transaction tries to commit
**THEN** OptimisticLockException should be thrown
**AND** the exception message should indicate version mismatch
**AND** the second transaction should be rolled back

### 8. User-Friendly Error Message

**GIVEN** OptimisticLockException occurs after retry exhaustion
**WHEN** the client receives the response
**THEN** the response status should be 409 CONFLICT
**AND** the error message should say "The resource you are trying to update was modified by another user. Please refresh and try again."
**AND** the client should be able to retry manually

### 9. Performance Not Degraded

**GIVEN** optimistic locking is enabled
**WHEN** normal (non-conflicting) updates occur
**THEN** performance should be similar to without locking
**AND** no additional database locks should be held
**AND** read operations should not be affected

### 10. Migration Idempotent

**GIVEN** the migration script has been run once
**WHEN** the migration script is run again
**THEN** the version column should already exist (no error)
**AND** no data should be lost
**AND** all version values should remain unchanged

## Business Rules to Preserve

1. **Bed Availability Integrity:** Available beds count must never be negative
2. **Drug Stock Integrity:** Drug quantity must never be negative
3. **Single Booking Per Bed:** Each bed can only be booked by one patient at a time
4. **Single Sale Per Unit:** Each drug unit can only be sold once
5. **Retry on Conflict:** Concurrent updates should be retried automatically (up to 3 times)
6. **User Notification:** Users should be informed when concurrent update detected
7. **No Overbooking:** Race conditions should not result in overbooking beds
8. **No Overselling:** Race conditions should not result in overselling drugs
9. **Performance Priority:** Optimistic locking (no database locks) preferred over pessimistic locking
10. **Low Conflict Assumption:** System assumes conflicts are rare (optimistic approach is appropriate)

## Testing Requirements

### Unit Tests (Race Condition Simulation)

```java
@SpringBootTest
@Transactional
class OptimisticLockingTest {

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private DrugRepository drugRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void concurrentRoomUpdate_ShouldThrowOptimisticLockException() {
        // Arrange: Create room with 1 bed available
        Room room = new Room();
        room.setRoomNumber(101);
        room.setNumberOfBeds(10);
        room.setNumberOfAvailableBeds(1);
        room = roomRepository.save(room);
        entityManager.flush();
        entityManager.clear();

        Long roomId = room.getId();

        // Act: Simulate concurrent updates

        // Thread 1: Fetch room and decrement
        Room room1 = roomRepository.findById(roomId).orElseThrow();
        assertThat(room1.getNumberOfAvailableBeds()).isEqualTo(1);
        assertThat(room1.getVersion()).isEqualTo(0L);
        room1.setNumberOfAvailableBeds(0);

        // Thread 2: Fetch room and decrement (before Thread 1 commits)
        entityManager.clear(); // Simulate separate transaction
        Room room2 = roomRepository.findById(roomId).orElseThrow();
        assertThat(room2.getNumberOfAvailableBeds()).isEqualTo(1); // Still 1 (Thread 1 not committed)
        assertThat(room2.getVersion()).isEqualTo(0L);
        room2.setNumberOfAvailableBeds(0);

        // Thread 1: Save (succeeds, version becomes 1)
        room1 = roomRepository.save(room1);
        entityManager.flush();
        assertThat(room1.getVersion()).isEqualTo(1L);

        // Thread 2: Save (fails, version mismatch)
        assertThatThrownBy(() -> {
            roomRepository.save(room2);
            entityManager.flush();
        })
        .isInstanceOf(OptimisticLockException.class);
    }

    @Test
    void concurrentDrugUpdate_ShouldThrowOptimisticLockException() {
        // Arrange: Create drug with 1 unit available
        Drug drug = new Drug();
        drug.setName("Test Drug");
        drug.setCost(new BigDecimal("10.00"));
        drug.setQuantity(1);
        drug.setStartDate(LocalDate.now());
        drug.setExpirationDate(LocalDate.now().plusYears(1));
        drug = drugRepository.save(drug);
        entityManager.flush();
        entityManager.clear();

        Long drugId = drug.getId();

        // Act: Simulate concurrent updates

        // Thread 1: Fetch drug and decrement
        Drug drug1 = drugRepository.findById(drugId).orElseThrow();
        assertThat(drug1.getQuantity()).isEqualTo(1);
        assertThat(drug1.getVersion()).isEqualTo(0L);
        drug1.setQuantity(0);

        // Thread 2: Fetch drug and decrement
        entityManager.clear();
        Drug drug2 = drugRepository.findById(drugId).orElseThrow();
        assertThat(drug2.getQuantity()).isEqualTo(1);
        assertThat(drug2.getVersion()).isEqualTo(0L);
        drug2.setQuantity(0);

        // Thread 1: Save (succeeds, version becomes 1)
        drug1 = drugRepository.save(drug1);
        entityManager.flush();
        assertThat(drug1.getVersion()).isEqualTo(1L);

        // Thread 2: Save (fails, version mismatch)
        assertThatThrownBy(() -> {
            drugRepository.save(drug2);
            entityManager.flush();
        })
        .isInstanceOf(OptimisticLockException.class);
    }

    @Test
    void versionField_ShouldAutoIncrementOnUpdate() {
        // Arrange
        Room room = new Room();
        room.setRoomNumber(102);
        room.setNumberOfBeds(10);
        room.setNumberOfAvailableBeds(10);
        room = roomRepository.save(room);

        assertThat(room.getVersion()).isEqualTo(0L);

        // Act: Update 1
        room.setNumberOfAvailableBeds(9);
        room = roomRepository.save(room);

        // Assert: Version incremented
        assertThat(room.getVersion()).isEqualTo(1L);

        // Act: Update 2
        room.setNumberOfAvailableBeds(8);
        room = roomRepository.save(room);

        // Assert: Version incremented again
        assertThat(room.getVersion()).isEqualTo(2L);
    }
}
```

### Integration Tests (Concurrent Thread Execution)

```java
@SpringBootTest
class ConcurrencyIntegrationTest {

    @Autowired
    private BedBookingService bedBookingService;

    @Autowired
    private PharmacyService pharmacyService;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private DrugRepository drugRepository;

    @Test
    void concurrentBedBooking_ShouldPreventOverbooking() throws InterruptedException {
        // Arrange: Create room with 1 bed
        Room room = new Room();
        room.setRoomNumber(201);
        room.setNumberOfBeds(10);
        room.setNumberOfAvailableBeds(1);
        room = roomRepository.save(room);
        Long roomId = room.getId();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(2);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // Act: Two threads try to book the last bed simultaneously
        Runnable bookingTask1 = () -> {
            try {
                bedBookingService.bookBed(roomId, 1L, "Emergency");
                successCount.incrementAndGet();
            } catch (InsufficientBedsException e) {
                failureCount.incrementAndGet();
            } finally {
                latch.countDown();
            }
        };

        Runnable bookingTask2 = () -> {
            try {
                bedBookingService.bookBed(roomId, 2L, "Emergency");
                successCount.incrementAndGet();
            } catch (InsufficientBedsException e) {
                failureCount.incrementAndGet();
            } finally {
                latch.countDown();
            }
        };

        executor.submit(bookingTask1);
        executor.submit(bookingTask2);

        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        // Assert: Only one booking should succeed
        assertThat(successCount.get()).isEqualTo(1);
        assertThat(failureCount.get()).isEqualTo(1);

        // Assert: Available beds should be 0 (not negative!)
        Room updatedRoom = roomRepository.findById(roomId).orElseThrow();
        assertThat(updatedRoom.getNumberOfAvailableBeds()).isEqualTo(0);
    }

    @Test
    void concurrentDrugSale_ShouldPreventOverselling() throws InterruptedException {
        // Arrange: Create drug with 1 unit
        Drug drug = new Drug();
        drug.setName("Test Drug");
        drug.setCost(new BigDecimal("10.00"));
        drug.setQuantity(1);
        drug.setStartDate(LocalDate.now());
        drug.setExpirationDate(LocalDate.now().plusYears(1));
        drug = drugRepository.save(drug);
        Long drugId = drug.getId();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(2);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // Act: Two threads try to sell the last unit simultaneously
        Runnable saleTask1 = () -> {
            try {
                pharmacyService.sellDrug(
                    drugId, 1, 1L, 1L,
                    LocalDate.now(), LocalDate.now().plusDays(7), "1x daily"
                );
                successCount.incrementAndGet();
            } catch (InsufficientStockException e) {
                failureCount.incrementAndGet();
            } finally {
                latch.countDown();
            }
        };

        Runnable saleTask2 = () -> {
            try {
                pharmacyService.sellDrug(
                    drugId, 1, 2L, 2L,
                    LocalDate.now(), LocalDate.now().plusDays(7), "1x daily"
                );
                successCount.incrementAndGet();
            } catch (InsufficientStockException e) {
                failureCount.incrementAndGet();
            } finally {
                latch.countDown();
            }
        };

        executor.submit(saleTask1);
        executor.submit(saleTask2);

        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        // Assert: Only one sale should succeed
        assertThat(successCount.get()).isEqualTo(1);
        assertThat(failureCount.get()).isEqualTo(1);

        // Assert: Drug quantity should be 0 (not negative!)
        Drug updatedDrug = drugRepository.findById(drugId).orElseThrow();
        assertThat(updatedDrug.getQuantity()).isEqualTo(0);
    }
}
```

### Performance Tests

```java
@SpringBootTest
class OptimisticLockingPerformanceTest {

    @Autowired
    private RoomRepository roomRepository;

    @Test
    void optimisticLocking_ShouldNotDegradePerformance() {
        // Arrange: Create room
        Room room = new Room();
        room.setRoomNumber(301);
        room.setNumberOfBeds(100);
        room.setNumberOfAvailableBeds(100);
        room = roomRepository.save(room);
        Long roomId = room.getId();

        // Act: Measure 1000 sequential updates (no conflicts)
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 1000; i++) {
            Room r = roomRepository.findById(roomId).orElseThrow();
            r.setNumberOfAvailableBeds(r.getNumberOfAvailableBeds() - 1);
            roomRepository.save(r);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        // Assert: Should complete in reasonable time (< 5 seconds)
        assertThat(duration).isLessThan(5000);

        // Assert: Final state correct
        Room finalRoom = roomRepository.findById(roomId).orElseThrow();
        assertThat(finalRoom.getNumberOfAvailableBeds()).isEqualTo(100 - 1000);
        assertThat(finalRoom.getVersion()).isEqualTo(1000L);
    }
}
```

### Test Coverage Target
- Unit tests: 100% coverage of version field behavior
- Integration tests: 100% coverage of concurrent scenarios
- Performance tests: Baseline performance established

## Rollback Plan

### Scenario 1: Application Performance Degraded

**If optimistic locking causes unexpected performance issues:**

1. Check if conflicts are more frequent than expected
2. Analyze logs for OptimisticLockException frequency
3. If conflicts > 10% of operations:
   - Consider switching to pessimistic locking for specific operations
   - Use `@Lock(LockModeType.PESSIMISTIC_WRITE)` on repository methods
4. If performance still unacceptable:
   - Rollback to version without @Version annotation
   - Re-evaluate locking strategy

### Scenario 2: Retry Logic Causes Delays

**If retry logic with exponential backoff causes user experience issues:**

1. Reduce retry count from 3 to 2
2. Reduce backoff delay from 100ms to 50ms
3. Add timeout to prevent infinite retries
4. Monitor user feedback

### Scenario 3: Migration Fails

**If migration script fails to add version column:**

1. Check database user permissions (ALTER TABLE required)
2. Check for database version compatibility
3. Manually run migration:
   ```sql
   ALTER TABLE room ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
   ALTER TABLE drug ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
   ```
4. Re-run Flyway migration

### Scenario 4: Complete Rollback Required

**If optimistic locking cannot be fixed:**

1. Remove @Version annotation from Room and Drug entities
2. Drop version columns:
   ```sql
   ALTER TABLE room DROP COLUMN version;
   ALTER TABLE drug DROP COLUMN version;
   ```
3. Accept race condition risk (temporary)
4. Implement alternative solution (pessimistic locking, queue-based booking)

## Definition of Done

- [ ] Database migration script V8 created and tested
- [ ] Version column added to room table
- [ ] Version column added to drug table
- [ ] @Version annotation added to Room entity
- [ ] @Version annotation added to Drug entity
- [ ] BedBookingService refactored with optimistic locking and retry
- [ ] PharmacyService refactored with optimistic locking and retry
- [ ] OptimisticLockException handler implemented
- [ ] Retry logic configured with exponential backoff
- [ ] User-friendly error messages implemented
- [ ] Unit tests for race conditions written and passing (3 tests)
- [ ] Integration tests for concurrent operations written and passing (2 tests)
- [ ] Performance tests written and passing (1 test)
- [ ] Load testing performed (simulate 100 concurrent bed bookings)
- [ ] Load testing performed (simulate 100 concurrent drug sales)
- [ ] Documentation updated with optimistic locking explanation
- [ ] Code reviewed and approved
- [ ] Stakeholder demo completed (show race condition prevention)
- [ ] Production monitoring alerts configured for OptimisticLockException frequency
- [ ] Rollback procedure documented and tested
- [ ] Performance baseline established and acceptable
- [ ] Conflict rate measured and acceptable (< 5%)
