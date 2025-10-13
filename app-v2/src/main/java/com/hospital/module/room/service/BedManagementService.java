package com.hospital.module.room.service;

import com.hospital.common.exception.BedNotAvailableException;
import com.hospital.common.exception.BusinessRuleViolationException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.common.util.AuditLogger;
import com.hospital.module.patient.entity.Patient;
import com.hospital.module.patient.repository.PatientRepository;
import com.hospital.module.room.dto.BedAvailabilityDTO;
import com.hospital.module.room.dto.BedAvailabilityRequest;
import com.hospital.module.room.dto.BookBedDTO;
import com.hospital.module.room.dto.BookBedRequest;
import com.hospital.module.room.dto.UpdateBookBedRequest;
import com.hospital.module.room.entity.BookBed;
import com.hospital.module.room.entity.Room;
import com.hospital.module.room.mapper.BookBedMapper;
import com.hospital.module.room.repository.BookBedRepository;
import com.hospital.module.room.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for Bed Management
 * Implements HMS-SVC-018 through HMS-SVC-020, HMS-SVC-030
 *
 * Migrated from legacy ReceptionListener.java methods:
 * - bookBed() -> bookBed()
 * - updateBookBed() -> updateBooking()
 * - getAllAvailableBed() -> getAvailableBeds()
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class BedManagementService {

    private final BookBedRepository bookBedRepository;
    private final RoomRepository roomRepository;
    private final PatientRepository patientRepository;
    private final BookBedMapper bookBedMapper;
    private final AuditLogger auditLogger;

    // ========== HMS-SVC-018: BED MANAGEMENT SERVICE FOUNDATION ==========
    // Service foundation with dependency injection established above

    // ========== HMS-SVC-019: BED BOOKING OPERATION ==========

    /**
     * Book a bed for a patient with concurrency control
     * Migrates from: ReceptionListener.bookBed()
     *
     * CRITICAL: Uses pessimistic locking to prevent race conditions
     * HMS-SVC-030: Bed Booking Concurrency Control
     *
     * @param request Bed booking request
     * @param bookedBy Username of the user booking the bed
     * @return Bed booking DTO
     */
    public BookBedDTO bookBed(BookBedRequest request, String bookedBy) {
        log.debug("Booking bed for Patient ID: {}, Room ID: {}", request.getPatientId(), request.getRoomId());

        // Find room with pessimistic write lock (prevents concurrent modifications)
        Room room = roomRepository.findByIdForUpdate(request.getRoomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room", "id", request.getRoomId()));

        // Validate room capacity and bed availability
        if (!room.hasBedAvailable()) {
            log.warn("No beds available in Room ID: {}. Available: {}, Total: {}",
                    room.getId(), room.getNumberOfAvailableBeds(), room.getNumberOfBeds());
            throw new BedNotAvailableException(
                    "No beds available in room " + room.getRoomNumber() +
                    ". Available: " + room.getNumberOfAvailableBeds()
            );
        }

        // Get patient
        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", request.getPatientId()));

        // Check if patient already has an active booking
        List<BookBed> activeBookings = bookBedRepository.findActiveBookingsForPatient(request.getPatientId());
        if (!activeBookings.isEmpty()) {
            log.warn("Patient ID: {} already has active bed booking(s)", request.getPatientId());
            throw new BusinessRuleViolationException(
                    "Patient already has an active bed booking in room " +
                    activeBookings.get(0).getRoom().getRoomNumber()
            );
        }

        // Atomic bed allocation (within locked transaction)
        room.allocateBed(); // This decrements numberOfAvailableBeds
        roomRepository.save(room);

        // Create BookBed record
        BookBed bookBed = bookBedMapper.toEntity(request);
        bookBed.setRoom(room);
        bookBed.setPatient(patient);

        BookBed savedBooking = bookBedRepository.save(bookBed);

        log.info("Bed booked successfully. Room: {}, Patient: {}, Remaining beds: {}",
                room.getRoomNumber(), patient.getId(), room.getNumberOfAvailableBeds());

        // Audit log
        auditLogger.logBedBooked(savedBooking.getId(), patient.getId(), bookedBy);

        // Convert to DTO and return
        return bookBedMapper.toDTO(savedBooking);
    }

    /**
     * Update existing bed booking
     * Migrates from: ReceptionListener.updateBookBed()
     *
     * @param request Update booking request
     * @param updatedBy Username of the user updating the booking
     * @return Updated booking DTO
     */
    public BookBedDTO updateBooking(UpdateBookBedRequest request, String updatedBy) {
        log.debug("Updating bed booking with ID: {}", request.getId());

        // Find existing booking
        BookBed booking = bookBedRepository.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("BookBed", "id", request.getId()));

        Room oldRoom = booking.getRoom();
        Room newRoom = oldRoom;

        // If room is being changed, handle bed reallocation
        if (!booking.getRoom().getId().equals(request.getRoomId())) {
            // Find new room with lock
            newRoom = roomRepository.findByIdForUpdate(request.getRoomId())
                    .orElseThrow(() -> new ResourceNotFoundException("Room", "id", request.getRoomId()));

            // Validate new room has availability
            if (!newRoom.hasBedAvailable()) {
                throw new BedNotAvailableException("No beds available in new room " + newRoom.getRoomNumber());
            }

            // Release bed in old room
            oldRoom.releaseBed();
            roomRepository.save(oldRoom);

            // Allocate bed in new room
            newRoom.allocateBed();
            roomRepository.save(newRoom);

            booking.setRoom(newRoom);
        }

        // If patient is being changed
        if (!booking.getPatient().getId().equals(request.getPatientId())) {
            Patient newPatient = patientRepository.findById(request.getPatientId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", request.getPatientId()));
            booking.setPatient(newPatient);
        }

        // Update other fields
        booking.setDepartment(request.getDepartment());
        booking.setDatePlaced(request.getDatePlaced());
        booking.setStatus(request.getStatus());

        // Save booking
        BookBed updatedBooking = bookBedRepository.save(booking);

        log.info("Bed booking updated successfully with ID: {}", updatedBooking.getId());

        // Audit log
        auditLogger.logBedBookingUpdated(updatedBy, updatedBooking.getId(), "Booking details updated");

        return bookBedMapper.toDTO(updatedBooking);
    }

    /**
     * Cancel/delete bed booking
     *
     * @param bookingId Booking ID
     * @param deletedBy Username of the user canceling the booking
     */
    public void cancelBooking(Long bookingId, String deletedBy) {
        log.debug("Canceling bed booking with ID: {}", bookingId);

        // Find existing booking
        BookBed booking = bookBedRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BookBed", "id", bookingId));

        // Release bed if booking is active
        if (Boolean.TRUE.equals(booking.getStatus())) {
            Room room = roomRepository.findByIdForUpdate(booking.getRoom().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Room", "id", booking.getRoom().getId()));

            room.releaseBed();
            roomRepository.save(room);
        }

        // Soft delete booking
        booking.setDeleted(true);
        booking.setStatus(false);
        bookBedRepository.save(booking);

        log.info("Bed booking canceled successfully with ID: {}", bookingId);

        // Audit log
        auditLogger.logBedBookingDeleted(deletedBy, bookingId);
    }

    /**
     * Get booking by ID
     *
     * @param bookingId Booking ID
     * @return Booking DTO
     */
    @Transactional(readOnly = true)
    public BookBedDTO getBookingById(Long bookingId) {
        log.debug("Getting bed booking by ID: {}", bookingId);

        BookBed booking = bookBedRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BookBed", "id", bookingId));

        return bookBedMapper.toDTO(booking);
    }

    /**
     * Get all bookings (paginated)
     *
     * @param pageable Pagination parameters
     * @return Page of bookings
     */
    @Transactional(readOnly = true)
    public Page<BookBedDTO> getAllBookings(Pageable pageable) {
        log.debug("Getting all bed bookings with pagination");

        Page<BookBed> bookingsPage = bookBedRepository.findAllByDeletedFalse(pageable);

        return bookingsPage.map(bookBedMapper::toDTO);
    }

    /**
     * Get active bookings
     *
     * @param pageable Pagination parameters
     * @return Page of active bookings
     */
    @Transactional(readOnly = true)
    public Page<BookBedDTO> getActiveBookings(Pageable pageable) {
        log.debug("Getting active bed bookings");

        Page<BookBed> bookingsPage = bookBedRepository.findByStatusAndDeletedFalse(true, pageable);

        return bookingsPage.map(bookBedMapper::toDTO);
    }

    /**
     * Get bookings for a patient
     *
     * @param patientId Patient ID
     * @return List of bookings
     */
    @Transactional(readOnly = true)
    public List<BookBedDTO> getPatientBookings(Long patientId) {
        log.debug("Getting bed bookings for patient ID: {}", patientId);

        List<BookBed> bookings = bookBedRepository.findByPatientIdAndDeletedFalse(patientId);

        return bookings.stream()
                .map(bookBedMapper::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get bookings for a room
     *
     * @param roomId Room ID
     * @return List of bookings
     */
    @Transactional(readOnly = true)
    public List<BookBedDTO> getRoomBookings(Long roomId) {
        log.debug("Getting bed bookings for room ID: {}", roomId);

        List<BookBed> bookings = bookBedRepository.findByRoomIdAndDeletedFalse(roomId);

        return bookings.stream()
                .map(bookBedMapper::toDTO)
                .collect(Collectors.toList());
    }

    // ========== HMS-SVC-020: BED AVAILABILITY CHECK ==========

    /**
     * Check bed availability for a specific room
     * Migrates from: ReceptionListener.getAllAvailableBed()
     *
     * @param roomId Room ID
     * @return Bed availability DTO
     */
    @Transactional(readOnly = true)
    public BedAvailabilityDTO checkBedAvailability(Long roomId) {
        log.debug("Checking bed availability for room ID: {}", roomId);

        Room room = roomRepository.findByIdAndDeletedFalse(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room", "id", roomId));

        BedAvailabilityDTO availability = bookBedMapper.toAvailabilityDTO(room);

        // Get active bookings count
        List<BookBed> activeBookings = bookBedRepository.findActiveBookingsForRoom(roomId);
        availability.setActiveBookings(activeBookings.size());

        return availability;
    }

    /**
     * Get all available beds
     * Migrates from: ReceptionListener.getAllAvailableBed()
     *
     * @param pageable Pagination parameters
     * @return Page of available beds
     */
    @Transactional(readOnly = true)
    public Page<BedAvailabilityDTO> getAvailableBeds(Pageable pageable) {
        log.debug("Getting all available beds");

        Page<Room> availableRoomsPage = roomRepository.findAllAvailableRooms(pageable);

        return availableRoomsPage.map(room -> {
            BedAvailabilityDTO availability = bookBedMapper.toAvailabilityDTO(room);
            List<BookBed> activeBookings = bookBedRepository.findActiveBookingsForRoom(room.getId());
            availability.setActiveBookings(activeBookings.size());
            return availability;
        });
    }

    /**
     * Get available beds on a specific date
     *
     * @param date Check date
     * @param pageable Pagination parameters
     * @return Page of available beds
     */
    @Transactional(readOnly = true)
    public Page<BedAvailabilityDTO> getAvailableBeds(LocalDate date, Pageable pageable) {
        log.debug("Getting available beds for date: {}", date);

        // For simplicity, using current availability
        // In a more complex system, this would check historical/future bookings
        return getAvailableBeds(pageable);
    }

    /**
     * Check bed availability with filters
     *
     * @param request Availability check request
     * @return List of available beds matching criteria
     */
    @Transactional(readOnly = true)
    public List<BedAvailabilityDTO> checkBedAvailability(BedAvailabilityRequest request) {
        log.debug("Checking bed availability with filters: {}", request);

        List<Room> availableRooms;

        if (request.getRoomId() != null) {
            // Check specific room
            Room room = roomRepository.findByIdAndDeletedFalse(request.getRoomId())
                    .orElseThrow(() -> new ResourceNotFoundException("Room", "id", request.getRoomId()));
            availableRooms = List.of(room);
        } else {
            // Get all available rooms
            availableRooms = roomRepository.findAllAvailableRooms();
        }

        return availableRooms.stream()
                .map(room -> {
                    BedAvailabilityDTO availability = bookBedMapper.toAvailabilityDTO(room);
                    List<BookBed> activeBookings = bookBedRepository.findActiveBookingsForRoom(room.getId());
                    availability.setActiveBookings(activeBookings.size());
                    return availability;
                })
                .collect(Collectors.toList());
    }

    /**
     * Get bed statistics
     *
     * @return Statistics DTO with bed occupancy information
     */
    @Transactional(readOnly = true)
    public BedStatisticsDTO getBedStatistics() {
        log.debug("Getting bed statistics");

        Long totalBeds = roomRepository.getTotalBedCount();
        Long availableBeds = roomRepository.getAvailableBedCount();
        Long occupiedBeds = roomRepository.getOccupiedBedCount();
        long activeBookings = bookBedRepository.countActiveBookings();

        double occupancyRate = totalBeds > 0 ? (occupiedBeds * 100.0) / totalBeds : 0.0;

        return BedStatisticsDTO.builder()
                .totalBeds(totalBeds != null ? totalBeds.intValue() : 0)
                .availableBeds(availableBeds != null ? availableBeds.intValue() : 0)
                .occupiedBeds(occupiedBeds != null ? occupiedBeds.intValue() : 0)
                .activeBookings((int) activeBookings)
                .occupancyRate(occupancyRate)
                .build();
    }

    /**
     * Inner class for bed statistics
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class BedStatisticsDTO {
        private Integer totalBeds;
        private Integer availableBeds;
        private Integer occupiedBeds;
        private Integer activeBookings;
        private Double occupancyRate;
    }

    // ========== CONTROLLER SUPPORT METHODS ==========

    /**
     * Discharge patient (controller method)
     */
    public BookBedDTO dischargePatient(Long bookingId, String dischargedBy) {
        log.debug("Discharging patient with booking ID: {}", bookingId);

        // Find existing booking
        BookBed booking = bookBedRepository.findByIdAndDeletedFalse(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BookBed", "id", bookingId));

        // Check if already discharged
        if (Boolean.FALSE.equals(booking.getStatus())) {
            throw new BusinessRuleViolationException("Patient already discharged");
        }

        // Release bed
        Room room = roomRepository.findByIdForUpdate(booking.getRoom().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Room", "id", booking.getRoom().getId()));

        room.releaseBed();
        roomRepository.save(room);

        // Update booking status
        booking.setStatus(false);
        BookBed updatedBooking = bookBedRepository.save(booking);

        log.info("Patient discharged successfully. Booking ID: {}, Room: {}",
                bookingId, room.getRoomNumber());

        // Audit log
        auditLogger.logAuditEvent(dischargedBy, "DISCHARGE_PATIENT",
                "Discharged patient from booking ID: " + bookingId);

        return bookBedMapper.toDTO(updatedBooking);
    }

    /**
     * Get bookings by patient (controller method)
     */
    @Transactional(readOnly = true)
    public List<BookBedDTO> getBookingsByPatient(Long patientId) {
        log.debug("Getting bookings for patient ID: {}", patientId);
        return getPatientBookings(patientId);
    }
}
