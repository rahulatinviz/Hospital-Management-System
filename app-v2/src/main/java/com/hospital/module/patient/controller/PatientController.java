package com.hospital.module.patient.controller;

import com.hospital.module.patient.dto.CreatePatientRequest;
import com.hospital.module.patient.dto.PatientDTO;
import com.hospital.module.patient.dto.PatientSearchCriteria;
import com.hospital.module.patient.dto.UpdatePatientRequest;
import com.hospital.module.patient.service.PatientManagementService;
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

/**
 * REST Controller for Patient Management
 * Implements HMS-CTL-002: Patient Controller REST API
 *
 * Provides endpoints for:
 * - Registering new patients
 * - Updating patient information
 * - Retrieving patient details
 * - Searching patients with filters
 * - Deleting patients (soft delete)
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/patients")
@RequiredArgsConstructor
@Validated
@Tag(name = "Patient Management", description = "APIs for managing patient registration, medical records, and information")
@SecurityRequirement(name = "Bearer Authentication")
public class PatientController {

    private final PatientManagementService patientManagementService;

    /**
     * Get all patients with pagination
     *
     * @param page Page number (0-indexed)
     * @param size Page size
     * @param sortBy Sort field
     * @param sortDir Sort direction (ASC/DESC)
     * @return Paginated list of patients
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE')")
    @Operation(summary = "List all patients", description = "Retrieve a paginated list of all registered patients")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved patients"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<Page<PatientDTO>> getAllPatients(
            @Parameter(description = "Page number (0-indexed)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of items per page") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field") @RequestParam(defaultValue = "id") String sortBy,
            @Parameter(description = "Sort direction") @RequestParam(defaultValue = "ASC") String sortDir) {

        log.debug("GET /api/v1/patients - page: {}, size: {}", page, size);

        Sort.Direction direction = "DESC".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<PatientDTO> patients = patientManagementService.getAllPatients(pageable);

        return ResponseEntity.ok(patients);
    }

    /**
     * Get patient by ID
     *
     * @param id Patient ID
     * @return Patient details
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE')")
    @Operation(summary = "Get patient by ID", description = "Retrieve detailed information about a specific patient")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient found"),
            @ApiResponse(responseCode = "404", description = "Patient not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<PatientDTO> getPatientById(
            @Parameter(description = "Patient ID") @PathVariable Long id) {

        log.debug("GET /api/v1/patients/{}", id);

        PatientDTO patient = patientManagementService.getPatientById(id);

        return ResponseEntity.ok(patient);
    }

    /**
     * Register new patient
     *
     * @param request Patient creation request
     * @param user Authenticated user
     * @return Created patient
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Register new patient", description = "Register a new patient in the hospital system")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Patient registered successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "409", description = "Patient with same email/phone already exists"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<PatientDTO> createPatient(
            @Parameter(description = "Patient registration request") @Valid @RequestBody CreatePatientRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/patients - Registering patient: {}", request.getName());

        PatientDTO createdPatient = patientManagementService.createPatient(request, user.getUsername());

        URI location = URI.create("/api/v1/patients/" + createdPatient.getId());
        return ResponseEntity.created(location).body(createdPatient);
    }

    /**
     * Update existing patient
     *
     * @param id Patient ID
     * @param request Patient update request
     * @param user Authenticated user
     * @return Updated patient
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Update patient", description = "Update existing patient information")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Patient updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "404", description = "Patient not found"),
            @ApiResponse(responseCode = "409", description = "Email/phone conflict"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<PatientDTO> updatePatient(
            @Parameter(description = "Patient ID") @PathVariable Long id,
            @Parameter(description = "Patient update request") @Valid @RequestBody UpdatePatientRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("PUT /api/v1/patients/{} - Updating patient", id);

        request.setId(id);

        PatientDTO updatedPatient = patientManagementService.updatePatient(request, user.getUsername());

        return ResponseEntity.ok(updatedPatient);
    }

    /**
     * Delete patient (soft delete)
     *
     * @param id Patient ID
     * @param user Authenticated user
     * @return No content
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete patient", description = "Soft delete a patient (sets deleted flag)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Patient deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Patient not found"),
            @ApiResponse(responseCode = "400", description = "Patient already deleted"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<Void> deletePatient(
            @Parameter(description = "Patient ID") @PathVariable Long id,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("DELETE /api/v1/patients/{}", id);

        patientManagementService.deletePatient(id, user.getUsername());

        return ResponseEntity.noContent().build();
    }

    /**
     * Search patients with filters
     *
     * @param keyword Search keyword (name, email, phone)
     * @param bloodGroupId Blood group ID filter
     * @param gender Gender filter
     * @param page Page number
     * @param size Page size
     * @param sortBy Sort field
     * @param sortDir Sort direction
     * @return Paginated search results
     */
    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE')")
    @Operation(summary = "Search patients", description = "Search patients with multiple filter criteria")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Search completed successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<Page<PatientDTO>> searchPatients(
            @Parameter(description = "Search keyword") @RequestParam(required = false) String keyword,
            @Parameter(description = "Blood group ID") @RequestParam(required = false) Long bloodGroupId,
            @Parameter(description = "Gender") @RequestParam(required = false) String gender,
            @Parameter(description = "Page number") @RequestParam(defaultValue = "0") Integer page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "20") Integer size,
            @Parameter(description = "Sort field") @RequestParam(defaultValue = "id") String sortBy,
            @Parameter(description = "Sort direction") @RequestParam(defaultValue = "ASC") String sortDir) {

        log.debug("GET /api/v1/patients/search - keyword: {}, bloodGroupId: {}", keyword, bloodGroupId);

        PatientSearchCriteria criteria = PatientSearchCriteria.builder()
                .keyword(keyword)
                .bloodGroupId(bloodGroupId)
                .gender(gender)
                .page(page)
                .size(size)
                .sortBy(sortBy)
                .sortDirection(sortDir)
                .build();

        Page<PatientDTO> results = patientManagementService.searchPatients(criteria);

        return ResponseEntity.ok(results);
    }
}
