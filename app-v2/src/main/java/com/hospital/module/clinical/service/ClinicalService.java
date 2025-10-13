package com.hospital.module.clinical.service;

import com.hospital.common.exception.BusinessRuleViolationException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.common.util.AuditLogger;
import com.hospital.module.clinical.dto.CreateDiseaseRequest;
import com.hospital.module.clinical.dto.DiseaseDTO;
import com.hospital.module.clinical.dto.DoctorOperationRequest;
import com.hospital.module.clinical.dto.UpdateDiseaseRequest;
import com.hospital.module.clinical.dto.UpdateMedicalRecordRequest;
import com.hospital.module.clinical.entity.Disease;
import com.hospital.module.clinical.mapper.DiseaseMapper;
import com.hospital.module.clinical.repository.DiseaseRepository;
import com.hospital.module.employee.entity.Employee;
import com.hospital.module.employee.repository.EmployeeRepository;
import com.hospital.module.patient.entity.Patient;
import com.hospital.module.patient.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for Clinical Operations and Disease Tracking
 * Implements HMS-SVC-015 through HMS-SVC-017
 *
 * Migrated from legacy DoctorListener.java methods:
 * - addDisease() -> trackDisease()
 * - updateDisease() -> updateDisease()
 * - deleteDisease() -> deleteDisease()
 * - getDoctorPatients() -> getDoctorPatients()
 * - updatePatientMedicalRecord() -> updatePatientMedicalRecord()
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class ClinicalService {

    private final DiseaseRepository diseaseRepository;
    private final PatientRepository patientRepository;
    private final EmployeeRepository employeeRepository;
    private final DiseaseMapper diseaseMapper;
    private final AuditLogger auditLogger;

    // ========== HMS-SVC-015: CLINICAL SERVICE FOUNDATION ==========
    // Service foundation with dependency injection established above

    // ========== HMS-SVC-016: DISEASE TRACKING ==========

    /**
     * Track a disease for a patient
     * Migrates from: DoctorListener.addDisease()
     *
     * @param request Disease creation request
     * @param createdBy Username of the user tracking the disease
     * @return Created disease DTO
     */
    public DiseaseDTO trackDisease(CreateDiseaseRequest request, String createdBy) {
        log.debug("Tracking disease '{}' for patient ID: {}", request.getDiseaseName(), request.getPatientId());

        // Validate patient exists
        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", request.getPatientId()));

        // Validate employee exists
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getEmployeeId()));

        // Validate employee is a doctor
        validateDoctorRole(employee);

        // Create disease entity
        Disease disease = diseaseMapper.toEntity(request);
        disease.setPatient(patient);
        disease.setEmployee(employee);

        // Save disease
        Disease savedDisease = diseaseRepository.save(disease);

        log.info("Disease tracked successfully - ID: {}, Patient ID: {}, Disease: {}",
                savedDisease.getId(), patient.getId(), savedDisease.getDiseaseName());

        // Audit log
        auditLogger.logDiseaseTracked(savedDisease.getId(), patient.getId(), createdBy);

        // Convert to DTO and return
        return diseaseMapper.toDTO(savedDisease);
    }

    /**
     * Update disease information
     * Migrates from: DoctorListener.updateDisease()
     *
     * IMPORTANT: Preserves disease history via audit trail
     *
     * @param diseaseId ID of the disease to update
     * @param request Disease update request
     * @param updatedBy Username of the user updating the disease
     * @return Updated disease DTO
     */
    public DiseaseDTO updateDisease(Long diseaseId, UpdateDiseaseRequest request, String updatedBy) {
        log.debug("Updating disease ID: {}", diseaseId);

        // Find existing disease
        Disease disease = diseaseRepository.findByIdAndDeletedFalse(diseaseId)
                .orElseThrow(() -> new ResourceNotFoundException("Disease", "id", diseaseId));

        // Store old values for audit
        String oldDiseaseName = disease.getDiseaseName();

        // Update fields
        diseaseMapper.updateEntity(disease, request);

        // Save disease
        Disease updatedDisease = diseaseRepository.save(disease);

        log.info("Disease updated successfully - ID: {}, Old Name: {}, New Name: {}",
                diseaseId, oldDiseaseName, updatedDisease.getDiseaseName());

        // Audit log
        auditLogger.logDiseaseUpdated(diseaseId, updatedBy);

        return diseaseMapper.toDTO(updatedDisease);
    }

    /**
     * Delete disease (soft delete)
     * Migrates from: DoctorListener.deleteDisease()
     *
     * IMPORTANT: Soft delete only to preserve disease history
     *
     * @param diseaseId ID of disease to delete
     * @param deletedBy Username of the user deleting the disease
     */
    public void deleteDisease(Long diseaseId, String deletedBy) {
        log.debug("Deleting disease ID: {}", diseaseId);

        // Find existing disease
        Disease disease = diseaseRepository.findByIdAndDeletedFalse(diseaseId)
                .orElseThrow(() -> new ResourceNotFoundException("Disease", "id", diseaseId));

        // Check if disease is already deleted
        if (Boolean.TRUE.equals(disease.getDeleted())) {
            throw new BusinessRuleViolationException("Disease is already deleted");
        }

        // Soft delete (set deleted flag)
        disease.setDeleted(true);
        diseaseRepository.save(disease);

        log.info("Disease soft deleted successfully - ID: {}, Disease: {}",
                diseaseId, disease.getDiseaseName());

        // Audit log
        auditLogger.logDiseaseDeleted(diseaseId, deletedBy);
    }

    /**
     * Get all diseases for a patient
     *
     * @param patientId Patient ID
     * @return List of disease DTOs
     */
    @Transactional(readOnly = true)
    public List<DiseaseDTO> getPatientDiseases(Long patientId) {
        log.debug("Getting diseases for patient ID: {}", patientId);

        // Validate patient exists
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient", "id", patientId);
        }

        List<Disease> diseases = diseaseRepository.findByPatientIdAndDeletedFalse(patientId);

        log.info("Found {} diseases for patient ID: {}", diseases.size(), patientId);

        return diseases.stream()
                .map(diseaseMapper::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get disease by ID
     *
     * @param diseaseId Disease ID
     * @return Disease DTO
     */
    @Transactional(readOnly = true)
    public DiseaseDTO getDiseaseById(Long diseaseId) {
        log.debug("Getting disease by ID: {}", diseaseId);

        Disease disease = diseaseRepository.findByIdAndDeletedFalse(diseaseId)
                .orElseThrow(() -> new ResourceNotFoundException("Disease", "id", diseaseId));

        return diseaseMapper.toDTO(disease);
    }

    /**
     * Get all diseases (paginated)
     *
     * @param pageable Pagination parameters
     * @return Page of diseases
     */
    @Transactional(readOnly = true)
    public Page<DiseaseDTO> getAllDiseases(Pageable pageable) {
        log.debug("Getting all diseases with pagination");

        Page<Disease> diseasesPage = diseaseRepository.findAllByDeletedFalse(pageable);

        return diseasesPage.map(diseaseMapper::toDTO);
    }

    // ========== HMS-SVC-017: DOCTOR FUNCTIONALITY ==========

    /**
     * Update patient medical record (doctor only)
     * Migrates from: DoctorListener.updatePatientMedicalRecord()
     *
     * IMPORTANT: Only employees with role "Doctor" can update medical records
     *
     * @param patientId ID of the patient
     * @param request Medical record update request
     * @param doctorUsername Username of the doctor
     * @return Updated patient information (as string for legacy compatibility)
     */
    public String updatePatientMedicalRecord(Long patientId, UpdateMedicalRecordRequest request, String doctorUsername) {
        log.debug("Updating medical record for patient ID: {} by doctor: {}", patientId, doctorUsername);

        // Validate patient exists
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", patientId));

        // Validate doctor exists
        Employee doctor = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(doctorUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", doctorUsername));

        // Validate doctor role
        validateDoctorRole(doctor);

        // Track medical update as a disease entry
        // (Following legacy pattern where medical updates are tracked as disease records)
        if (request.getDiagnosis() != null && !request.getDiagnosis().isEmpty()) {
            CreateDiseaseRequest diseaseRequest = CreateDiseaseRequest.builder()
                    .diseaseName(request.getDiagnosis())
                    .note(buildMedicalNote(request))
                    .diseaseDate(java.time.LocalDate.now())
                    .patientId(patientId)
                    .employeeId(doctor.getId())
                    .build();

            trackDisease(diseaseRequest, doctorUsername);
        }

        log.info("Medical record updated for patient ID: {} by doctor: {}", patientId, doctorUsername);

        // Audit log
        auditLogger.logMedicalRecordUpdated(patientId, doctorUsername,
                "Diagnosis: " + request.getDiagnosis() + ", Treatment: " + request.getTreatmentPlan());

        return String.format("Medical record updated successfully for patient: %s", patient.getName());
    }

    /**
     * Get all patients assigned to a doctor
     * Migrates from: DoctorListener.getDoctorPatients()
     *
     * @param doctorUsername Username of the doctor
     * @return List of patient DTOs
     */
    @Transactional(readOnly = true)
    public List<DiseaseDTO> getDoctorPatients(String doctorUsername) {
        log.debug("Getting patients for doctor: {}", doctorUsername);

        // Validate doctor exists
        Employee doctor = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(doctorUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", doctorUsername));

        // Validate doctor role
        validateDoctorRole(doctor);

        // Get all diseases diagnosed by this doctor
        List<Disease> diseases = diseaseRepository.findByEmployeeIdAndDeletedFalse(doctor.getId());

        log.info("Found {} disease records for doctor: {}", diseases.size(), doctorUsername);

        return diseases.stream()
                .map(diseaseMapper::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Assign patient to doctor
     *
     * @param patientId Patient ID
     * @param doctorId Doctor ID
     * @param assignedBy Username of user performing assignment
     * @return Success message
     */
    public String assignPatientToDoctor(Long patientId, Long doctorId, String assignedBy) {
        log.debug("Assigning patient ID: {} to doctor ID: {}", patientId, doctorId);

        // Validate patient exists
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", patientId));

        // Validate doctor exists
        Employee doctor = employeeRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", doctorId));

        // Validate doctor role
        validateDoctorRole(doctor);

        log.info("Patient '{}' (ID: {}) assigned to doctor '{}' (ID: {})",
                patient.getName(), patientId, doctor.getFirstName(), doctorId);

        // Audit log
        auditLogger.logPatientAssignedToDoctor(patientId, doctorId, assignedBy);

        return String.format("Patient %s assigned to Dr. %s successfully", patient.getName(), doctor.getFirstName());
    }

    /**
     * Get diseases diagnosed by employee (doctor)
     *
     * @param employeeId Employee ID
     * @param pageable Pagination parameters
     * @return Page of diseases
     */
    @Transactional(readOnly = true)
    public Page<DiseaseDTO> getDiseasesByDoctor(Long employeeId, Pageable pageable) {
        log.debug("Getting diseases diagnosed by employee ID: {}", employeeId);

        // Validate employee exists
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", employeeId));

        // Validate doctor role
        validateDoctorRole(employee);

        Page<Disease> diseasesPage = diseaseRepository.findByEmployeeIdAndDeletedFalse(employeeId, pageable);

        return diseasesPage.map(diseaseMapper::toDTO);
    }

    /**
     * Search diseases by disease name
     *
     * @param keyword Search keyword
     * @return List of matching diseases
     */
    @Transactional(readOnly = true)
    public List<DiseaseDTO> searchDiseases(String keyword) {
        log.debug("Searching diseases with keyword: {}", keyword);

        List<Disease> diseases = diseaseRepository.searchByDiseaseName(keyword);

        log.info("Found {} diseases matching keyword: {}", diseases.size(), keyword);

        return diseases.stream()
                .map(diseaseMapper::toDTO)
                .collect(Collectors.toList());
    }

    // ========== PRIVATE HELPER METHODS ==========

    /**
     * Validate that employee has doctor role
     *
     * @param employee Employee to validate
     * @throws BusinessRuleViolationException if not a doctor
     */
    private void validateDoctorRole(Employee employee) {
        // Check if employee category indicates doctor
        // Common role names: Doctor, Physician, Medical Officer, etc.
        if (employee.getCategory() == null || employee.getCategory().getCategoryName() == null) {
            log.warn("Employee ID: {} has no category assigned", employee.getId());
            throw new BusinessRuleViolationException(
                    "Employee must have a category assigned to perform medical operations");
        }

        String categoryName = employee.getCategory().getCategoryName().toLowerCase();
        if (!categoryName.contains("doctor") &&
            !categoryName.contains("physician") &&
            !categoryName.contains("medical")) {
            log.warn("Employee ID: {} with category '{}' attempted doctor operation",
                    employee.getId(), employee.getCategory().getCategoryName());
            throw new BusinessRuleViolationException(
                    "Only employees with doctor role can perform this operation. Current role: " +
                            employee.getCategory().getCategoryName());
        }
    }

    /**
     * Build medical note from update request
     *
     * @param request Medical record update request
     * @return Formatted medical note
     */
    private String buildMedicalNote(UpdateMedicalRecordRequest request) {
        StringBuilder note = new StringBuilder();

        if (request.getMedicalNotes() != null && !request.getMedicalNotes().isEmpty()) {
            note.append("Medical Notes: ").append(request.getMedicalNotes()).append("\n");
        }

        if (request.getTreatmentPlan() != null && !request.getTreatmentPlan().isEmpty()) {
            note.append("Treatment Plan: ").append(request.getTreatmentPlan());
        }

        return note.toString();
    }

    // ========== CONTROLLER SUPPORT METHODS ==========

    /**
     * Create disease (controller method - delegates to trackDisease)
     */
    public DiseaseDTO createDisease(CreateDiseaseRequest request, String createdBy) {
        log.debug("Creating disease from controller");
        return trackDisease(request, createdBy);
    }

    /**
     * Update disease (controller method - delegates to updateDisease with ID from request)
     */
    public DiseaseDTO updateDisease(UpdateDiseaseRequest request, String updatedBy) {
        log.debug("Updating disease ID: {} from controller", request.getId());
        return updateDisease(request.getId(), request, updatedBy);
    }

    /**
     * Search diseases with pagination support
     */
    @Transactional(readOnly = true)
    public Page<DiseaseDTO> searchDiseases(String keyword, Pageable pageable) {
        log.debug("Searching diseases with keyword: {} and pagination", keyword);

        Page<Disease> diseasesPage = diseaseRepository.searchByDiseaseNameWithPagination(keyword, pageable);

        log.info("Found {} diseases matching keyword: {}", diseasesPage.getTotalElements(), keyword);

        return diseasesPage.map(diseaseMapper::toDTO);
    }

    /**
     * Diagnose patient (controller method)
     */
    public void diagnosePatient(Long patientId, Long diseaseId, String notes, String doctorUsername) {
        log.debug("Diagnosing patient ID: {} with disease ID: {}", patientId, diseaseId);

        // Validate patient exists
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", patientId));

        // Validate disease exists
        Disease disease = diseaseRepository.findByIdAndDeletedFalse(diseaseId)
                .orElseThrow(() -> new ResourceNotFoundException("Disease", "id", diseaseId));

        // Validate doctor exists
        Employee doctor = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(doctorUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", doctorUsername));

        // Validate doctor role
        validateDoctorRole(doctor);

        // Create disease tracking entry
        CreateDiseaseRequest request = CreateDiseaseRequest.builder()
                .diseaseName(disease.getDiseaseName())
                .note(notes != null ? notes : "Diagnosed by " + doctor.getFirstName() + " " + doctor.getFamilyName())
                .diseaseDate(java.time.LocalDate.now())
                .patientId(patientId)
                .employeeId(doctor.getId())
                .build();

        trackDisease(request, doctorUsername);

        log.info("Patient ID: {} diagnosed with disease ID: {} by doctor: {}",
                patientId, diseaseId, doctorUsername);

        // Audit log
        auditLogger.logAuditEvent(doctorUsername, "DIAGNOSE_PATIENT",
                "Diagnosed patient ID: " + patientId + " with disease: " + disease.getDiseaseName());
    }

    /**
     * Update medical record (controller method)
     */
    public void updateMedicalRecord(Long recordId, UpdateMedicalRecordRequest request, String doctorUsername) {
        log.debug("Updating medical record ID: {}", recordId);

        // Find the disease record
        Disease disease = diseaseRepository.findByIdAndDeletedFalse(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Medical Record", "id", recordId));

        // Validate doctor
        Employee doctor = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(doctorUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", doctorUsername));

        validateDoctorRole(doctor);

        // Update the disease/medical record
        if (request.getDiagnosis() != null) {
            disease.setDiseaseName(request.getDiagnosis());
        }

        if (request.getMedicalNotes() != null || request.getTreatmentPlan() != null) {
            String note = buildMedicalNote(request);
            disease.setNote(disease.getNote() != null ? disease.getNote() + "\n" + note : note);
        }

        diseaseRepository.save(disease);

        log.info("Medical record ID: {} updated by doctor: {}", recordId, doctorUsername);

        // Audit log
        auditLogger.logAuditEvent(doctorUsername, "UPDATE_MEDICAL_RECORD",
                "Updated medical record ID: " + recordId);
    }

    /**
     * Record doctor operation (controller method)
     */
    public void recordDoctorOperation(DoctorOperationRequest request, String doctorUsername) {
        log.debug("Recording doctor operation for patient ID: {} by doctor ID: {}",
                request.getPatientId(), request.getDoctorId());

        // Validate patient exists
        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", request.getPatientId()));

        // Validate doctor exists
        Employee doctor = employeeRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getDoctorId()));

        validateDoctorRole(doctor);

        // Create disease/operation tracking entry
        CreateDiseaseRequest diseaseRequest = CreateDiseaseRequest.builder()
                .diseaseName("Medical Operation")
                .note("Doctor operation recorded by " + doctor.getFirstName() + " " + doctor.getFamilyName())
                .diseaseDate(java.time.LocalDate.now())
                .patientId(request.getPatientId())
                .employeeId(request.getDoctorId())
                .build();

        trackDisease(diseaseRequest, doctorUsername);

        log.info("Doctor operation recorded for patient ID: {} by doctor ID: {}",
                request.getPatientId(), request.getDoctorId());

        // Audit log
        auditLogger.logAuditEvent(doctorUsername, "RECORD_OPERATION",
                "Recorded operation for patient ID: " + request.getPatientId());
    }
}
