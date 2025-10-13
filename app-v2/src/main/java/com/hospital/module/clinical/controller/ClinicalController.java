package com.hospital.module.clinical.controller;

import com.hospital.module.clinical.dto.*;
import com.hospital.module.clinical.service.ClinicalService;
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
 * REST Controller for Clinical/Diagnosis Management
 * Implements HMS-CTL-006: Diagnosis Controller REST API
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/clinical")
@RequiredArgsConstructor
@Validated
@Tag(name = "Clinical Management", description = "APIs for managing diseases, diagnoses, and medical records")
@SecurityRequirement(name = "Bearer Authentication")
public class ClinicalController {

    private final ClinicalService clinicalService;

    // ========== DISEASE MANAGEMENT ==========

    @GetMapping("/diseases")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE')")
    @Operation(summary = "List all diseases", description = "Retrieve a paginated list of all diseases")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved diseases")
    public ResponseEntity<Page<DiseaseDTO>> getAllDiseases(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.debug("GET /api/v1/clinical/diseases - page: {}, size: {}", page, size);

        Sort.Direction direction = "DESC".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<DiseaseDTO> diseases = clinicalService.getAllDiseases(pageable);

        return ResponseEntity.ok(diseases);
    }

    @GetMapping("/diseases/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE')")
    @Operation(summary = "Get disease by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Disease found"),
            @ApiResponse(responseCode = "404", description = "Disease not found")
    })
    public ResponseEntity<DiseaseDTO> getDiseaseById(@PathVariable Long id) {
        log.debug("GET /api/v1/clinical/diseases/{}", id);
        DiseaseDTO disease = clinicalService.getDiseaseById(id);
        return ResponseEntity.ok(disease);
    }

    @PostMapping("/diseases")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create new disease entry")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Disease created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "409", description = "Disease already exists")
    })
    public ResponseEntity<DiseaseDTO> createDisease(
            @Valid @RequestBody CreateDiseaseRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/clinical/diseases - Creating disease: {}", request.getDiseaseName());

        DiseaseDTO createdDisease = clinicalService.createDisease(request, user.getUsername());

        URI location = URI.create("/api/v1/clinical/diseases/" + createdDisease.getId());
        return ResponseEntity.created(location).body(createdDisease);
    }

    @PutMapping("/diseases/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update disease")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Disease updated successfully"),
            @ApiResponse(responseCode = "404", description = "Disease not found")
    })
    public ResponseEntity<DiseaseDTO> updateDisease(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDiseaseRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("PUT /api/v1/clinical/diseases/{}", id);
        request.setId(id);

        DiseaseDTO updatedDisease = clinicalService.updateDisease(request, user.getUsername());

        return ResponseEntity.ok(updatedDisease);
    }

    @DeleteMapping("/diseases/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete disease")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Disease deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Disease not found")
    })
    public ResponseEntity<Void> deleteDisease(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("DELETE /api/v1/clinical/diseases/{}", id);

        clinicalService.deleteDisease(id, user.getUsername());

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/diseases/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE')")
    @Operation(summary = "Search diseases by name or description")
    @ApiResponse(responseCode = "200", description = "Search completed successfully")
    public ResponseEntity<Page<DiseaseDTO>> searchDiseases(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        log.debug("GET /api/v1/clinical/diseases/search - keyword: {}", keyword);

        Pageable pageable = PageRequest.of(page, size);
        Page<DiseaseDTO> results = clinicalService.searchDiseases(keyword, pageable);

        return ResponseEntity.ok(results);
    }

    // ========== MEDICAL RECORDS / DIAGNOSES ==========

    @PostMapping("/patients/{patientId}/diagnose")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Diagnose patient", description = "Associate a disease/diagnosis with a patient")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Diagnosis recorded successfully"),
            @ApiResponse(responseCode = "404", description = "Patient or Disease not found")
    })
    public ResponseEntity<Void> diagnosePatient(
            @PathVariable Long patientId,
            @RequestParam Long diseaseId,
            @RequestParam(required = false) String notes,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/clinical/patients/{}/diagnose - diseaseId: {}", patientId, diseaseId);

        clinicalService.diagnosePatient(patientId, diseaseId, notes, user.getUsername());

        return ResponseEntity.created(URI.create("/api/v1/clinical/patients/" + patientId + "/diagnoses")).build();
    }

    @PutMapping("/medical-records/{recordId}")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Update medical record")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Medical record updated successfully"),
            @ApiResponse(responseCode = "404", description = "Medical record not found")
    })
    public ResponseEntity<Void> updateMedicalRecord(
            @PathVariable Long recordId,
            @Valid @RequestBody UpdateMedicalRecordRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("PUT /api/v1/clinical/medical-records/{}", recordId);

        clinicalService.updateMedicalRecord(recordId, request, user.getUsername());

        return ResponseEntity.ok().build();
    }

    @PostMapping("/doctor-operations")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Record doctor operation", description = "Record an operation performed by a doctor")
    @ApiResponse(responseCode = "201", description = "Operation recorded successfully")
    public ResponseEntity<Void> recordDoctorOperation(
            @Valid @RequestBody DoctorOperationRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/clinical/doctor-operations - patientId: {}, doctorId: {}",
                request.getPatientId(), request.getDoctorId());

        clinicalService.recordDoctorOperation(request, user.getUsername());

        return ResponseEntity.created(URI.create("/api/v1/clinical/doctor-operations")).build();
    }
}
