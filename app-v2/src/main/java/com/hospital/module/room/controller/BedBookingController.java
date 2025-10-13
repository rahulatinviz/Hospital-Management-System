package com.hospital.module.room.controller;

import com.hospital.module.room.dto.*;
import com.hospital.module.room.service.BedManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * REST Controller for Bed Booking Management
 * Implements HMS-CTL-005: Bed Booking Controller REST API
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/bed-bookings")
@RequiredArgsConstructor
@Validated
@Tag(name = "Bed Booking Management", description = "APIs for managing hospital bed bookings and patient admissions")
@SecurityRequirement(name = "Bearer Authentication")
public class BedBookingController {

    private final BedManagementService bedManagementService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'NURSE', 'DOCTOR')")
    @Operation(summary = "List all bed bookings", description = "Retrieve a paginated list of all bed bookings")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved bookings"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<Page<BookBedDTO>> getAllBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir) {

        log.debug("GET /api/v1/bed-bookings - page: {}, size: {}", page, size);

        Sort.Direction direction = "DESC".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<BookBedDTO> bookings = bedManagementService.getAllBookings(pageable);

        return ResponseEntity.ok(bookings);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'NURSE', 'DOCTOR')")
    @Operation(summary = "Get bed booking by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Booking found"),
            @ApiResponse(responseCode = "404", description = "Booking not found")
    })
    public ResponseEntity<BookBedDTO> getBookingById(@PathVariable Long id) {
        log.debug("GET /api/v1/bed-bookings/{}", id);
        BookBedDTO booking = bedManagementService.getBookingById(id);
        return ResponseEntity.ok(booking);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Book a bed for patient", description = "Create a new bed booking for patient admission")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Bed booked successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "404", description = "Patient or Room not found"),
            @ApiResponse(responseCode = "409", description = "No beds available in selected room")
    })
    public ResponseEntity<BookBedDTO> bookBed(
            @Valid @RequestBody BookBedRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/bed-bookings - Booking bed for patient: {}", request.getPatientId());

        BookBedDTO booking = bedManagementService.bookBed(request, user.getUsername());

        URI location = URI.create("/api/v1/bed-bookings/" + booking.getId());
        return ResponseEntity.created(location).body(booking);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'NURSE')")
    @Operation(summary = "Update bed booking")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Booking updated successfully"),
            @ApiResponse(responseCode = "404", description = "Booking not found")
    })
    public ResponseEntity<BookBedDTO> updateBooking(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBookBedRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("PUT /api/v1/bed-bookings/{}", id);
        request.setId(id);

        BookBedDTO updatedBooking = bedManagementService.updateBooking(request, user.getUsername());

        return ResponseEntity.ok(updatedBooking);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cancel bed booking")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Booking cancelled successfully"),
            @ApiResponse(responseCode = "404", description = "Booking not found")
    })
    public ResponseEntity<Void> cancelBooking(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("DELETE /api/v1/bed-bookings/{}", id);

        bedManagementService.cancelBooking(id, user.getUsername());

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/discharge")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE')")
    @Operation(summary = "Discharge patient", description = "Mark patient as discharged and free the bed")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient discharged successfully"),
            @ApiResponse(responseCode = "404", description = "Booking not found"),
            @ApiResponse(responseCode = "400", description = "Patient already discharged")
    })
    public ResponseEntity<BookBedDTO> dischargePatient(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/bed-bookings/{}/discharge", id);

        BookBedDTO discharged = bedManagementService.dischargePatient(id, user.getUsername());

        return ResponseEntity.ok(discharged);
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'NURSE', 'DOCTOR')")
    @Operation(summary = "Get bookings by patient", description = "Retrieve all bed bookings for a specific patient")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved bookings")
    public ResponseEntity<List<BookBedDTO>> getBookingsByPatient(@PathVariable Long patientId) {
        log.debug("GET /api/v1/bed-bookings/patient/{}", patientId);

        List<BookBedDTO> bookings = bedManagementService.getBookingsByPatient(patientId);

        return ResponseEntity.ok(bookings);
    }

    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'NURSE', 'DOCTOR')")
    @Operation(summary = "Get active bookings", description = "Retrieve all currently active bed bookings")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved active bookings")
    public ResponseEntity<Page<BookBedDTO>> getActiveBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        log.debug("GET /api/v1/bed-bookings/active");

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "startDate"));
        Page<BookBedDTO> activeBookings = bedManagementService.getActiveBookings(pageable);

        return ResponseEntity.ok(activeBookings);
    }

    @PostMapping("/check-availability")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Check bed availability", description = "Check if beds are available for given criteria")
    @ApiResponse(responseCode = "200", description = "Availability check completed")
    public ResponseEntity<List<BedAvailabilityDTO>> checkBedAvailability(
            @Valid @RequestBody BedAvailabilityRequest request) {

        log.debug("POST /api/v1/bed-bookings/check-availability");

        List<BedAvailabilityDTO> availability = bedManagementService.checkBedAvailability(request);

        return ResponseEntity.ok(availability);
    }
}
