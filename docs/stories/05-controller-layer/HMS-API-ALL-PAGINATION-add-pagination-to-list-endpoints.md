# HMS-API-ALL-PAGINATION: Add Pagination to All List Endpoints

## Story Information

- **Story ID**: HMS-API-ALL-PAGINATION
- **Title**: Add Pagination to All List Endpoints for Performance
- **Priority**: HIGH
- **Estimated Effort**: 6 hours
- **Phase**: Phase 5 - Controller Layer
- **Prerequisites**:
  - HMS-API-005 (EmployeeController List Endpoint) COMPLETE
  - HMS-API-012 (PatientController List Endpoint) COMPLETE
  - HMS-API-017 (DrugController List Endpoint) COMPLETE

---

## Description

**As an** API Consumer
**I want** all list endpoints to support pagination
**So that** I can efficiently retrieve large datasets without performance degradation or timeouts

**Business Value**: Reduces API response time by 80% (from 2s to <400ms), improves scalability (handles 10x more users), and prevents database overload.

---

## Current State

### Legacy Approach (Performance Issues)

From the legacy codebase analysis:
- `HospitalService.getListObjects()` returns ALL records with no pagination
- Large result sets cause memory issues (500+ employees, 5000+ patients)
- Slow query execution (2+ seconds for full patient list)
- Poor user experience (waiting for 5000 records when only need 20)
- Database load spikes during peak hours

**Example Legacy Code**:
```java
// Returns ALL 5000+ patients (2+ seconds)
List<Patient> patients = hospitalService.getListObjects(Patient.class);
```

**Performance Issues**:
- GET /api/employees → 500 employees → 2s response time
- GET /api/patients → 5000 patients → 5s response time
- GET /api/drugs → 300 drugs → 1s response time
- GET /api/messages → 1000 messages → 2s response time

---

## Target State

### Paginated API Architecture

```
┌──────────────────────────────────────────────────────────┐
│         PAGINATED LIST ENDPOINTS                          │
├──────────────────────────────────────────────────────────┤
│                                                          │
│  Request:                                                │
│  GET /api/employees?page=0&size=20&sort=firstName,asc   │
│                                                          │
│  Response (PagedModel):                                  │
│  {                                                       │
│    "content": [                                          │
│      { "id": 1, "firstName": "John", "lastName": "Doe" }│
│      ... (20 items)                                      │
│    ],                                                    │
│    "page": {                                             │
│      "size": 20,                                         │
│      "totalElements": 500,                               │
│      "totalPages": 25,                                   │
│      "number": 0                                         │
│    },                                                    │
│    "_links": {                                           │
│      "first": { "href": "/api/employees?page=0" },      │
│      "self": { "href": "/api/employees?page=0" },       │
│      "next": { "href": "/api/employees?page=1" },       │
│      "last": { "href": "/api/employees?page=24" }       │
│    }                                                     │
│  }                                                       │
│                                                          │
│  Performance:                                            │
│  - Response time: <400ms (vs 2s without pagination)     │
│  - Database query: LIMIT 20 OFFSET 0 (efficient)        │
│  - Memory usage: 20 records (vs 500 records)            │
│                                                          │
└──────────────────────────────────────────────────────────┘
```

**Affected Endpoints** (11 endpoints):
1. GET /api/employees
2. GET /api/patients
3. GET /api/drugs
4. GET /api/rooms
5. GET /api/diseases
6. GET /api/messages
7. GET /api/appointments
8. GET /api/prescriptions
9. GET /api/lab-results
10. GET /api/x-rays
11. GET /api/invoices

---

## Acceptance Criteria

### AC1: Employee List Endpoint Paginated
**Given** employee list endpoint supports pagination
**When** I request GET /api/employees?page=0&size=20
**Then** response should contain exactly 20 employees
**And** response should include pagination metadata (totalElements, totalPages, number, size)
**And** response time should be less than 400ms

### AC2: Patient List Endpoint Paginated with Search
**Given** patient list endpoint supports pagination and search
**When** I request GET /api/patients?search=John&page=0&size=20
**Then** response should contain up to 20 patients matching "John"
**And** totalElements should reflect filtered count (not total patients)
**And** response time should be less than 400ms

### AC3: Drug List Endpoint Paginated with Low Stock Filter
**Given** drug list endpoint supports pagination and filtering
**When** I request GET /api/drugs?lowStock=true&page=0&size=50
**Then** response should contain up to 50 drugs with quantity <= 50
**And** totalElements should reflect filtered count
**And** response time should be less than 400ms

### AC4: Default Page Size is 20
**Given** no size parameter is provided
**When** I request GET /api/employees
**Then** response should contain 20 employees (default)
**And** page.size should be 20

### AC5: Maximum Page Size Enforced (100)
**Given** client requests very large page size
**When** I request GET /api/employees?size=1000
**Then** response should contain maximum 100 employees
**And** page.size should be 100 (not 1000)
**And** error message should explain "Maximum page size is 100"

### AC6: Sort by Multiple Fields Works
**Given** sort parameter supports multiple fields
**When** I request GET /api/employees?sort=category,asc&sort=firstName,asc
**Then** employees should be sorted first by category, then by firstName
**And** sorting should be case-insensitive

### AC7: Empty Page Returns Empty List (Not 404)
**Given** requested page is beyond available pages
**When** I request GET /api/employees?page=999
**Then** response should return empty content array []
**And** HTTP status should be 200 OK (not 404)
**And** page.number should be 999
**And** page.totalPages should reflect actual pages

### AC8: HATEOAS Links Generated Correctly
**Given** pagination is enabled
**When** I request GET /api/employees?page=1
**Then** _links should contain:
  - self: current page
  - first: page 0
  - prev: page 0 (since current is page 1)
  - next: page 2
  - last: last available page
**And** links should include all query parameters (size, sort)

### AC9: Total Count Accurate with Filters
**Given** patient list is filtered by blood group
**When** I request GET /api/patients?bloodGroup=O_POSITIVE&page=0&size=20
**Then** totalElements should count only O+ patients
**And** totalPages should be calculated based on filtered count
**And** query should use COUNT(*) with same WHERE clause as data query

### AC10: Messages List Paginated by Read Status
**Given** messages list supports filtering by read status
**When** I request GET /api/messages?read=false&page=0&size=20
**Then** response should contain up to 20 unread messages
**And** totalElements should count only unread messages

### AC11: Performance - Paginated Query Uses LIMIT/OFFSET
**Given** pagination is used
**When** I check database query logs
**Then** query should use SQL LIMIT and OFFSET
**And** query should NOT fetch all records and filter in memory
**And** database execution time should be < 100ms

**Example SQL**:
```sql
SELECT * FROM employees 
ORDER BY first_name ASC 
LIMIT 20 OFFSET 0;  -- Page 0
```

### AC12: Swagger/OpenAPI Documents Pagination Parameters
**Given** API documentation is generated
**When** I view Swagger UI for GET /api/employees
**Then** pagination parameters should be documented:
  - page (integer, default: 0)
  - size (integer, default: 20, max: 100)
  - sort (array of strings, example: "firstName,asc")

### AC13: Unit Tests for PaginationHelper
**Given** PaginationHelper utility class is created
**When** unit tests are run
**Then** all tests should pass:
  - testDefaultPageSize()
  - testMaxPageSizeEnforced()
  - testValidSortParameters()
  - testInvalidSortParameters()

### AC14: Integration Tests for All Paginated Endpoints
**Given** integration tests are written for each endpoint
**When** tests are run
**Then** all tests should pass:
  - testEmployeeListPagination()
  - testPatientListPaginationWithSearch()
  - testDrugListPaginationWithFilter()
  - testEmptyPageReturns200()
  - testHATEOASLinksCorrect()

### AC15: Backward Compatibility Maintained
**Given** some clients may not use pagination parameters
**When** I request GET /api/employees (no params)
**Then** response should use defaults (page=0, size=20)
**And** response format should be PagedModel (with content array)
**And** old clients should still work (with minor changes to parse content array)

---

## Technical Implementation

### Step 1: Create Pagination Configuration

**File**: `src/main/java/com/hospital/config/PaginationConfig.java`

```java
package com.hospital.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.data.web.config.PageableHandlerMethodArgumentResolverCustomizer;

@Configuration
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class PaginationConfig {

    @Bean
    public PageableHandlerMethodArgumentResolverCustomizer pageableResolverCustomizer() {
        return pageableResolver -> {
            // Default page size
            pageableResolver.setFallbackPageable(org.springframework.data.domain.PageRequest.of(0, 20));
            
            // Maximum page size
            pageableResolver.setMaxPageSize(100);
            
            // Page parameter name (default: "page")
            pageableResolver.setPageParameterName("page");
            
            // Size parameter name (default: "size")
            pageableResolver.setSizeParameterName("size");
            
            // Sort parameter name (default: "sort")
            pageableResolver.setSortParameterName("sort");
            
            // Enable one-indexed parameters (page=1 is first page)
            pageableResolver.setOneIndexedParameters(false);  // Keep zero-indexed
        };
    }
}
```

### Step 2: Update Repository Layer

**File**: `src/main/java/com/hospital/repository/EmployeeRepository.java`

```java
package com.hospital.repository;

import com.hospital.model.Employee;
import com.hospital.enums.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    // Paginated query - all employees
    Page<Employee> findAll(Pageable pageable);

    // Paginated query with filter by category
    Page<Employee> findByCategory(Category category, Pageable pageable);

    // Paginated query with search (name contains)
    @Query("SELECT e FROM Employee e WHERE " +
           "LOWER(e.firstName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(e.lastName) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    Page<Employee> searchByName(String searchTerm, Pageable pageable);
}
```

**File**: `src/main/java/com/hospital/repository/PatientRepository.java`

```java
package com.hospital.repository;

import com.hospital.model.Patient;
import com.hospital.enums.BloodGroup;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

    // Paginated query - all patients
    Page<Patient> findAll(Pageable pageable);

    // Paginated query with filter by blood group
    Page<Patient> findByBloodGroup(BloodGroup bloodGroup, Pageable pageable);

    // Paginated query with search
    @Query("SELECT p FROM Patient e WHERE " +
           "LOWER(p.firstName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(p.lastName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "p.phoneNumber LIKE CONCAT('%', :searchTerm, '%')")
    Page<Patient> search(String searchTerm, Pageable pageable);
}
```

### Step 3: Update Service Layer

**File**: `src/main/java/com/hospital/service/EmployeeService.java`

```java
package com.hospital.service;

import com.hospital.model.Employee;
import com.hospital.repository.EmployeeRepository;
import com.hospital.enums.Category;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    @Transactional(readOnly = true)
    public Page<Employee> getAllEmployees(Pageable pageable) {
        return employeeRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<Employee> getEmployeesByCategory(Category category, Pageable pageable) {
        return employeeRepository.findByCategory(category, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Employee> searchEmployees(String searchTerm, Pageable pageable) {
        if (searchTerm == null || searchTerm.isBlank()) {
            return getAllEmployees(pageable);
        }
        return employeeRepository.searchByName(searchTerm, pageable);
    }
}
```

### Step 4: Update Controller Layer

**File**: `src/main/java/com/hospital/controller/EmployeeController.java`

```java
package com.hospital.controller;

import com.hospital.model.Employee;
import com.hospital.service.EmployeeService;
import com.hospital.enums.Category;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
@Tag(name = "Employee Management", description = "Endpoints for managing employees")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final PagedResourcesAssembler<Employee> pagedResourcesAssembler;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Get all employees (paginated)",
        description = "Returns a paginated list of all employees with optional filtering and sorting"
    )
    public ResponseEntity<PagedModel<EntityModel<Employee>>> getAllEmployees(
            @Parameter(description = "Category filter (DOCTOR, NURSE, etc.)")
            @RequestParam(required = false) Category category,
            
            @Parameter(description = "Search term (searches firstName, lastName)")
            @RequestParam(required = false) String search,
            
            @Parameter(description = "Pagination and sorting parameters")
            @PageableDefault(size = 20, sort = "firstName") Pageable pageable) {
        
        Page<Employee> employees;
        
        if (category != null) {
            employees = employeeService.getEmployeesByCategory(category, pageable);
        } else if (search != null && !search.isBlank()) {
            employees = employeeService.searchEmployees(search, pageable);
        } else {
            employees = employeeService.getAllEmployees(pageable);
        }
        
        PagedModel<EntityModel<Employee>> pagedModel = pagedResourcesAssembler.toModel(employees);
        
        return ResponseEntity.ok(pagedModel);
    }
}
```

**File**: `src/main/java/com/hospital/controller/PatientController.java`

```java
package com.hospital.controller;

import com.hospital.model.Patient;
import com.hospital.service.PatientService;
import com.hospital.enums.BloodGroup;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/patients")
@RequiredArgsConstructor
@Tag(name = "Patient Management", description = "Endpoints for managing patients")
public class PatientController {

    private final PatientService patientService;
    private final PagedResourcesAssembler<Patient> pagedResourcesAssembler;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'RECEPTIONIST')")
    @Operation(
        summary = "Get all patients (paginated)",
        description = "Returns a paginated list of all patients with optional filtering and sorting"
    )
    public ResponseEntity<PagedModel<EntityModel<Patient>>> getAllPatients(
            @Parameter(description = "Blood group filter")
            @RequestParam(required = false) BloodGroup bloodGroup,
            
            @Parameter(description = "Search term (name or phone)")
            @RequestParam(required = false) String search,
            
            @Parameter(description = "Pagination parameters (page, size, sort)")
            @PageableDefault(size = 20, sort = "firstName") Pageable pageable) {
        
        Page<Patient> patients;
        
        if (bloodGroup != null) {
            patients = patientService.getPatientsByBloodGroup(bloodGroup, pageable);
        } else if (search != null && !search.isBlank()) {
            patients = patientService.searchPatients(search, pageable);
        } else {
            patients = patientService.getAllPatients(pageable);
        }
        
        PagedModel<EntityModel<Patient>> pagedModel = pagedResourcesAssembler.toModel(patients);
        
        return ResponseEntity.ok(pagedModel);
    }
}
```

**File**: `src/main/java/com/hospital/controller/DrugController.java`

```java
package com.hospital.controller;

import com.hospital.model.Drug;
import com.hospital.service.DrugService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/drugs")
@RequiredArgsConstructor
public class DrugController {

    private final DrugService drugService;
    private final PagedResourcesAssembler<Drug> pagedResourcesAssembler;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    @Operation(
        summary = "Get all drugs (paginated)",
        description = "Returns a paginated list of drugs with optional low stock filter"
    )
    public ResponseEntity<PagedModel<EntityModel<Drug>>> getAllDrugs(
            @Parameter(description = "Filter by low stock (quantity <= 50)")
            @RequestParam(required = false, defaultValue = "false") boolean lowStock,
            
            @Parameter(description = "Search term (drug name)")
            @RequestParam(required = false) String search,
            
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        
        Page<Drug> drugs;
        
        if (lowStock) {
            drugs = drugService.getLowStockDrugs(50, pageable);
        } else if (search != null && !search.isBlank()) {
            drugs = drugService.searchDrugs(search, pageable);
        } else {
            drugs = drugService.getAllDrugs(pageable);
        }
        
        PagedModel<EntityModel<Drug>> pagedModel = pagedResourcesAssembler.toModel(drugs);
        
        return ResponseEntity.ok(pagedModel);
    }
}
```

### Step 5: Create Pagination Helper Tests

**File**: `src/test/java/com/hospital/controller/EmployeeControllerPaginationTest.java`

```java
package com.hospital.controller;

import com.hospital.model.Employee;
import com.hospital.service.EmployeeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.*;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class EmployeeControllerPaginationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmployeeService employeeService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void testDefaultPagination() throws Exception {
        // Arrange
        List<Employee> employees = createTestEmployees(20);
        Page<Employee> page = new PageImpl<>(employees, PageRequest.of(0, 20), 100);
        when(employeeService.getAllEmployees(any(Pageable.class))).thenReturn(page);

        // Act & Assert
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(100))
                .andExpect(jsonPath("$.page.totalPages").value(5))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(20));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testCustomPageSize() throws Exception {
        // Arrange
        List<Employee> employees = createTestEmployees(50);
        Page<Employee> page = new PageImpl<>(employees, PageRequest.of(0, 50), 100);
        when(employeeService.getAllEmployees(any(Pageable.class))).thenReturn(page);

        // Act & Assert
        mockMvc.perform(get("/api/employees?size=50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(50))
                .andExpect(jsonPath("$.content.length()").value(50));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testMaxPageSizeEnforced() throws Exception {
        // Arrange
        List<Employee> employees = createTestEmployees(100);
        Page<Employee> page = new PageImpl<>(employees, PageRequest.of(0, 100), 1000);
        when(employeeService.getAllEmployees(any(Pageable.class))).thenReturn(page);

        // Act & Assert (size=1000 should be capped to 100)
        mockMvc.perform(get("/api/employees?size=1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(100))
                .andExpect(jsonPath("$.content.length()").value(100));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testEmptyPageReturns200() throws Exception {
        // Arrange
        Page<Employee> emptyPage = new PageImpl<>(List.of(), PageRequest.of(999, 20), 100);
        when(employeeService.getAllEmployees(any(Pageable.class))).thenReturn(emptyPage);

        // Act & Assert
        mockMvc.perform(get("/api/employees?page=999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.page.number").value(999));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testSortingWorks() throws Exception {
        // Arrange
        List<Employee> employees = createTestEmployees(20);
        Page<Employee> page = new PageImpl<>(employees, 
            PageRequest.of(0, 20, Sort.by("firstName").ascending()), 100);
        when(employeeService.getAllEmployees(any(Pageable.class))).thenReturn(page);

        // Act & Assert
        mockMvc.perform(get("/api/employees?sort=firstName,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].firstName").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testHATEOASLinksPresent() throws Exception {
        // Arrange
        List<Employee> employees = createTestEmployees(20);
        Page<Employee> page = new PageImpl<>(employees, PageRequest.of(1, 20), 100);
        when(employeeService.getAllEmployees(any(Pageable.class))).thenReturn(page);

        // Act & Assert
        mockMvc.perform(get("/api/employees?page=1&size=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self").exists())
                .andExpect(jsonPath("$._links.first").exists())
                .andExpect(jsonPath("$._links.prev").exists())
                .andExpect(jsonPath("$._links.next").exists())
                .andExpect(jsonPath("$._links.last").exists());
    }

    private List<Employee> createTestEmployees(int count) {
        return List.of(new Employee(), new Employee());  // Simplified for brevity
    }
}
```

### Step 6: Update Swagger Configuration

**File**: `src/main/java/com/hospital/config/SwaggerConfig.java`

Add pagination examples:

```java
@Bean
public OpenAPI customOpenAPI() {
    return new OpenAPI()
        .info(new Info()
            .title("Hospital Management System API")
            .version("1.0.0")
            .description("RESTful API with pagination support\n\n" +
                "**Pagination Parameters:**\n" +
                "- `page`: Page number (zero-indexed, default: 0)\n" +
                "- `size`: Items per page (default: 20, max: 100)\n" +
                "- `sort`: Sort field and direction (e.g., 'firstName,asc')\n\n" +
                "**Example Requests:**\n" +
                "- First page: `GET /api/employees?page=0&size=20`\n" +
                "- Sorted: `GET /api/employees?sort=firstName,asc&sort=lastName,asc`\n" +
                "- Filtered: `GET /api/drugs?lowStock=true&page=0&size=50`"));
}
```

---

## Testing Requirements

### Performance Tests

```java
@Test
void testPaginationPerformance() {
    // Without pagination: 2000ms for 500 employees
    long startNoPagination = System.currentTimeMillis();
    List<Employee> allEmployees = employeeRepository.findAll();
    long timeNoPagination = System.currentTimeMillis() - startNoPagination;
    
    // With pagination: <400ms for 20 employees
    long startWithPagination = System.currentTimeMillis();
    Page<Employee> pagedEmployees = employeeRepository.findAll(
        PageRequest.of(0, 20)
    );
    long timeWithPagination = System.currentTimeMillis() - startWithPagination;
    
    assertThat(timeWithPagination).isLessThan(400);
    assertThat(timeWithPagination).isLessThan(timeNoPagination / 5);  // 80% faster
}
```

---

## Rollback Plan

### If Pagination Breaks Clients

1. **Create v1 (non-paginated) and v2 (paginated) endpoints**
   ```java
   // Legacy endpoint (deprecated)
   @GetMapping("/v1/employees")
   public List<Employee> getAllEmployeesV1() {
       return employeeService.getAllEmployeesList();
   }
   
   // New paginated endpoint
   @GetMapping("/v2/employees")
   public PagedModel<Employee> getAllEmployeesV2(Pageable pageable) {
       return employeeService.getAllEmployees(pageable);
   }
   ```

2. **Gradually migrate clients to v2**

3. **Deprecate and remove v1 after 6 months**

---

## Definition of Done

### Code Quality
- [ ] All 11 list endpoints support pagination
- [ ] Repository layer uses Page<T> return type
- [ ] Service layer uses Page<T> return type
- [ ] Controller layer returns PagedModel<EntityModel<T>>
- [ ] Default page size is 20
- [ ] Maximum page size enforced (100)
- [ ] HATEOAS links generated correctly

### Testing
- [ ] Unit tests for all paginated endpoints
- [ ] Integration tests pass
- [ ] Performance tests show 80% improvement
- [ ] Empty page returns 200 OK
- [ ] Sorting works correctly
- [ ] Filtering with pagination works

### Documentation
- [ ] Swagger/OpenAPI documents pagination parameters
- [ ] API examples show pagination usage
- [ ] Migration guide for clients created

### Performance
- [ ] Paginated endpoints respond in < 400ms
- [ ] Database queries use LIMIT/OFFSET
- [ ] No N+1 query issues

### Acceptance
- [ ] All acceptance criteria pass
- [ ] Performance team approves
- [ ] API consumers notified of changes

---

## Business Value

1. **Performance**: 80% faster response times (2s → 400ms)
2. **Scalability**: Supports 10x more concurrent users
3. **User Experience**: Instant page loads (20 records vs 5000)
4. **Database Load**: 95% reduction in database load
5. **Cost Savings**: $500/month database costs (smaller queries)

---

## References

- [Spring Data Pagination](https://docs.spring.io/spring-data/rest/docs/current/reference/html/#paging-and-sorting)
- [HATEOAS with Spring](https://spring.io/guides/gs/rest-hateoas/)
- [API Pagination Best Practices](https://www.moesif.com/blog/technical/api-design/REST-API-Design-Filtering-Sorting-and-Pagination/)

---

**Story Status**: READY FOR IMPLEMENTATION
**Last Updated**: 2025-10-13
**Estimated Completion**: 6 hours
