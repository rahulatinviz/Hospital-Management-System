# HMS-SVC-030: Bed Booking Concurrency Control with Optimistic Locking

## Story Information

- **Story ID:** HMS-SVC-030
- **Title:** Implement Bed Booking Concurrency Control to Prevent Double-Booking Race Condition
- **Module:** Service Layer - Bed Booking Concurrency
- **Phase:** 4 (Service Layer)
- **Priority:** HIGH
- **Estimated Effort:** 6 hours
- **Dependencies:** HMS-DATA-005 (Optimistic Locking @Version Fields), HMS-SVC-009 (Bed Booking Service), HMS-REP-011 (Room Repository), HMS-REP-012 (BookBed Repository)
- **Risk Level:** HIGH - Race Condition Causes Overbooking

## Description

As a backend developer, I want to implement robust concurrency control for bed booking operations using optimistic locking with automatic retry logic, so that race conditions are prevented when multiple receptionists simultaneously attempt to book the last available bed, ensuring bed count integrity and preventing negative available bed scenarios.

## Problem Statement

### Critical Race Condition Identified

**Scenario:** Two receptionists simultaneously book the last available bed in Room 101.

```
Timeline:
T0: Room 101 has 1 bed available (numberOfAvailableBeds = 1)
T1: Receptionist A reads Room 101 → sees 1 bed available
T2: Receptionist B reads Room 101 → sees 1 bed available (A hasn't committed yet)
T3: Receptionist A decrements: 1 - 1 = 0, saves Room 101
T4: Receptionist B decrements: 1 - 1 = 0, saves Room 101
T5: Room 101 now has -1 beds available (TWO BOOKINGS FOR ONE BED!)
```

**Root Cause:** Read-modify-write operation without synchronization.

**Impact:**
- Overbooking causes operational chaos (2 patients assigned to 1 bed)
- Negative bed count breaks business logic
- Receptionists lose trust in system accuracy
- Patient experience suffers (booking conflicts at check-in)

## Current State (Legacy Code)

```java
// ReceptioniestListener.java (lines 176-208) - RACE CONDITION PRESENT
public void bookBed(HttpServletRequest request, HttpServletResponse response) {
    try {
        int roomID = Integer.parseInt(request.getParameter("roomTypeID"));
        int patientID = Integer.parseInt(request.getParameter("patientID"));
        String departement = request.getParameter("departement");

        BookBed bookBed = new BookBed();
        bookBed.setDatePlaced(new Date());
        bookBed.setDepartement(departement);
        bookBed.setStatus(false);

        Patient patient = (Patient) receptioniestDAO.getObject(patientID, Patient.class);
        bookBed.setPatient(patient);

        // RACE CONDITION: No synchronization!
        Room room = (Room) receptioniestDAO.getObject(roomID, Room.class); // Line 189: Read
        room.setNumberOfAvailableBeds(room.getNumberOfAvailableBeds() - 1); // Line 190: Modify (can go negative!)
        bookBed.setRoom(room);

        receptioniestDAO.saveObject(bookBed); // Line 193: Write (both threads succeed!)

        response.sendRedirect("bookBed.jsp?add=true");

    } catch (Exception ex) {
        response.sendRedirect("bookBed.jsp?error=true");
        ex.printStackTrace();
    }
}
```

**Legacy Code Problems:**
1. **No Availability Check:** Never validates `numberOfAvailableBeds > 0` before decrementing
2. **No Version Field:** Room entity has no `@Version` annotation for optimistic locking
3. **No Transaction Boundaries:** Each operation may be in separate transaction
4. **No Retry Logic:** Concurrent updates cause silent failures
5. **No Exception Handling:** OptimisticLockException never caught or handled

**Legacy Code References:**
- Bed booking logic: `src/main/java/com/hospital/actions/ReceptioniestListener.java` (lines 176-208)
- Room entity: `src/main/java/com/hospital/models/Room.java` (lines 1-88) - NO @Version field
- BookBed entity: `src/main/java/com/hospital/models/BookBed.java` (lines 1-84)

## Target State (Spring Boot with Optimistic Locking)

### Room Entity (WITH Optimistic Locking)

```java
package com.hospital.domain;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Table(name = "room")
@Data
@EqualsAndHashCode(callSuper = true)
public class Room extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_number", nullable = false, unique = true)
    private Integer roomNumber;

    @Column(name = "number_of_beds", nullable = false)
    private Integer numberOfBeds;

    @Column(name = "number_of_available_beds", nullable = false)
    private Integer numberOfAvailableBeds; // PROTECTED BY @Version

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    // OPTIMISTIC LOCKING: Version field added by HMS-DATA-005
    @Version
    @Column(name = "version", nullable = false)
    private Long version; // Auto-incremented by JPA on each update

    // Auditing fields inherited from BaseEntity
}
```

### Bed Booking Service (WITH Concurrency Control)

```java
package com.hospital.service;

import com.hospital.domain.Room;
import com.hospital.domain.BookBed;
import com.hospital.domain.Patient;
import com.hospital.repository.RoomRepository;
import com.hospital.repository.BookBedRepository;
import com.hospital.repository.PatientRepository;
import com.hospital.exception.InsufficientBedsException;
import com.hospital.exception.ConcurrentBookingException;
import com.hospital.dto.BookBedRequest;
import com.hospital.dto.BookBedResponse;
import jakarta.persistence.OptimisticLockException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class BedBookingService {

    private final RoomRepository roomRepository;
    private final BookBedRepository bookBedRepository;
    private final PatientRepository patientRepository;
    private final NotificationService notificationService;

    /**
     * Books a bed for a patient with optimistic locking protection.
     *
     * Uses @Retryable to automatically retry on OptimisticLockException.
     * Retries up to 3 times with exponential backoff (100ms, 200ms, 400ms).
     * Transaction isolation level REPEATABLE_READ prevents phantom reads.
     *
     * @param request Booking request with room ID, patient ID, and department
     * @return BookBedResponse with booking details
     * @throws InsufficientBedsException if no beds available
     * @throws ConcurrentBookingException if all retries exhausted
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    @Retryable(
        retryFor = {OptimisticLockException.class, ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2.0, maxDelay = 400)
    )
    public BookBedResponse bookBed(BookBedRequest request) {
        log.info("Attempting to book bed in room {} for patient {} (department: {})",
                 request.getRoomId(), request.getPatientId(), request.getDepartment());

        // Step 1: Fetch room with optimistic lock
        Room room = roomRepository.findById(request.getRoomId())
            .orElseThrow(() -> new ResourceNotFoundException(
                String.format("Room not found with ID: %d", request.getRoomId())
            ));

        // Step 2: Fetch patient
        Patient patient = patientRepository.findById(request.getPatientId())
            .orElseThrow(() -> new ResourceNotFoundException(
                String.format("Patient not found with ID: %d", request.getPatientId())
            ));

        // Step 3: Check bed availability (BUSINESS RULE: must have beds available)
        if (room.getNumberOfAvailableBeds() <= 0) {
            log.warn("No beds available in room {}. Current count: {}",
                     room.getRoomNumber(), room.getNumberOfAvailableBeds());
            throw new InsufficientBedsException(
                String.format("No beds available in room %d. Current available: %d",
                              room.getRoomNumber(), room.getNumberOfAvailableBeds())
            );
        }

        // Step 4: Decrement available beds (PROTECTED BY OPTIMISTIC LOCK)
        int previousCount = room.getNumberOfAvailableBeds();
        room.setNumberOfAvailableBeds(previousCount - 1);
        int newCount = room.getNumberOfAvailableBeds();

        log.debug("Room {} bed count: {} -> {}", room.getRoomNumber(), previousCount, newCount);

        // Step 5: Save room (version will be incremented automatically)
        // If another thread modified the room, OptimisticLockException is thrown
        try {
            room = roomRepository.save(room);
            log.info("Successfully decremented available beds in room {}. Previous: {}, New: {}, Version: {}",
                     room.getRoomNumber(), previousCount, newCount, room.getVersion());
        } catch (OptimisticLockException | ObjectOptimisticLockingFailureException e) {
            log.warn("Concurrent update detected for room {} (version mismatch). Retry will be attempted. " +
                     "Current attempt will be rolled back.", room.getRoomNumber());
            throw e; // @Retryable will catch and retry (with fresh data)
        }

        // Step 6: Create bed booking record
        BookBed bookBed = new BookBed();
        bookBed.setRoom(room);
        bookBed.setPatient(patient);
        bookBed.setDepartment(request.getDepartment());
        bookBed.setDatePlaced(LocalDateTime.now());
        bookBed.setStatus(false); // Not yet checked in
        bookBed.setNotes(request.getNotes());

        bookBed = bookBedRepository.save(bookBed);
        log.info("Bed booked successfully. Booking ID: {}, Room: {}, Patient: {}, Remaining beds: {}",
                 bookBed.getId(), room.getRoomNumber(), patient.getName(), room.getNumberOfAvailableBeds());

        // Step 7: Send notification to patient (async)
        notificationService.sendBedBookingConfirmation(patient, room, bookBed);

        // Step 8: Return response
        return BookBedResponse.builder()
            .bookingId(bookBed.getId())
            .roomNumber(room.getRoomNumber())
            .roomType(room.getRoomType().getName())
            .patientName(patient.getName())
            .department(bookBed.getDepartment())
            .bookingDate(bookBed.getDatePlaced())
            .remainingBeds(room.getNumberOfAvailableBeds())
            .build();
    }

    /**
     * Cancels a bed booking and increments available beds.
     *
     * @param bookingId The booking ID to cancel
     * @throws ResourceNotFoundException if booking not found
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    @Retryable(
        retryFor = {OptimisticLockException.class, ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2.0)
    )
    public void cancelBooking(Long bookingId) {
        log.info("Cancelling bed booking {}", bookingId);

        // Step 1: Fetch booking
        BookBed bookBed = bookBedRepository.findById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException(
                String.format("Booking not found with ID: %d", bookingId)
            ));

        // Step 2: Fetch room with optimistic lock
        Room room = bookBed.getRoom();

        // Step 3: Increment available beds (PROTECTED BY OPTIMISTIC LOCK)
        int previousCount = room.getNumberOfAvailableBeds();
        room.setNumberOfAvailableBeds(previousCount + 1);
        int newCount = room.getNumberOfAvailableBeds();

        // Step 4: Validate bed count doesn't exceed total beds
        if (newCount > room.getNumberOfBeds()) {
            log.error("Data integrity violation: Available beds ({}) exceeds total beds ({}) in room {}",
                      newCount, room.getNumberOfBeds(), room.getRoomNumber());
            throw new DataIntegrityException(
                String.format("Cannot cancel booking: would result in %d available beds, " +
                              "but room only has %d total beds", newCount, room.getNumberOfBeds())
            );
        }

        // Step 5: Save room
        try {
            roomRepository.save(room);
            log.info("Incremented available beds in room {}. Previous: {}, New: {}, Version: {}",
                     room.getRoomNumber(), previousCount, newCount, room.getVersion());
        } catch (OptimisticLockException | ObjectOptimisticLockingFailureException e) {
            log.warn("Concurrent update detected for room {} during cancellation. Retry will be attempted.",
                     room.getRoomNumber());
            throw e;
        }

        // Step 6: Soft delete booking (don't hard delete for audit trail)
        bookBed.setDeleted(true);
        bookBed.setLastModifiedDate(LocalDateTime.now());
        bookBedRepository.save(bookBed);

        log.info("Bed booking cancelled successfully. Booking ID: {}, Room: {}, Remaining beds: {}",
                 bookingId, room.getRoomNumber(), room.getNumberOfAvailableBeds());

        // Step 7: Notify patient (async)
        notificationService.sendBookingCancellationNotification(bookBed.getPatient(), room);
    }

    /**
     * Updates an existing booking (change room or department).
     *
     * Atomically decrements old room, increments new room.
     *
     * @param bookingId The booking ID to update
     * @param request Updated booking details
     * @return Updated booking response
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    @Retryable(
        retryFor = {OptimisticLockException.class, ObjectOptimisticLockingFailureException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2.0)
    )
    public BookBedResponse updateBooking(Long bookingId, BookBedRequest request) {
        log.info("Updating bed booking {}", bookingId);

        // Step 1: Fetch existing booking
        BookBed bookBed = bookBedRepository.findById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException(
                String.format("Booking not found with ID: %d", bookingId)
            ));

        Room oldRoom = bookBed.getRoom();
        Long newRoomId = request.getRoomId();

        // Step 2: If room changed, handle bed count updates atomically
        if (!oldRoom.getId().equals(newRoomId)) {
            // Fetch new room
            Room newRoom = roomRepository.findById(newRoomId)
                .orElseThrow(() -> new ResourceNotFoundException(
                    String.format("New room not found with ID: %d", newRoomId)
                ));

            // Check new room has availability
            if (newRoom.getNumberOfAvailableBeds() <= 0) {
                throw new InsufficientBedsException(
                    String.format("No beds available in new room %d", newRoom.getRoomNumber())
                );
            }

            // Increment old room (release bed)
            oldRoom.setNumberOfAvailableBeds(oldRoom.getNumberOfAvailableBeds() + 1);
            roomRepository.save(oldRoom);
            log.info("Released bed in old room {}", oldRoom.getRoomNumber());

            // Decrement new room (book bed)
            newRoom.setNumberOfAvailableBeds(newRoom.getNumberOfAvailableBeds() - 1);
            roomRepository.save(newRoom);
            log.info("Booked bed in new room {}", newRoom.getRoomNumber());

            // Update booking room reference
            bookBed.setRoom(newRoom);
        }

        // Step 3: Update department if changed
        if (request.getDepartment() != null && !request.getDepartment().equals(bookBed.getDepartment())) {
            bookBed.setDepartment(request.getDepartment());
        }

        // Step 4: Update notes if provided
        if (request.getNotes() != null) {
            bookBed.setNotes(request.getNotes());
        }

        // Step 5: Save updated booking
        bookBed.setLastModifiedDate(LocalDateTime.now());
        bookBed = bookBedRepository.save(bookBed);

        log.info("Bed booking updated successfully. Booking ID: {}", bookingId);

        // Step 6: Return response
        Room finalRoom = bookBed.getRoom();
        return BookBedResponse.builder()
            .bookingId(bookBed.getId())
            .roomNumber(finalRoom.getRoomNumber())
            .roomType(finalRoom.getRoomType().getName())
            .patientName(bookBed.getPatient().getName())
            .department(bookBed.getDepartment())
            .bookingDate(bookBed.getDatePlaced())
            .remainingBeds(finalRoom.getNumberOfAvailableBeds())
            .build();
    }

    /**
     * Checks room availability (read-only operation, no locking needed).
     *
     * @param roomId Room ID to check
     * @return Number of available beds
     */
    @Transactional(readOnly = true)
    public Integer checkAvailability(Long roomId) {
        Room room = roomRepository.findById(roomId)
            .orElseThrow(() -> new ResourceNotFoundException(
                String.format("Room not found with ID: %d", roomId)
            ));

        return room.getNumberOfAvailableBeds();
    }
}
```

### Exception Handler

```java
package com.hospital.exception;

import jakarta.persistence.OptimisticLockException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@RestControllerAdvice
@Slf4j
public class BedBookingExceptionHandler {

    /**
     * Handles optimistic locking failures (after retry exhaustion).
     *
     * This exception is thrown when:
     * 1. Multiple receptionists try to book beds in the same room simultaneously
     * 2. The @Version field has been modified by another transaction
     * 3. All 3 retry attempts have been exhausted
     *
     * User should refresh the page and retry manually.
     */
    @ExceptionHandler({OptimisticLockException.class, ObjectOptimisticLockingFailureException.class})
    public ResponseEntity<ErrorResponse> handleOptimisticLockException(Exception ex) {
        log.error("Optimistic lock exception after retry exhaustion. " +
                  "Multiple users attempted to book beds in the same room simultaneously.", ex);

        ErrorResponse error = ErrorResponse.builder()
            .status(HttpStatus.CONFLICT.value())
            .error("Concurrent Booking Detected")
            .message("Another receptionist just booked a bed in this room. " +
                     "Please refresh the page to see updated availability and try again.")
            .timestamp(LocalDateTime.now())
            .retryable(true)
            .build();

        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    /**
     * Handles insufficient beds exception.
     */
    @ExceptionHandler(InsufficientBedsException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientBeds(InsufficientBedsException ex) {
        log.warn("Insufficient beds: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
            .status(HttpStatus.BAD_REQUEST.value())
            .error("No Beds Available")
            .message(ex.getMessage())
            .timestamp(LocalDateTime.now())
            .retryable(false)
            .build();

        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handles concurrent booking exception (custom exception for circuit breaker).
     */
    @ExceptionHandler(ConcurrentBookingException.class)
    public ResponseEntity<ErrorResponse> handleConcurrentBooking(ConcurrentBookingException ex) {
        log.error("Concurrent booking exception: {}", ex.getMessage());

        ErrorResponse error = ErrorResponse.builder()
            .status(HttpStatus.CONFLICT.value())
            .error("Booking Conflict")
            .message("Unable to complete booking due to high concurrent activity. " +
                     "Please try again in a few moments.")
            .timestamp(LocalDateTime.now())
            .retryable(true)
            .build();

        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }
}
```

## Acceptance Criteria

### 1. Optimistic Locking Prevents Overbooking

**GIVEN** Room 101 has 1 bed available
**AND** Receptionist A attempts to book the bed for Patient 1
**AND** Receptionist B simultaneously attempts to book the bed for Patient 2
**WHEN** both booking requests execute at the same time
**THEN** only one booking should succeed (A or B, not both)
**AND** the other should receive OptimisticLockException
**AND** retry logic should attempt the failed booking automatically
**AND** if still no beds available, InsufficientBedsException should be thrown
**AND** available beds count should be 0 (never negative)
**AND** exactly 1 BookBed record should be created

### 2. Retry Logic Works with Exponential Backoff

**GIVEN** an OptimisticLockException occurs during bed booking
**WHEN** the retry logic executes
**THEN** the operation should be retried up to 3 times
**AND** exponential backoff should be applied:
  - 1st retry: 100ms delay
  - 2nd retry: 200ms delay
  - 3rd retry: 400ms delay
**AND** each retry should fetch fresh data from database
**AND** if all retries fail, exception should be propagated to client
**AND** client should receive 409 CONFLICT status code

### 3. Bed Count Never Goes Negative

**GIVEN** Room 101 has 1 bed available
**WHEN** 5 concurrent booking attempts occur
**THEN** only 1 booking should succeed
**AND** the other 4 should fail with InsufficientBedsException
**AND** Room 101 should have 0 available beds (not -4!)
**AND** database integrity constraints should prevent negative values

### 4. Availability Check Validates Before Decrement

**GIVEN** Room 101 has 0 beds available
**WHEN** a receptionist attempts to book a bed
**THEN** the booking should fail immediately with InsufficientBedsException
**AND** no decrement operation should occur
**AND** no OptimisticLockException should be thrown (validation prevents it)
**AND** error message should clearly state "No beds available in room 101"

### 5. Version Field Auto-Increments on Update

**GIVEN** Room 101 has version = 0
**WHEN** a bed is booked successfully
**THEN** Room 101 version should be incremented to 1
**AND** the version increment should be automatic (JPA handles it)
**AND** subsequent bookings should see version = 1
**AND** concurrent updates should detect version mismatch

### 6. Transaction Isolation Prevents Phantom Reads

**GIVEN** transaction isolation level is REPEATABLE_READ
**WHEN** two concurrent transactions read Room 101
**THEN** each transaction should see a consistent snapshot
**AND** phantom reads should be prevented
**AND** if one transaction commits, the other should detect version mismatch
**AND** no lost updates should occur

### 7. User-Friendly Error Message After Retry Exhaustion

**GIVEN** OptimisticLockException occurs and all retries fail
**WHEN** the client receives the response
**THEN** the response status should be 409 CONFLICT
**AND** the error message should say "Another receptionist just booked a bed in this room. Please refresh the page to see updated availability and try again."
**AND** the response should include `retryable: true` flag
**AND** the client should refresh the page and show updated availability

### 8. Booking Cancellation Increments Bed Count

**GIVEN** Room 101 has 0 available beds (all booked)
**WHEN** a booking is cancelled
**THEN** Room 101 should have 1 available bed
**AND** the cancellation should use optimistic locking (same as booking)
**AND** retry logic should apply to cancellations too
**AND** concurrent cancellations should not cause bed count to exceed total beds

### 9. Booking Update Atomically Transfers Beds

**GIVEN** Booking 123 is in Room 101
**WHEN** the booking is updated to Room 102
**THEN** Room 101 available beds should increment by 1 (release)
**AND** Room 102 available beds should decrement by 1 (book)
**AND** both operations should occur in the same transaction (atomic)
**AND** if either operation fails, both should rollback
**AND** optimistic locking should apply to both rooms

### 10. Performance Not Degraded by Optimistic Locking

**GIVEN** optimistic locking is enabled
**WHEN** normal (non-conflicting) bed bookings occur
**THEN** performance should be similar to without locking
**AND** no database locks should be held (optimistic = no locks)
**AND** read operations (availability checks) should not be affected
**AND** 100 sequential bookings should complete in < 5 seconds

### 11. High Concurrency Scenario Handled Gracefully

**GIVEN** Room 101 has 3 beds available
**WHEN** 10 concurrent booking attempts occur simultaneously
**THEN** exactly 3 bookings should succeed
**AND** 7 bookings should fail with InsufficientBedsException
**AND** no bookings should receive stale data
**AND** no bookings should cause negative bed count
**AND** all failures should include clear error messages

### 12. Distributed Locking Considerations Documented

**GIVEN** the application runs in multi-instance deployment (load balanced)
**WHEN** concurrent bookings occur across different instances
**THEN** optimistic locking should work across instances (database-level)
**AND** no application-level distributed locks are needed (database handles it)
**AND** documentation should explain when to consider pessimistic locking
**AND** fallback strategies should be documented for high-conflict scenarios

### 13. Audit Trail Preserved for All Booking Attempts

**GIVEN** a booking attempt fails due to OptimisticLockException
**WHEN** the failure occurs
**THEN** the failure should be logged with room ID, patient ID, and timestamp
**AND** monitoring metrics should track OptimisticLockException frequency
**AND** alerts should fire if exception rate > 5% of booking attempts
**AND** audit logs should include retry attempts and final outcome

### 14. Notification Sent on Successful Booking

**GIVEN** a bed booking succeeds
**WHEN** the booking is saved
**THEN** a confirmation notification should be sent to the patient
**AND** the notification should include room number, department, and booking date
**AND** notification should be sent asynchronously (non-blocking)
**AND** booking should succeed even if notification fails

### 15. Soft Delete Preserves Booking History

**GIVEN** a booking is cancelled
**WHEN** the cancellation is processed
**THEN** the BookBed record should be soft deleted (deleted = true)
**AND** the record should remain in the database (for audit trail)
**AND** the record should not appear in active bookings queries
**AND** historical reports should still include the cancelled booking

## Business Rules to Preserve

1. **Bed Availability Integrity:** Available beds count must never be negative (hard constraint)
2. **Bed Count Bounds:** Available beds must never exceed total beds in room
3. **Single Booking Per Bed:** Each bed can only be booked by one patient at a time
4. **Atomic Booking:** Bed booking and room update must occur in single transaction
5. **Retry on Conflict:** Concurrent updates should be retried automatically (up to 3 times)
6. **User Notification:** Users should be informed when concurrent booking detected
7. **No Overbooking:** Race conditions should not result in overbooking beds
8. **Performance Priority:** Optimistic locking (no database locks) preferred over pessimistic locking
9. **Low Conflict Assumption:** System assumes conflicts are rare (optimistic approach is appropriate)
10. **Audit Trail:** All booking attempts (success and failure) must be logged
11. **Booking Cancellation:** Cancelled bookings should increment available bed count
12. **Department Tracking:** Each booking must be associated with a department
13. **Patient Notification:** Patients should receive booking confirmation
14. **Data Integrity:** Booking updates must validate room exists and has availability
15. **Soft Delete Only:** Bookings should never be hard deleted (audit compliance)

## Technical Implementation

### Step 1: Add Retry Configuration (5 minutes)

```java
package com.hospital.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.retry.annotation.EnableRetry;

@Configuration
@EnableRetry
public class RetryConfig {
    // @EnableRetry activates @Retryable annotations
    // No additional configuration needed
}
```

### Step 2: Add Custom Exceptions (10 minutes)

```java
package com.hospital.exception;

public class InsufficientBedsException extends RuntimeException {
    public InsufficientBedsException(String message) {
        super(message);
    }
}

public class ConcurrentBookingException extends RuntimeException {
    public ConcurrentBookingException(String message) {
        super(message);
    }
}

public class DataIntegrityException extends RuntimeException {
    public DataIntegrityException(String message) {
        super(message);
    }
}
```

### Step 3: Implement BedBookingService (2 hours)

- Add `@Transactional(isolation = Isolation.REPEATABLE_READ)` to booking methods
- Add `@Retryable` with exponential backoff configuration
- Add availability validation before decrementing bed count
- Add try-catch for OptimisticLockException with logging
- Add notification service integration (async)

### Step 4: Implement Exception Handlers (30 minutes)

- Add `@ExceptionHandler` for OptimisticLockException
- Add `@ExceptionHandler` for InsufficientBedsException
- Add user-friendly error messages
- Include `retryable` flag in error response

### Step 5: Add Unit Tests (1.5 hours)

- Test concurrent booking simulation with EntityManager
- Test retry logic with mock OptimisticLockException
- Test availability validation
- Test version field increment behavior
- Test booking cancellation
- Test booking update with room change

### Step 6: Add Integration Tests (1.5 hours)

- Test concurrent bookings with real threads (ExecutorService)
- Test 10 concurrent bookings for 3 available beds
- Test OptimisticLockException thrown and retried
- Test final bed count accuracy
- Test performance under load (100 bookings)

### Step 7: Add Performance Tests (30 minutes)

- Benchmark sequential bookings (100 bookings, < 5 seconds)
- Benchmark concurrent bookings (50 concurrent threads)
- Measure OptimisticLockException frequency (< 5%)
- Measure retry success rate (> 95%)

### Step 8: Add Monitoring and Alerts (30 minutes)

- Add Micrometer metrics for booking success/failure rates
- Add metric for OptimisticLockException count
- Add metric for retry attempts
- Configure alerts for high exception rates (> 5%)

### Step 9: Documentation and Code Review (30 minutes)

- Document optimistic locking strategy in service class
- Document when to use optimistic vs pessimistic locking
- Document fallback strategies for high-conflict scenarios
- Document distributed locking considerations
- Code review and approval

## Testing Requirements

### Unit Tests (Race Condition Simulation)

```java
@SpringBootTest
@Transactional
class BedBookingOptimisticLockingTest {

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void concurrentBedBooking_ShouldThrowOptimisticLockException() {
        // Arrange: Create room with 1 bed available
        Room room = new Room();
        room.setRoomNumber(101);
        room.setNumberOfBeds(10);
        room.setNumberOfAvailableBeds(1);
        room.setRoomType(roomTypeRepository.findById(1L).orElseThrow());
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
    void versionField_ShouldAutoIncrementOnUpdate() {
        // Arrange
        Room room = new Room();
        room.setRoomNumber(102);
        room.setNumberOfBeds(10);
        room.setNumberOfAvailableBeds(10);
        room.setRoomType(roomTypeRepository.findById(1L).orElseThrow());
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

    @Test
    void availabilityCheck_ShouldPreventBookingWhenZeroBeds() {
        // Arrange: Create room with 0 beds
        Room room = new Room();
        room.setRoomNumber(103);
        room.setNumberOfBeds(10);
        room.setNumberOfAvailableBeds(0);
        room.setRoomType(roomTypeRepository.findById(1L).orElseThrow());
        room = roomRepository.save(room);

        // Act & Assert: Booking should fail before decrement
        BookBedRequest request = new BookBedRequest();
        request.setRoomId(room.getId());
        request.setPatientId(1L);
        request.setDepartment("Emergency");

        assertThatThrownBy(() -> bedBookingService.bookBed(request))
            .isInstanceOf(InsufficientBedsException.class)
            .hasMessageContaining("No beds available");

        // Assert: Version should not change (no update occurred)
        Room updatedRoom = roomRepository.findById(room.getId()).orElseThrow();
        assertThat(updatedRoom.getVersion()).isEqualTo(0L); // No version increment
    }
}
```

### Integration Tests (Concurrent Thread Execution)

```java
@SpringBootTest
class BedBookingConcurrencyIntegrationTest {

    @Autowired
    private BedBookingService bedBookingService;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private BookBedRepository bookBedRepository;

    @Test
    void concurrentBedBooking_ShouldPreventOverbooking() throws InterruptedException {
        // Arrange: Create room with 3 beds
        Room room = new Room();
        room.setRoomNumber(201);
        room.setNumberOfBeds(10);
        room.setNumberOfAvailableBeds(3);
        room.setRoomType(roomTypeRepository.findById(1L).orElseThrow());
        room = roomRepository.save(room);
        Long roomId = room.getId();

        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch latch = new CountDownLatch(10);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // Act: 10 threads try to book 3 beds simultaneously
        for (int i = 1; i <= 10; i++) {
            final int patientId = i;
            executor.submit(() -> {
                try {
                    BookBedRequest request = new BookBedRequest();
                    request.setRoomId(roomId);
                    request.setPatientId((long) patientId);
                    request.setDepartment("Emergency");

                    bedBookingService.bookBed(request);
                    successCount.incrementAndGet();
                } catch (InsufficientBedsException | ConcurrentBookingException e) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Assert: Only 3 bookings should succeed
        assertThat(successCount.get()).isEqualTo(3);
        assertThat(failureCount.get()).isEqualTo(7);

        // Assert: Available beds should be 0 (not negative!)
        Room updatedRoom = roomRepository.findById(roomId).orElseThrow();
        assertThat(updatedRoom.getNumberOfAvailableBeds()).isEqualTo(0);

        // Assert: Exactly 3 booking records created
        List<BookBed> bookings = bookBedRepository.findByRoomId(roomId);
        assertThat(bookings).hasSize(3);
    }

    @Test
    void concurrentBookingAndCancellation_ShouldMaintainConsistency() throws InterruptedException {
        // Arrange: Create room with 5 beds
        Room room = new Room();
        room.setRoomNumber(202);
        room.setNumberOfBeds(10);
        room.setNumberOfAvailableBeds(5);
        room.setRoomType(roomTypeRepository.findById(1L).orElseThrow());
        room = roomRepository.save(room);
        Long roomId = room.getId();

        ExecutorService executor = Executors.newFixedThreadPool(20);
        CountDownLatch latch = new CountDownLatch(20);

        List<Long> bookingIds = Collections.synchronizedList(new ArrayList<>());

        // Act: 10 threads book beds, 10 threads cancel beds concurrently
        for (int i = 1; i <= 10; i++) {
            final int patientId = i;
            // Booking thread
            executor.submit(() -> {
                try {
                    BookBedRequest request = new BookBedRequest();
                    request.setRoomId(roomId);
                    request.setPatientId((long) patientId);
                    request.setDepartment("Emergency");

                    BookBedResponse response = bedBookingService.bookBed(request);
                    bookingIds.add(response.getBookingId());
                } catch (Exception e) {
                    // May fail due to no beds
                } finally {
                    latch.countDown();
                }
            });

            // Cancellation thread (cancel previously created bookings)
            executor.submit(() -> {
                try {
                    Thread.sleep(50); // Small delay to let some bookings succeed
                    if (!bookingIds.isEmpty()) {
                        Long bookingIdToCancel = bookingIds.remove(0);
                        bedBookingService.cancelBooking(bookingIdToCancel);
                    }
                } catch (Exception e) {
                    // May fail if booking doesn't exist yet
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Assert: Final bed count should be consistent
        Room updatedRoom = roomRepository.findById(roomId).orElseThrow();
        int activeBeds = bookBedRepository.countActiveBookingsByRoomId(roomId);
        int expectedAvailable = 10 - activeBeds; // total beds - active bookings

        assertThat(updatedRoom.getNumberOfAvailableBeds()).isEqualTo(expectedAvailable);
    }
}
```

### Performance Tests

```java
@SpringBootTest
class BedBookingPerformanceTest {

    @Autowired
    private BedBookingService bedBookingService;

    @Autowired
    private RoomRepository roomRepository;

    @Test
    void sequentialBedBookings_ShouldCompleteInReasonableTime() {
        // Arrange: Create room with 100 beds
        Room room = new Room();
        room.setRoomNumber(301);
        room.setNumberOfBeds(100);
        room.setNumberOfAvailableBeds(100);
        room.setRoomType(roomTypeRepository.findById(1L).orElseThrow());
        room = roomRepository.save(room);
        Long roomId = room.getId();

        // Act: Book 100 beds sequentially
        long startTime = System.currentTimeMillis();

        for (int i = 1; i <= 100; i++) {
            BookBedRequest request = new BookBedRequest();
            request.setRoomId(roomId);
            request.setPatientId((long) i);
            request.setDepartment("Emergency");

            bedBookingService.bookBed(request);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        // Assert: Should complete in < 5 seconds
        assertThat(duration).isLessThan(5000);

        // Assert: Final state correct
        Room updatedRoom = roomRepository.findById(roomId).orElseThrow();
        assertThat(updatedRoom.getNumberOfAvailableBeds()).isEqualTo(0);
        assertThat(updatedRoom.getVersion()).isEqualTo(100L); // Version incremented 100 times
    }

    @Test
    void concurrentBedBookings_ShouldMaintainThroughput() throws InterruptedException {
        // Arrange: Create room with 50 beds
        Room room = new Room();
        room.setRoomNumber(302);
        room.setNumberOfBeds(50);
        room.setNumberOfAvailableBeds(50);
        room.setRoomType(roomTypeRepository.findById(1L).orElseThrow());
        room = roomRepository.save(room);
        Long roomId = room.getId();

        ExecutorService executor = Executors.newFixedThreadPool(50);
        CountDownLatch latch = new CountDownLatch(50);

        AtomicInteger successCount = new AtomicInteger(0);

        // Act: 50 threads book 50 beds concurrently
        long startTime = System.currentTimeMillis();

        for (int i = 1; i <= 50; i++) {
            final int patientId = i;
            executor.submit(() -> {
                try {
                    BookBedRequest request = new BookBedRequest();
                    request.setRoomId(roomId);
                    request.setPatientId((long) patientId);
                    request.setDepartment("Emergency");

                    bedBookingService.bookBed(request);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    // May fail due to retry exhaustion
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        // Assert: Most bookings should succeed (allow some retry failures)
        assertThat(successCount.get()).isGreaterThanOrEqualTo(45); // At least 90% success

        // Assert: Should complete in < 10 seconds
        assertThat(duration).isLessThan(10000);

        // Assert: Final bed count consistent
        Room updatedRoom = roomRepository.findById(roomId).orElseThrow();
        assertThat(updatedRoom.getNumberOfAvailableBeds()).isEqualTo(50 - successCount.get());
    }
}
```

### Test Coverage Target
- Unit tests: 100% coverage of optimistic locking behavior
- Integration tests: 100% coverage of concurrent scenarios
- Performance tests: Baseline established (< 5s for 100 sequential, < 10s for 50 concurrent)

## Rollback Plan

### Scenario 1: High OptimisticLockException Rate

**If optimistic locking causes > 10% failure rate:**

1. Check metrics dashboard for OptimisticLockException frequency
2. Analyze retry success rate (should be > 95%)
3. If conflicts too frequent:
   - Consider increasing retry attempts from 3 to 5
   - Consider longer backoff delays (200ms, 400ms, 800ms)
   - Consider pessimistic locking for high-conflict rooms
4. Deploy hotfix with adjusted retry configuration

### Scenario 2: Performance Degradation

**If booking performance degrades significantly:**

1. Check database query performance (EXPLAIN on UPDATE queries)
2. Verify indexes on room table (version, room_number)
3. Check for N+1 query issues (should use JOIN FETCH for room.roomType)
4. If performance unacceptable:
   - Add database index on version column
   - Add caching for room availability (with TTL)
   - Consider read replicas for availability checks

### Scenario 3: User Experience Issues

**If users complain about retry delays:**

1. Measure average retry duration (100ms + 200ms + 400ms = 700ms max)
2. Check user feedback for specific pain points
3. If delays too long:
   - Reduce retry delays (50ms, 100ms, 200ms)
   - Reduce retry attempts to 2
   - Add progress indicator in UI (show "Booking in progress...")

### Scenario 4: Complete Rollback Required

**If optimistic locking cannot be fixed:**

1. Remove `@Retryable` annotation from booking methods
2. Remove `@Version` field from Room entity (revert HMS-DATA-005)
3. Add pessimistic locking as fallback:
   ```java
   @Lock(LockModeType.PESSIMISTIC_WRITE)
   Room findByIdWithLock(Long id);
   ```
4. Accept slower performance but guaranteed consistency
5. Re-evaluate locking strategy

## Definition of Done

- [ ] BedBookingService implemented with optimistic locking
- [ ] @Retryable configured with exponential backoff (100ms, 200ms, 400ms)
- [ ] @Version field in Room entity validated (from HMS-DATA-005)
- [ ] Availability validation added before decrement
- [ ] InsufficientBedsException custom exception created
- [ ] ConcurrentBookingException custom exception created
- [ ] OptimisticLockException handler implemented
- [ ] User-friendly error messages implemented
- [ ] Notification service integration (async)
- [ ] Booking cancellation method implemented
- [ ] Booking update method implemented (room transfer)
- [ ] Unit tests for race conditions written and passing (3 tests)
- [ ] Integration tests for concurrent bookings written and passing (2 tests)
- [ ] Performance tests written and passing (2 tests)
- [ ] Load testing performed (50 concurrent bookings, < 10 failures)
- [ ] Micrometer metrics added (success/failure rates, retry counts)
- [ ] Prometheus alerts configured (OptimisticLockException rate > 5%)
- [ ] Documentation updated with locking strategy
- [ ] Code reviewed and approved
- [ ] Stakeholder demo completed (show race condition prevention)
- [ ] Rollback procedure documented and tested
