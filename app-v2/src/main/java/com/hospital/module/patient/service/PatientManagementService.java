package com.hospital.module.patient.service;

import com.hospital.common.exception.BusinessRuleViolationException;
import com.hospital.common.exception.DuplicateResourceException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.common.util.AuditLogger;
import com.hospital.module.patient.dto.CreatePatientRequest;
import com.hospital.module.patient.dto.PatientDTO;
import com.hospital.module.patient.dto.PatientSearchCriteria;
import com.hospital.module.patient.dto.UpdatePatientRequest;
import com.hospital.module.patient.entity.BloodGroup;
import com.hospital.module.patient.entity.NextOfKin;
import com.hospital.module.patient.entity.Patient;
import com.hospital.module.patient.mapper.PatientMapper;
import com.hospital.module.patient.repository.BloodGroupRepository;
import com.hospital.module.patient.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Service for Patient Management
 * Implements HMS-SVC-006 through HMS-SVC-010
 *
 * Migrated from legacy ReceptionListener.java methods:
 * - addPatient() -> createPatient()
 * - updatePatient() -> updatePatient()
 * - deletePatient() -> deletePatient()
 * - search functionality -> searchPatients()
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class PatientManagementService {

    private final PatientRepository patientRepository;
    private final BloodGroupRepository bloodGroupRepository;
    private final PatientMapper patientMapper;
    private final AuditLogger auditLogger;

    /**
     * HMS-SVC-006, HMS-SVC-007: Create new patient
     * Migrates from: ReceptionListener.addPatient()
     *
     * @param request Patient creation request
     * @param createdBy Username of the user creating the patient
     * @return Created patient DTO
     */
    public PatientDTO createPatient(CreatePatientRequest request, String createdBy) {
        log.debug("Creating patient with name: {}", request.getName());

        // Validate email uniqueness if provided
        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
            validateEmailUniqueness(request.getEmail());
        }

        // Validate phone uniqueness
        validatePhoneUniqueness(request.getPhone());

        // Get blood group
        BloodGroup bloodGroup = bloodGroupRepository.findById(request.getBloodGroupId())
                .orElseThrow(() -> new ResourceNotFoundException("BloodGroup", "id", request.getBloodGroupId()));

        // Create patient
        Patient patient = new Patient();
        patient.setName(request.getName());
        patient.setFatherName(request.getFatherName());
        patient.setFamilyName(request.getFamilyName());
        patient.setEmail(request.getEmail());
        patient.setAddress(request.getAddress());
        patient.setGender(request.getGender());
        patient.setPhone(request.getPhone());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setJoiningDate(LocalDateTime.now());
        patient.setBloodGroup(bloodGroup);

        // Create and associate next of kin
        if (request.getNextOfKin() != null) {
            NextOfKin nextOfKin = patientMapper.nextOfKinToEntity(request.getNextOfKin());
            patient.setNextOfKin(nextOfKin);
        }

        // Save patient (cascades to next of kin)
        Patient savedPatient = patientRepository.save(patient);

        log.info("Patient created successfully with ID: {}", savedPatient.getId());

        // Audit log
        auditLogger.logPatientCreated(savedPatient.getId(), createdBy);

        // Convert to DTO and return
        return patientMapper.toDTO(savedPatient);
    }

    /**
     * HMS-SVC-008: Update existing patient
     * Migrates from: ReceptionListener.updatePatient()
     *
     * @param request Patient update request
     * @param updatedBy Username of the user updating the patient
     * @return Updated patient DTO
     */
    public PatientDTO updatePatient(UpdatePatientRequest request, String updatedBy) {
        log.debug("Updating patient with ID: {}", request.getId());

        // Find existing patient
        Patient patient = patientRepository.findById(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", request.getId()));

        // Check if patient is deleted
        if (Boolean.TRUE.equals(patient.getDeleted())) {
            throw new BusinessRuleViolationException("Cannot update deleted patient");
        }

        // Validate email uniqueness (excluding current patient)
        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
            if (!request.getEmail().equalsIgnoreCase(patient.getEmail())) {
                validateEmailUniqueness(request.getEmail());
            }
        }

        // Validate phone uniqueness (excluding current patient)
        if (!request.getPhone().equals(patient.getPhone())) {
            validatePhoneUniqueness(request.getPhone());
        }

        // Get blood group
        BloodGroup bloodGroup = bloodGroupRepository.findById(request.getBloodGroupId())
                .orElseThrow(() -> new ResourceNotFoundException("BloodGroup", "id", request.getBloodGroupId()));

        // Update basic fields
        patient.setName(request.getName());
        patient.setFatherName(request.getFatherName());
        patient.setFamilyName(request.getFamilyName());
        patient.setEmail(request.getEmail());
        patient.setAddress(request.getAddress());
        patient.setGender(request.getGender());
        patient.setPhone(request.getPhone());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setBloodGroup(bloodGroup);

        // Update next of kin
        if (request.getNextOfKin() != null) {
            if (patient.getNextOfKin() != null) {
                // Update existing next of kin
                NextOfKin nextOfKin = patient.getNextOfKin();
                nextOfKin.setFullName(request.getNextOfKin().getFullName());
                nextOfKin.setRelationship(request.getNextOfKin().getRelationship());
                nextOfKin.setPhone(request.getNextOfKin().getPhone());
                nextOfKin.setAddress(request.getNextOfKin().getAddress());
            } else {
                // Create new next of kin
                NextOfKin nextOfKin = patientMapper.nextOfKinToEntity(request.getNextOfKin());
                patient.setNextOfKin(nextOfKin);
            }
        }

        // Save patient
        Patient updatedPatient = patientRepository.save(patient);

        log.info("Patient updated successfully with ID: {}", updatedPatient.getId());

        // Audit log
        auditLogger.logPatientUpdated(updatedBy, updatedPatient.getId(), "Patient details updated");

        return patientMapper.toDTO(updatedPatient);
    }

    /**
     * HMS-SVC-009: Delete patient (soft delete)
     * Migrates from: ReceptionListener.deletePatient()
     *
     * @param patientId ID of patient to delete
     * @param deletedBy Username of the user deleting the patient
     */
    public void deletePatient(Long patientId, String deletedBy) {
        log.debug("Deleting patient with ID: {}", patientId);

        // Find existing patient
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", patientId));

        // Check if patient is already deleted
        if (Boolean.TRUE.equals(patient.getDeleted())) {
            throw new BusinessRuleViolationException("Patient is already deleted");
        }

        // Soft delete (set deleted flag)
        patient.setDeleted(true);
        patientRepository.save(patient);

        log.info("Patient deleted successfully with ID: {}", patientId);

        // Audit log
        auditLogger.logPatientDeleted(deletedBy, patientId, patient.getName());
    }

    /**
     * HMS-SVC-010: Search patients
     * Provides flexible search with multiple criteria
     *
     * @param criteria Search criteria
     * @return Page of matching patients
     */
    @Transactional(readOnly = true)
    public Page<PatientDTO> searchPatients(PatientSearchCriteria criteria) {
        log.debug("Searching patients with criteria: {}", criteria);

        // Build pageable
        int page = criteria.getPage() != null ? criteria.getPage() : 0;
        int size = criteria.getSize() != null ? criteria.getSize() : 20;
        String sortBy = criteria.getSortBy() != null ? criteria.getSortBy() : "id";
        Sort.Direction direction = "DESC".equalsIgnoreCase(criteria.getSortDirection())
                ? Sort.Direction.DESC : Sort.Direction.ASC;

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        // Build specification for dynamic query
        Specification<Patient> spec = Specification.where(null);

        // Add keyword search (name, email, phone)
        if (criteria.getKeyword() != null && !criteria.getKeyword().trim().isEmpty()) {
            String keyword = criteria.getKeyword().trim();
            spec = spec.and((root, query, cb) ->
                cb.or(
                    cb.like(cb.lower(root.get("name")), "%" + keyword.toLowerCase() + "%"),
                    cb.like(cb.lower(root.get("fatherName")), "%" + keyword.toLowerCase() + "%"),
                    cb.like(cb.lower(root.get("familyName")), "%" + keyword.toLowerCase() + "%"),
                    cb.like(cb.lower(root.get("email")), "%" + keyword.toLowerCase() + "%"),
                    cb.like(root.get("phone"), "%" + keyword + "%")
                )
            );
        }

        // Filter by blood group
        if (criteria.getBloodGroupId() != null) {
            spec = spec.and((root, query, cb) ->
                cb.equal(root.get("bloodGroup").get("id"), criteria.getBloodGroupId())
            );
        }

        // Filter by gender
        if (criteria.getGender() != null && !criteria.getGender().trim().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                cb.equal(root.get("gender"), criteria.getGender())
            );
        }

        // Exclude deleted patients
        spec = spec.and((root, query, cb) -> cb.equal(root.get("deleted"), false));

        // Execute query
        Page<Patient> patientsPage = patientRepository.findAll(spec, pageable);

        log.info("Found {} patients matching criteria", patientsPage.getTotalElements());

        // Convert to DTOs
        return patientsPage.map(patientMapper::toDTO);
    }

    /**
     * Get patient by ID
     *
     * @param patientId Patient ID
     * @return Patient DTO
     */
    @Transactional(readOnly = true)
    public PatientDTO getPatientById(Long patientId) {
        log.debug("Getting patient by ID: {}", patientId);

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", patientId));

        return patientMapper.toDTO(patient);
    }

    /**
     * Get all patients (paginated)
     *
     * @param pageable Pagination parameters
     * @return Page of patients
     */
    @Transactional(readOnly = true)
    public Page<PatientDTO> getAllPatients(Pageable pageable) {
        log.debug("Getting all patients with pagination");

        Page<Patient> patientsPage = patientRepository.findAllByDeletedFalse(pageable);

        return patientsPage.map(patientMapper::toDTO);
    }

    // ========== PRIVATE HELPER METHODS ==========

    /**
     * Validate email uniqueness
     */
    private void validateEmailUniqueness(String email) {
        if (patientRepository.existsByEmailIgnoreCase(email)) {
            log.warn("Attempt to create patient with duplicate email: {}", email);
            throw new DuplicateResourceException("Patient", "email", email);
        }
    }

    /**
     * Validate phone uniqueness
     */
    private void validatePhoneUniqueness(String phone) {
        if (patientRepository.existsByPhone(phone)) {
            log.warn("Attempt to create patient with duplicate phone: {}", phone);
            throw new DuplicateResourceException("Patient", "phone", phone);
        }
    }
}
