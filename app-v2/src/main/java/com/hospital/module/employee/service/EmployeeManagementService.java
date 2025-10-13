package com.hospital.module.employee.service;

import com.hospital.common.exception.BusinessRuleViolationException;
import com.hospital.common.exception.DuplicateResourceException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.common.util.AuditLogger;
import com.hospital.module.employee.dto.CreateEmployeeRequest;
import com.hospital.module.employee.dto.EmployeeDTO;
import com.hospital.module.employee.dto.EmployeeSearchCriteria;
import com.hospital.module.employee.dto.UpdateEmployeeRequest;
import com.hospital.module.employee.entity.Accountant;
import com.hospital.module.employee.entity.Category;
import com.hospital.module.employee.entity.Doctor;
import com.hospital.module.employee.entity.Employee;
import com.hospital.module.employee.entity.LabTechnician;
import com.hospital.module.employee.entity.Nurse;
import com.hospital.module.employee.entity.Pharmacist;
import com.hospital.module.employee.entity.Qualification;
import com.hospital.module.employee.entity.Receptionist;
import com.hospital.module.employee.entity.WorkExperience;
import com.hospital.module.employee.entity.XrayTechnician;
import com.hospital.module.employee.mapper.EmployeeMapper;
import com.hospital.module.employee.repository.CategoryRepository;
import com.hospital.module.employee.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for Employee Management
 * Implements HMS-SVC-001 through HMS-SVC-005
 *
 * Migrated from legacy AdminListener.java methods:
 * - addEmployee() -> createEmployee()
 * - updateEmployee() -> updateEmployee()
 * - deleteEmployee() -> deleteEmployee()
 * - search functionality -> searchEmployees()
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class EmployeeManagementService {

    private final EmployeeRepository employeeRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmployeeMapper employeeMapper;
    private final AuditLogger auditLogger;

    /**
     * HMS-SVC-001, HMS-SVC-002: Create new employee
     * Migrates from: AdminListener.addEmployee()
     *
     * @param request Employee creation request
     * @param createdBy Username of the user creating the employee
     * @return Created employee DTO
     */
    public EmployeeDTO createEmployee(CreateEmployeeRequest request, String createdBy) {
        log.debug("Creating employee with email: {}", request.getEmail());

        // Validate email uniqueness
        validateEmailUniqueness(request.getEmail());

        // Validate username uniqueness
        validateUsernameUniqueness(request.getUsername());

        // Get category
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));

        // Create employee based on type
        Employee employee = createEmployeeByType(request.getEmployeeType());

        // Map basic fields
        employee.setFirstName(request.getFirstName());
        employee.setFatherName(request.getFatherName());
        employee.setFamilyName(request.getFamilyName());
        employee.setUsername(request.getUsername());
        employee.setEmail(request.getEmail());
        employee.setPassword(passwordEncoder.encode(request.getPassword()));
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setPhone(request.getPhone());
        employee.setAddress(request.getAddress());
        employee.setGender(request.getGender());
        employee.setJoinDate(LocalDateTime.now());
        employee.setCategory(category);

        // Handle photo
        if (request.getPhoto() != null && !request.getPhoto().isEmpty()) {
            // Ensure photo has proper Base64 prefix if not already present
            String photo = request.getPhoto();
            if (!photo.startsWith("data:image/")) {
                photo = "data:image/png;base64," + photo;
            }
            employee.setPhoto(photo);
        }

        // Map qualifications with proper bidirectional relationship
        if (request.getQualifications() != null && !request.getQualifications().isEmpty()) {
            List<Qualification> qualifications = request.getQualifications().stream()
                    .map(dto -> {
                        Qualification qual = new Qualification();
                        qual.setInstituteName(dto.getInstituteName());
                        qual.setQualificationName(dto.getQualificationName());
                        qual.setDegree(dto.getDegree());
                        qual.setQualificationDate(dto.getQualificationDate());
                        qual.setEmployee(employee);
                        return qual;
                    })
                    .collect(Collectors.toList());
            employee.setQualifications(qualifications);
        }

        // Map work experiences with proper bidirectional relationship
        if (request.getWorkExperiences() != null && !request.getWorkExperiences().isEmpty()) {
            List<WorkExperience> experiences = request.getWorkExperiences().stream()
                    .map(dto -> {
                        WorkExperience exp = new WorkExperience();
                        exp.setOrganizationName(dto.getOrganizationName());
                        exp.setPosition(dto.getPosition());
                        exp.setStartDate(dto.getStartDate());
                        exp.setEndDate(dto.getEndDate());
                        exp.setEmployee(employee);
                        return exp;
                    })
                    .collect(Collectors.toList());
            employee.setWorkExperiences(experiences);
        }

        // Save employee (cascades to qualifications and work experiences)
        Employee savedEmployee = employeeRepository.save(employee);

        log.info("Employee created successfully with ID: {}", savedEmployee.getId());

        // Audit log
        auditLogger.logEmployeeCreated(savedEmployee.getId(), createdBy);

        // Convert to DTO and return
        return employeeMapper.toDTO(savedEmployee);
    }

    /**
     * HMS-SVC-003: Update existing employee
     * Migrates from: AdminListener.updateEmployee()
     *
     * @param request Employee update request
     * @param updatedBy Username of the user updating the employee
     * @return Updated employee DTO
     */
    public EmployeeDTO updateEmployee(UpdateEmployeeRequest request, String updatedBy) {
        log.debug("Updating employee with ID: {}", request.getId());

        // Find existing employee
        Employee employee = employeeRepository.findById(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getId()));

        // Validate email uniqueness (excluding current employee)
        if (!employee.getEmail().equalsIgnoreCase(request.getEmail())) {
            validateEmailUniqueness(request.getEmail());
        }

        // Validate username uniqueness (excluding current employee)
        if (!employee.getUsername().equalsIgnoreCase(request.getUsername())) {
            validateUsernameUniqueness(request.getUsername());
        }

        // Get category
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));

        // Update basic fields
        employee.setFirstName(request.getFirstName());
        employee.setFatherName(request.getFatherName());
        employee.setFamilyName(request.getFamilyName());
        employee.setUsername(request.getUsername());
        employee.setEmail(request.getEmail());
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setPhone(request.getPhone());
        employee.setAddress(request.getAddress());
        employee.setGender(request.getGender());
        employee.setCategory(category);

        // Update password if provided
        if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
            employee.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        // Handle photo update
        if (request.getPhoto() != null && !request.getPhoto().isEmpty()) {
            String photo = request.getPhoto();
            if (!photo.startsWith("data:image/")) {
                photo = "data:image/png;base64," + photo;
            }
            employee.setPhoto(photo);
        }

        // Update qualifications (orphan removal handles old ones)
        if (request.getQualifications() != null) {
            employee.getQualifications().clear();
            List<Qualification> newQualifications = request.getQualifications().stream()
                    .map(dto -> {
                        Qualification qual = new Qualification();
                        qual.setInstituteName(dto.getInstituteName());
                        qual.setQualificationName(dto.getQualificationName());
                        qual.setDegree(dto.getDegree());
                        qual.setQualificationDate(dto.getQualificationDate());
                        qual.setEmployee(employee);
                        return qual;
                    })
                    .collect(Collectors.toList());
            employee.getQualifications().addAll(newQualifications);
        }

        // Update work experiences (orphan removal handles old ones)
        if (request.getWorkExperiences() != null) {
            employee.getWorkExperiences().clear();
            List<WorkExperience> newExperiences = request.getWorkExperiences().stream()
                    .map(dto -> {
                        WorkExperience exp = new WorkExperience();
                        exp.setOrganizationName(dto.getOrganizationName());
                        exp.setPosition(dto.getPosition());
                        exp.setStartDate(dto.getStartDate());
                        exp.setEndDate(dto.getEndDate());
                        exp.setEmployee(employee);
                        return exp;
                    })
                    .collect(Collectors.toList());
            employee.getWorkExperiences().addAll(newExperiences);
        }

        // Save employee
        Employee updatedEmployee = employeeRepository.save(employee);

        log.info("Employee updated successfully with ID: {}", updatedEmployee.getId());

        // Audit log
        auditLogger.logEmployeeUpdated(updatedBy, updatedEmployee.getId(), "Employee details updated");

        return employeeMapper.toDTO(updatedEmployee);
    }

    /**
     * HMS-SVC-004: Delete employee
     * Migrates from: AdminListener.deleteEmployee()
     *
     * Note: This performs a soft delete by setting the deleted flag
     *
     * @param employeeId ID of employee to delete
     * @param deletedBy Username of the user deleting the employee
     */
    public void deleteEmployee(Long employeeId, String deletedBy) {
        log.debug("Deleting employee with ID: {}", employeeId);

        // Find existing employee
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", employeeId));

        // Check if employee is already deleted
        if (Boolean.TRUE.equals(employee.getDeleted())) {
            throw new BusinessRuleViolationException("Employee is already deleted");
        }

        // Soft delete (set deleted flag)
        // Note: In the legacy code, messages are deleted separately via deleteAllMessageForEmployee()
        // This should be handled by a separate message cleanup service or event listener
        employee.setDeleted(true);
        employeeRepository.save(employee);

        log.info("Employee deleted successfully with ID: {}", employeeId);

        // Audit log
        auditLogger.logEmployeeDeleted(deletedBy, employeeId, employee.getEmail());
    }

    /**
     * HMS-SVC-005: Search employees
     * Provides flexible search with multiple criteria
     *
     * @param criteria Search criteria
     * @return Page of matching employees
     */
    @Transactional(readOnly = true)
    public Page<EmployeeDTO> searchEmployees(EmployeeSearchCriteria criteria) {
        log.debug("Searching employees with criteria: {}", criteria);

        // Build pageable
        int page = criteria.getPage() != null ? criteria.getPage() : 0;
        int size = criteria.getSize() != null ? criteria.getSize() : 20;
        String sortBy = criteria.getSortBy() != null ? criteria.getSortBy() : "id";
        Sort.Direction direction = "DESC".equalsIgnoreCase(criteria.getSortDirection())
                ? Sort.Direction.DESC : Sort.Direction.ASC;

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        // Build specification for dynamic query
        Specification<Employee> spec = Specification.where(null);

        // Add keyword search (name, email, username)
        if (criteria.getKeyword() != null && !criteria.getKeyword().trim().isEmpty()) {
            String keyword = criteria.getKeyword().trim();
            spec = spec.and((root, query, cb) ->
                cb.or(
                    cb.like(cb.lower(root.get("firstName")), "%" + keyword.toLowerCase() + "%"),
                    cb.like(cb.lower(root.get("fatherName")), "%" + keyword.toLowerCase() + "%"),
                    cb.like(cb.lower(root.get("familyName")), "%" + keyword.toLowerCase() + "%"),
                    cb.like(cb.lower(root.get("email")), "%" + keyword.toLowerCase() + "%"),
                    cb.like(cb.lower(root.get("username")), "%" + keyword.toLowerCase() + "%")
                )
            );
        }

        // Filter by category
        if (criteria.getCategoryId() != null) {
            spec = spec.and((root, query, cb) ->
                cb.equal(root.get("category").get("id"), criteria.getCategoryId())
            );
        }

        // Filter by gender
        if (criteria.getGender() != null && !criteria.getGender().trim().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                cb.equal(root.get("gender"), criteria.getGender())
            );
        }

        // Filter by employee type (using discriminator)
        if (criteria.getEmployeeType() != null && !criteria.getEmployeeType().trim().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                cb.equal(root.type(), getEmployeeClassByType(criteria.getEmployeeType()))
            );
        }

        // Exclude deleted employees
        spec = spec.and((root, query, cb) -> cb.equal(root.get("deleted"), false));

        // Execute query
        Page<Employee> employeesPage = employeeRepository.findAll(spec, pageable);

        log.info("Found {} employees matching criteria", employeesPage.getTotalElements());

        // Convert to DTOs
        return employeesPage.map(employeeMapper::toDTO);
    }

    /**
     * Get employee by ID
     *
     * @param employeeId Employee ID
     * @return Employee DTO
     */
    @Transactional(readOnly = true)
    public EmployeeDTO getEmployeeById(Long employeeId) {
        log.debug("Getting employee by ID: {}", employeeId);

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", employeeId));

        return employeeMapper.toDTO(employee);
    }

    /**
     * Get all employees (paginated)
     *
     * @param pageable Pagination parameters
     * @return Page of employees
     */
    @Transactional(readOnly = true)
    public Page<EmployeeDTO> getAllEmployees(Pageable pageable) {
        log.debug("Getting all employees with pagination");

        Page<Employee> employeesPage = employeeRepository.findAllByDeletedFalse(pageable);

        return employeesPage.map(employeeMapper::toDTO);
    }

    // ========== PRIVATE HELPER METHODS ==========

    /**
     * Validate email uniqueness
     */
    private void validateEmailUniqueness(String email) {
        if (employeeRepository.existsByEmail(email)) {
            log.warn("Attempt to create employee with duplicate email: {}", email);
            throw new DuplicateResourceException("Employee", "email", email);
        }
    }

    /**
     * Validate username uniqueness
     */
    private void validateUsernameUniqueness(String username) {
        if (employeeRepository.existsByUsername(username)) {
            log.warn("Attempt to create employee with duplicate username: {}", username);
            throw new DuplicateResourceException("Employee", "username", username);
        }
    }

    /**
     * Create employee instance based on type
     * Mimics the polymorphic behavior from legacy AdminListener
     */
    private Employee createEmployeeByType(String employeeType) {
        return switch (employeeType) {
            case "Doctor" -> new Doctor();
            case "Nurse" -> new Nurse();
            case "Pharmacist" -> new Pharmacist();
            case "Receptionist" -> new Receptionist();
            case "Accountant" -> new Accountant();
            case "Lab" -> new LabTechnician();
            case "Xray" -> new XrayTechnician();
            case "Admin" -> new Employee();
            default -> throw new IllegalArgumentException("Invalid employee type: " + employeeType);
        };
    }

    /**
     * Get employee class by type for JPA specification
     */
    private Class<? extends Employee> getEmployeeClassByType(String employeeType) {
        return switch (employeeType) {
            case "Doctor" -> Doctor.class;
            case "Nurse" -> Nurse.class;
            case "Pharmacist" -> Pharmacist.class;
            case "Receptionist" -> Receptionist.class;
            case "Accountant" -> Accountant.class;
            case "Lab" -> LabTechnician.class;
            case "Xray" -> XrayTechnician.class;
            case "Admin" -> Employee.class;
            default -> Employee.class;
        };
    }
}
