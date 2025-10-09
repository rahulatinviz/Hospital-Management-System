# HMS-SVC-001: Employee Management Service

## Story Information

- **Story ID:** HMS-SVC-001
- **Title:** Extract Employee Creation Logic from AdminListener to EmployeeManagementService
- **Module:** Employee Management
- **Phase:** 4 (Service Layer)
- **Priority:** Critical
- **Estimated Effort:** 8 hours
- **Dependencies:** HMS-REP-001 (Employee Repository), HMS-DOM-001 (Employee Entity)

## Description

As a developer, I want to extract the employee creation business logic from AdminListener.addEmployee() into a dedicated EmployeeManagementService class, so that the business logic is decoupled from the servlet API, can be unit tested independently, and follows Spring Boot best practices.

## Current State (Legacy Code)

```java
// AdminListener.java - lines 50-170
public int addEmployee(HttpServletRequest request, HttpServletResponse response) {
    int statusCode = 0;
    try {
        Part filePart = request.getPart("picture");
        InputStream pictureStream = filePart.getInputStream();

        String firstname = request.getParameter("firstname");
        String userName = request.getParameter("userName");
        // ... 20+ more request.getParameter() calls

        // Qualifications parsing
        String[] instituteNames = request.getParameterValues("instituteName[]");
        // ... complex array parsing logic

        // Employee type determination
        if (employeeType.equals("Doctor")) {
            employee = new Doctor();
        } else if (employeeType.equals("Nurse")) {
            employee = new Nurse();
        }
        // ... 6 more employee type checks

        // Password encryption
        employee.setPassword(PasswordEncryption.encrypt(pass));

        // Save to database
        statusCode = adminDAO.saveObject(employee);

        // JSP redirect
        if (statusCode == 0) {
            response.sendRedirect("empmgmt.jsp?error=true");
        } else {
            response.sendRedirect("empmgmt.jsp?add=true");
        }
    } catch (Exception ex) {
        response.sendRedirect("empmgmt.jsp?error=true");
        ex.printStackTrace();
    }
    return statusCode;
}
```

**Problems with Current Implementation:**
- Tightly coupled to HttpServletRequest/HttpServletResponse
- Complex parameter extraction logic mixed with business logic
- Cannot unit test without mocking servlet API
- No validation framework
- Error handling via JSP redirects
- Password encryption logic embedded
- No transaction management

## Target State

```java
// EmployeeManagementService.java
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class EmployeeManagementService {

    private final EmployeeRepository employeeRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmployeeMapper employeeMapper;
    private final AuditLogger auditLogger;

    public EmployeeDTO createEmployee(CreateEmployeeRequest request, String createdBy) {
        log.debug("Creating employee with email: {}", request.getEmail());

        // Validation
        validateEmployeeCreation(request);

        // Business logic
        Employee employee = employeeMapper.toEntity(request);
        employee.setPassword(passwordEncoder.encode(request.getPassword()));
        employee.setJoinDate(LocalDateTime.now());

        // Save
        Employee savedEmployee = employeeRepository.save(employee);

        // Audit
        auditLogger.logEmployeeCreated(savedEmployee.getId(), createdBy);

        log.info("Employee created successfully with ID: {}", savedEmployee.getId());
        return employeeMapper.toDTO(savedEmployee);
    }
}
```

## Acceptance Criteria

### 1. Service Creation

**GIVEN** the EmployeeManagementService class
**WHEN** I inspect its dependencies
**THEN** it should:
- Use constructor injection (not field injection)
- Depend on EmployeeRepository (not DAO)
- Depend on PasswordEncoder (not PasswordEncryption util)
- Depend on EmployeeMapper for DTO conversion
- Have @Service, @Transactional, @RequiredArgsConstructor annotations

### 2. Email Uniqueness Validation

**GIVEN** an employee with email "john@hospital.com" exists
**WHEN** I create a new employee with email "john@hospital.com"
**THEN** a DuplicateResourceException should be thrown with message "Employee already exists with email: 'john@hospital.com'"

### 3. Employee Type Handling

**GIVEN** a CreateEmployeeRequest with employeeType = "Doctor"
**WHEN** I call createEmployee()
**THEN** it should create a Doctor entity (not base Employee)

**AND** for employeeType in ["Nurse", "Pharmacist", "Receptionist", "Accountant", "Lab", "Xray", "Admin"]
**THEN** appropriate subclass should be created

### 4. Password Encryption

**GIVEN** a CreateEmployeeRequest with password = "SecurePass123"
**WHEN** I call createEmployee()
**THEN** the stored password should be BCrypt encoded
**AND** the original password should NOT be stored

### 5. Qualifications Cascade

**GIVEN** a CreateEmployeeRequest with 2 qualifications
**WHEN** I call createEmployee()
**THEN** both qualifications should be saved
**AND** they should be associated with the employee

### 6. Work Experience Cascade

**GIVEN** a CreateEmployeeRequest with 3 work experiences
**WHEN** I call createEmployee()
**THEN** all 3 work experiences should be saved
**AND** they should be associated with the employee

### 7. Photo Handling

**GIVEN** a CreateEmployeeRequest with Base64 encoded photo
**WHEN** I call createEmployee()
**THEN** the photo should be stored as "data:image/png;base64,{encodedData}"

**GIVEN** a CreateEmployeeRequest without photo
**WHEN** I call createEmployee()
**THEN** employee should be created successfully with null photo

### 8. Category Association

**GIVEN** a CreateEmployeeRequest with categoryId = 5
**WHEN** I call createEmployee()
**THEN** the employee should be associated with Category ID 5

**GIVEN** a CreateEmployeeRequest with non-existent categoryId = 999
**WHEN** I call createEmployee()
**THEN** ResourceNotFoundException should be thrown

### 9. Transaction Management

**GIVEN** an employee creation that fails midway (e.g., DB constraint violation)
**WHEN** the transaction is rolled back
**THEN** no employee, qualifications, or work experiences should be saved

### 10. Audit Logging

**GIVEN** a successful employee creation
**WHEN** the employee is saved
**THEN** an audit log entry should be created with:
- Event: EMPLOYEE_CREATED
- EmployeeID: {newId}
- CreatedBy: {username}
- Timestamp

## Technical Implementation

### DTOs

```java
// CreateEmployeeRequest.java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateEmployeeRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name must not exceed 100 characters")
    private String firstName;

    @NotBlank(message = "Father name is required")
    @Size(max = 100, message = "Father name must not exceed 100 characters")
    private String fatherName;

    @NotBlank(message = "Family name is required")
    @Size(max = 100, message = "Family name must not exceed 100 characters")
    private String familyName;

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    @NotNull(message = "Date of birth is required")
    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Invalid phone number")
    private String phone;

    @NotBlank(message = "Address is required")
    private String address;

    @NotBlank(message = "Gender is required")
    @Pattern(regexp = "^(Male|Female|Other)$", message = "Gender must be Male, Female, or Other")
    private String gender;

    @NotBlank(message = "Employee type is required")
    @Pattern(regexp = "^(Doctor|Nurse|Pharmacist|Receptionist|Accountant|Lab|Xray|Admin)$")
    private String employeeType;

    @NotNull(message = "Category ID is required")
    private Long categoryId;

    private String photo; // Base64 encoded

    @Valid
    private List<QualificationDTO> qualifications;

    @Valid
    private List<WorkExperienceDTO> workExperiences;
}

// EmployeeDTO.java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeDTO {
    private Long id;
    private String firstName;
    private String fatherName;
    private String familyName;
    private String username;
    private String email;
    private LocalDate dateOfBirth;
    private String phone;
    private String address;
    private String gender;
    private String employeeType;
    private LocalDateTime joinDate;
    private String photo;
    private CategoryDTO category;
    private List<QualificationDTO> qualifications;
    private List<WorkExperienceDTO> workExperiences;
}

// QualificationDTO.java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QualificationDTO {

    @NotBlank(message = "Institute name is required")
    private String instituteName;

    @NotBlank(message = "Qualification name is required")
    private String qualificationName;

    @NotBlank(message = "Degree is required")
    private String degree;

    @NotNull(message = "Qualification date is required")
    private LocalDate qualificationDate;
}

// WorkExperienceDTO.java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkExperienceDTO {

    @NotBlank(message = "Organization name is required")
    private String nameOfOrganization;

    @NotBlank(message = "Position is required")
    private String position;

    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    private LocalDate endDate; // Can be null if current job
}
```

### Service Implementation

```java
package com.hospital.module.employee.service;

import com.hospital.common.audit.AuditLogger;
import com.hospital.common.exception.DuplicateResourceException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.module.employee.dto.CreateEmployeeRequest;
import com.hospital.module.employee.dto.EmployeeDTO;
import com.hospital.module.employee.entity.*;
import com.hospital.module.employee.mapper.EmployeeMapper;
import com.hospital.module.employee.repository.CategoryRepository;
import com.hospital.module.employee.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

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
        employee.setDob(request.getDateOfBirth());
        employee.setPhone(request.getPhone());
        employee.setAddress(request.getAddress());
        employee.setGender(request.getGender());
        employee.setJoinDate(LocalDateTime.now());
        employee.setCategory(category);

        // Handle photo
        if (request.getPhoto() != null && !request.getPhoto().isEmpty()) {
            employee.setPhoto(request.getPhoto());
        }

        // Map qualifications
        if (request.getQualifications() != null && !request.getQualifications().isEmpty()) {
            List<Qualification> qualifications = request.getQualifications().stream()
                    .map(dto -> {
                        Qualification qual = new Qualification();
                        qual.setInstituteName(dto.getInstituteName());
                        qual.setQualificationName(dto.getQualificationName());
                        qual.setDegree(dto.getDegree());
                        qual.setQualificationDate(dto.getQualificationDate().toString());
                        qual.setEmployee(employee);
                        return qual;
                    })
                    .collect(Collectors.toList());
            employee.setQualifications(qualifications);
        }

        // Map work experiences
        if (request.getWorkExperiences() != null && !request.getWorkExperiences().isEmpty()) {
            List<WorkExperience> experiences = request.getWorkExperiences().stream()
                    .map(dto -> {
                        WorkExperience exp = new WorkExperience();
                        exp.setNameOfOrganization(dto.getNameOfOrganization());
                        exp.setPosition(dto.getPosition());
                        exp.setStartDate(dto.getStartDate().toString());
                        exp.setEndDate(dto.getEndDate() != null ? dto.getEndDate().toString() : null);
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

    private void validateEmailUniqueness(String email) {
        if (employeeRepository.existsByEmail(email)) {
            log.warn("Attempt to create employee with duplicate email: {}", email);
            throw new DuplicateResourceException("Employee", "email", email);
        }
    }

    private void validateUsernameUniqueness(String username) {
        if (employeeRepository.existsByUsername(username)) {
            log.warn("Attempt to create employee with duplicate username: {}", username);
            throw new DuplicateResourceException("Employee", "username", username);
        }
    }

    private Employee createEmployeeByType(String employeeType) {
        return switch (employeeType) {
            case "Doctor" -> new Doctor();
            case "Nurse" -> new Nurse();
            case "Pharmacist" -> new Pharmacist();
            case "Receptionist" -> new Receptionist();
            case "Accountant" -> new Accountant();
            case "Lab" -> new Lab();
            case "Xray" -> new Xray();
            case "Admin" -> new Employee();
            default -> throw new IllegalArgumentException("Invalid employee type: " + employeeType);
        };
    }
}
```

### Mapper

```java
package com.hospital.module.employee.mapper;

import com.hospital.module.employee.dto.EmployeeDTO;
import com.hospital.module.employee.entity.Employee;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface EmployeeMapper {

    @Mapping(target = "employeeType", expression = "java(employee.getClass().getSimpleName())")
    EmployeeDTO toDTO(Employee employee);
}
```

## Business Rules to Preserve

1. **Email Uniqueness:** Email must be unique across all employees (checked before save)
2. **Username Uniqueness:** Username must be unique across all employees
3. **Password Encryption:** Password must be encrypted using BCrypt (never store plain text)
4. **Employee Type Polymorphism:** Different employee types (Doctor, Nurse, etc.) must be handled via JPA inheritance
5. **Cascade Persistence:** Qualifications and work experiences must be saved when employee is saved
6. **Join Date Auto-Set:** Join date must be automatically set to current date/time
7. **Category Required:** Employee must be associated with a valid category
8. **Photo Format:** Photo stored as Base64 string with "data:image/png;base64," prefix (if provided)

## Testing Requirements

### Unit Tests

```java
package com.hospital.module.employee.service;

import com.hospital.common.audit.AuditLogger;
import com.hospital.common.exception.DuplicateResourceException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.module.employee.dto.CreateEmployeeRequest;
import com.hospital.module.employee.dto.EmployeeDTO;
import com.hospital.module.employee.entity.*;
import com.hospital.module.employee.mapper.EmployeeMapper;
import com.hospital.module.employee.repository.CategoryRepository;
import com.hospital.module.employee.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeManagementServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmployeeMapper employeeMapper;

    @Mock
    private AuditLogger auditLogger;

    @InjectMocks
    private EmployeeManagementService employeeManagementService;

    private CreateEmployeeRequest validRequest;
    private Category category;

    @BeforeEach
    void setUp() {
        category = new Category();
        category.setId(1L);
        category.setCategoryName("Medical Staff");

        validRequest = CreateEmployeeRequest.builder()
                .firstName("John")
                .fatherName("Michael")
                .familyName("Doe")
                .username("johndoe")
                .email("john.doe@hospital.com")
                .password("SecurePass123")
                .dateOfBirth(LocalDate.of(1990, 5, 15))
                .phone("1234567890")
                .address("123 Main St")
                .gender("Male")
                .employeeType("Doctor")
                .categoryId(1L)
                .build();
    }

    @Test
    void createEmployee_WithValidData_ShouldSucceed() {
        // Arrange
        when(employeeRepository.existsByEmail(anyString())).thenReturn(false);
        when(employeeRepository.existsByUsername(anyString())).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$encodedPassword");

        Doctor savedDoctor = new Doctor();
        savedDoctor.setId(1L);
        savedDoctor.setEmail("john.doe@hospital.com");
        when(employeeRepository.save(any(Employee.class))).thenReturn(savedDoctor);

        EmployeeDTO expectedDTO = new EmployeeDTO();
        expectedDTO.setId(1L);
        when(employeeMapper.toDTO(any(Employee.class))).thenReturn(expectedDTO);

        // Act
        EmployeeDTO result = employeeManagementService.createEmployee(validRequest, "admin");

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);

        verify(employeeRepository).existsByEmail("john.doe@hospital.com");
        verify(employeeRepository).existsByUsername("johndoe");
        verify(categoryRepository).findById(1L);
        verify(passwordEncoder).encode("SecurePass123");
        verify(employeeRepository).save(any(Doctor.class));
        verify(auditLogger).logEmployeeCreated(1L, "admin");
    }

    @Test
    void createEmployee_WithDuplicateEmail_ShouldThrowException() {
        // Arrange
        when(employeeRepository.existsByEmail("john.doe@hospital.com")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> employeeManagementService.createEmployee(validRequest, "admin"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Employee already exists with email");

        verify(employeeRepository).existsByEmail("john.doe@hospital.com");
        verify(employeeRepository, never()).save(any());
        verify(auditLogger, never()).logEmployeeCreated(anyLong(), anyString());
    }

    @Test
    void createEmployee_WithDuplicateUsername_ShouldThrowException() {
        // Arrange
        when(employeeRepository.existsByEmail(anyString())).thenReturn(false);
        when(employeeRepository.existsByUsername("johndoe")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> employeeManagementService.createEmployee(validRequest, "admin"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Employee already exists with username");

        verify(employeeRepository).existsByUsername("johndoe");
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void createEmployee_WithInvalidCategory_ShouldThrowException() {
        // Arrange
        when(employeeRepository.existsByEmail(anyString())).thenReturn(false);
        when(employeeRepository.existsByUsername(anyString())).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> employeeManagementService.createEmployee(validRequest, "admin"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category not found with id");

        verify(categoryRepository).findById(1L);
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void createEmployee_WithNurseType_ShouldCreateNurseEntity() {
        // Arrange
        validRequest.setEmployeeType("Nurse");
        when(employeeRepository.existsByEmail(anyString())).thenReturn(false);
        when(employeeRepository.existsByUsername(anyString())).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$encodedPassword");

        Nurse savedNurse = new Nurse();
        savedNurse.setId(1L);
        when(employeeRepository.save(any(Nurse.class))).thenReturn(savedNurse);
        when(employeeMapper.toDTO(any())).thenReturn(new EmployeeDTO());

        // Act
        employeeManagementService.createEmployee(validRequest, "admin");

        // Assert
        verify(employeeRepository).save(argThat(emp -> emp instanceof Nurse));
    }

    @Test
    void createEmployee_WithQualifications_ShouldSaveQualifications() {
        // Arrange
        validRequest.setQualifications(Arrays.asList(
                QualificationDTO.builder()
                        .instituteName("Harvard Medical School")
                        .qualificationName("MD")
                        .degree("Doctor of Medicine")
                        .qualificationDate(LocalDate.of(2015, 6, 1))
                        .build()
        ));

        when(employeeRepository.existsByEmail(anyString())).thenReturn(false);
        when(employeeRepository.existsByUsername(anyString())).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$encodedPassword");

        Doctor savedDoctor = new Doctor();
        savedDoctor.setId(1L);
        when(employeeRepository.save(any(Employee.class))).thenReturn(savedDoctor);
        when(employeeMapper.toDTO(any())).thenReturn(new EmployeeDTO());

        // Act
        employeeManagementService.createEmployee(validRequest, "admin");

        // Assert
        verify(employeeRepository).save(argThat(emp ->
                emp.getQualifications() != null && emp.getQualifications().size() == 1
        ));
    }

    @Test
    void createEmployee_ShouldEncryptPassword() {
        // Arrange
        when(employeeRepository.existsByEmail(anyString())).thenReturn(false);
        when(employeeRepository.existsByUsername(anyString())).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(passwordEncoder.encode("SecurePass123")).thenReturn("$2a$10$encodedPassword");

        Doctor savedDoctor = new Doctor();
        savedDoctor.setId(1L);
        when(employeeRepository.save(any(Employee.class))).thenReturn(savedDoctor);
        when(employeeMapper.toDTO(any())).thenReturn(new EmployeeDTO());

        // Act
        employeeManagementService.createEmployee(validRequest, "admin");

        // Assert
        verify(passwordEncoder).encode("SecurePass123");
        verify(employeeRepository).save(argThat(emp ->
                emp.getPassword().equals("$2a$10$encodedPassword")
        ));
    }
}
```

### Integration Tests

```java
@SpringBootTest
@Transactional
class EmployeeManagementServiceIntegrationTest {

    @Autowired
    private EmployeeManagementService employeeManagementService;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void createEmployee_EndToEnd_ShouldPersistToDatabase() {
        // Arrange
        Category category = new Category();
        category.setCategoryName("Test Category");
        category = categoryRepository.save(category);

        CreateEmployeeRequest request = CreateEmployeeRequest.builder()
                .firstName("Integration")
                .fatherName("Test")
                .familyName("Employee")
                .username("inttest")
                .email("integration@test.com")
                .password("TestPass123")
                .dateOfBirth(LocalDate.of(1985, 3, 20))
                .phone("9876543210")
                .address("Test Address")
                .gender("Female")
                .employeeType("Nurse")
                .categoryId(category.getId())
                .build();

        // Act
        EmployeeDTO result = employeeManagementService.createEmployee(request, "admin");

        // Assert
        assertThat(result.getId()).isNotNull();

        Employee savedEmployee = employeeRepository.findById(result.getId()).orElseThrow();
        assertThat(savedEmployee).isInstanceOf(Nurse.class);
        assertThat(savedEmployee.getEmail()).isEqualTo("integration@test.com");
        assertThat(savedEmployee.getPassword()).startsWith("$2a$"); // BCrypt hash
        assertThat(savedEmployee.getJoinDate()).isNotNull();
    }
}
```

### Test Coverage Target
- **Unit Tests:** 90%+ coverage
- **Integration Tests:** All happy paths + critical error scenarios

## Rollback Plan

1. **Phase 1 Rollback (Service fails to deploy):**
   - Remove EmployeeManagementService class
   - Continue using AdminListener.addEmployee()
   - Fix issues and retry

2. **Phase 2 Rollback (Service deployed but has bugs):**
   - Add feature flag to toggle between old and new implementation
   - Route to AdminListener if flag is disabled
   - Fix service issues in background

3. **Emergency Rollback:**
   - Revert entire commit
   - Redeploy previous version
   - Conduct post-mortem

## Definition of Done

- [ ] EmployeeManagementService class created with all dependencies
- [ ] createEmployee() method implemented with all business logic
- [ ] Email uniqueness validation implemented
- [ ] Username uniqueness validation implemented
- [ ] Password encryption using BCrypt
- [ ] Employee type polymorphism working (Doctor, Nurse, etc.)
- [ ] Qualifications cascade save working
- [ ] Work experiences cascade save working
- [ ] Category association working
- [ ] Unit tests written with 90%+ coverage
- [ ] Unit tests passing
- [ ] Integration test written and passing
- [ ] Audit logging verified
- [ ] Transaction rollback tested
- [ ] Code reviewed and approved
- [ ] Documentation updated
