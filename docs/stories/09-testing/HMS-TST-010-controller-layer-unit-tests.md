# HMS-TST-010: Controller Layer Unit Tests

## Story Information

- **Story ID:** HMS-TST-010
- **Title:** REST Controller Unit Testing with MockMvc
- **Module:** Testing - Controller Layer
- **Phase:** 9 (Testing)
- **Priority:** HIGH
- **Estimated Effort:** 12 hours
- **Dependencies:**
  - HMS-TST-007 (Unit Test Coverage Strategy)
  - HMS-CTL-001 through HMS-CTL-015 (All Controller Stories)

## User Story

**As a** Backend Developer
**I want** comprehensive unit tests for all REST controllers using MockMvc
**So that** I can verify HTTP endpoints, request validation, and response formatting without starting the server

## Target: 80%+ Controller Layer Coverage

### Controllers to Test (8 Total)

1. EmployeeController - Employee management endpoints
2. PatientController - Patient management endpoints
3. DrugController - Drug inventory endpoints
4. RoomController - Room management endpoints
5. BookBedController - Bed booking endpoints
6. DiseaseController - Disease tracking endpoints
7. MessageController - Messaging system endpoints
8. BillingController - Billing and payments endpoints

## Test Approach: @WebMvcTest

```java
@WebMvcTest(EmployeeController.class)
@Import(SecurityConfig.class)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmployeeManagementService employeeService;

    @MockBean
    private JwtTokenProvider tokenProvider;

    @Test
    @WithMockUser(roles = "ADMIN")
    void createEmployee_WithValidRequest_ShouldReturn201Created() throws Exception {
        // Arrange
        CreateEmployeeRequest request = TestDataBuilder.validEmployeeRequest();
        EmployeeDTO response = TestDataBuilder.employeeDTO();

        when(employeeService.createEmployee(any(), anyString())).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/api/v1/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(response.getId()))
                .andExpect(jsonPath("$.email").value(response.getEmail()))
                .andExpect(header().exists("Location"));

        verify(employeeService).createEmployee(any(CreateEmployeeRequest.class), anyString());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createEmployee_WithInvalidEmail_ShouldReturn400BadRequest() throws Exception {
        // Arrange
        CreateEmployeeRequest request = TestDataBuilder.validEmployeeRequest();
        request.setEmail("invalid-email"); // Invalid format

        // Act & Assert
        mockMvc.perform(post("/api/v1/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("email"))
                .andExpect(jsonPath("$.errors[0].message").value("Email must be valid"));

        verify(employeeService, never()).createEmployee(any(), anyString());
    }

    @Test
    void createEmployee_WithoutAuthentication_ShouldReturn401Unauthorized() throws Exception {
        // Arrange
        CreateEmployeeRequest request = TestDataBuilder.validEmployeeRequest();

        // Act & Assert
        mockMvc.perform(post("/api/v1/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "DOCTOR")
    void createEmployee_WithWrongRole_ShouldReturn403Forbidden() throws Exception {
        // Arrange
        CreateEmployeeRequest request = TestDataBuilder.validEmployeeRequest();

        // Act & Assert
        mockMvc.perform(post("/api/v1/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getEmployee_WhenExists_ShouldReturn200OK() throws Exception {
        // Arrange
        EmployeeDTO response = TestDataBuilder.employeeDTO();
        when(employeeService.getEmployee(1L)).thenReturn(response);

        // Act & Assert
        mockMvc.perform(get("/api/v1/employees/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.email").value(response.getEmail()));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getEmployee_WhenNotFound_ShouldReturn404NotFound() throws Exception {
        // Arrange
        when(employeeService.getEmployee(999L))
            .thenThrow(new ResourceNotFoundException("Employee", "id", 999L));

        // Act & Assert
        mockMvc.perform(get("/api/v1/employees/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Employee not found with id: '999'"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void listEmployees_WithPagination_ShouldReturnPagedResults() throws Exception {
        // Arrange
        Page<EmployeeDTO> page = new PageImpl<>(Arrays.asList(
            TestDataBuilder.employeeDTO(),
            TestDataBuilder.employeeDTO()
        ));
        when(employeeService.listEmployees(any(Pageable.class))).thenReturn(page);

        // Act & Assert
        mockMvc.perform(get("/api/v1/employees")
                .param("page", "0")
                .param("size", "10")
                .param("sort", "email,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isNotEmpty())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(10));
    }
}
```

## Acceptance Criteria

### 1. HTTP Method Mappings

**GIVEN** each controller endpoint
**WHEN** I test HTTP methods
**THEN** I must verify:
- POST /api/v1/employees → 201 Created
- GET /api/v1/employees/{id} → 200 OK or 404 Not Found
- PUT /api/v1/employees/{id} → 200 OK or 404 Not Found
- DELETE /api/v1/employees/{id} → 204 No Content or 404 Not Found
- GET /api/v1/employees → 200 OK with pagination

### 2. Request Validation

**GIVEN** invalid request payloads
**WHEN** I send requests
**THEN** I must verify 400 Bad Request with:
- Validation error messages
- Field names
- Constraint violations

### 3. Security Testing

**GIVEN** secured endpoints
**WHEN** I test access control
**THEN** I must verify:
- 401 Unauthorized without authentication
- 403 Forbidden with wrong role
- 200 OK with correct role

### 4. Exception Handling

**GIVEN** service layer exceptions
**WHEN** controller catches them
**THEN** I must verify correct HTTP status:
- ResourceNotFoundException → 404 Not Found
- DuplicateResourceException → 409 Conflict
- InsufficientStockException → 400 Bad Request
- BusinessRuleViolationException → 422 Unprocessable Entity

### 5. Response Format

**GIVEN** successful requests
**WHEN** I verify responses
**THEN** I must check:
- JSON structure
- Field names and types
- Null handling
- Date formatting (ISO-8601)
- Location header for created resources

### 6. Pagination

**GIVEN** list endpoints
**WHEN** I request paginated data
**THEN** I must verify:
- page, size, sort parameters accepted
- Response contains content, totalElements, totalPages
- Links to next/previous pages

## Business Rule Test Coverage

| Controller | Endpoint | Business Rule | Test Method |
|------------|----------|--------------|-------------|
| EmployeeController | POST /employees | Admin role required | `createEmployee_WithWrongRole_ShouldReturn403()` |
| DrugController | POST /drugs/sales | Stock validation | `sellDrug_WithInsufficientStock_ShouldReturn400()` |
| BookBedController | POST /bookings | Bed availability | `bookBed_WhenNoBeds_ShouldReturn422()` |
| PatientController | POST /patients | Phone uniqueness | `createPatient_WithDuplicatePhone_ShouldReturn409()` |
| BillingController | POST /billing/fees/{id} | Payment toggle | `checkFees_ShouldReturn200()` |

## Definition of Done

- [ ] All 8 controllers have unit tests with @WebMvcTest
- [ ] Each controller has 15-25 test methods
- [ ] All HTTP endpoints tested
- [ ] All HTTP status codes verified
- [ ] Request validation tested
- [ ] Security tested (authentication, authorization)
- [ ] Exception handling tested
- [ ] Response format verified
- [ ] Pagination tested where applicable
- [ ] Controller layer coverage >= 80%
- [ ] All tests pass without starting server
- [ ] Test execution time < 45 seconds

---

**Story Status:** READY FOR IMPLEMENTATION
**Created:** 2025-01-13
