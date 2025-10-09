# HMS-INF-008: API Documentation Setup

## Story Information

- **Story ID:** HMS-INF-008
- **Title:** OpenAPI/Swagger API Documentation Setup
- **Module:** Infrastructure
- **Phase:** 1 (Foundation Setup)
- **Priority:** High
- **Estimated Effort:** 3 hours
- **Dependencies:** HMS-INF-001 (Spring Boot Project Setup)

## Description

As an API consumer (frontend developer or external integrator), I want comprehensive, interactive API documentation, so that I can understand and test all available endpoints without reading source code.

## Current State (Legacy Code)

The legacy Java EE application has no API documentation:
- No endpoint documentation
- No request/response examples
- No way to test APIs without Postman collections
- Parameter requirements unclear
- Error response formats undocumented

## Target State

### SpringDoc OpenAPI Configuration

```java
package com.hospital.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenAPIConfig {

    @Value("${hospital.api.version}")
    private String apiVersion;

    @Value("${hospital.api.server.url}")
    private String serverUrl;

    @Bean
    public OpenAPI hospitalManagementAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Hospital Management System API")
                        .description("RESTful API for Hospital Management System - Employee, Patient, Pharmacy, Clinical, and Billing Management")
                        .version(apiVersion)
                        .contact(new Contact()
                                .name("Hospital IT Department")
                                .email("it@hospital.com")
                                .url("https://hospital.example.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0.html")))
                .servers(List.of(
                        new Server()
                                .url(serverUrl)
                                .description("Development Server"),
                        new Server()
                                .url("https://api.hospital.example.com")
                                .description("Production Server")))
                .addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"))
                .components(new io.swagger.v3.oas.models.Components()
                        .addSecuritySchemes("Bearer Authentication",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Enter JWT token obtained from /api/auth/login")));
    }
}
```

### Example Controller with OpenAPI Annotations

```java
package com.hospital.module.employee.controller;

import com.hospital.common.dto.ErrorResponse;
import com.hospital.module.employee.dto.CreateEmployeeRequest;
import com.hospital.module.employee.dto.EmployeeDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
@Tag(name = "Employee Management", description = "APIs for managing hospital employees (Doctors, Nurses, Pharmacists, etc.)")
@SecurityRequirement(name = "Bearer Authentication")
public class EmployeeController {

    private final EmployeeManagementService employeeService;

    @Operation(
            summary = "Create a new employee",
            description = "Creates a new employee record with personal details, qualifications, and work experience. Requires ADMIN role."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Employee created successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = EmployeeDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid input data",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Unauthorized - Invalid or missing JWT token"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Forbidden - User does not have ADMIN role"
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Conflict - Employee with email or username already exists",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EmployeeDTO> createEmployee(
            @Parameter(description = "Employee creation request with personal details, qualifications, and work experience", required = true)
            @Valid @RequestBody CreateEmployeeRequest request) {
        EmployeeDTO created = employeeService.createEmployee(request, getCurrentUsername());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @Operation(
            summary = "Get employee by ID",
            description = "Retrieves detailed information about a specific employee including qualifications and work experience"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Employee found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = EmployeeDTO.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Employee not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping("/{id}")
    public ResponseEntity<EmployeeDTO> getEmployee(
            @Parameter(description = "Employee ID", example = "1", required = true)
            @PathVariable Long id) {
        EmployeeDTO employee = employeeService.getEmployeeById(id);
        return ResponseEntity.ok(employee);
    }

    @Operation(
            summary = "List all employees",
            description = "Retrieves paginated list of all employees with optional filtering by role and category"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Employees retrieved successfully"
            )
    })
    @GetMapping
    public ResponseEntity<Page<EmployeeDTO>> listEmployees(
            @Parameter(description = "Employee type filter (Doctor, Nurse, Pharmacist, etc.)")
            @RequestParam(required = false) String employeeType,
            @Parameter(description = "Category ID filter")
            @RequestParam(required = false) Long categoryId,
            @Parameter(description = "Pagination parameters")
            Pageable pageable) {
        Page<EmployeeDTO> employees = employeeService.listEmployees(employeeType, categoryId, pageable);
        return ResponseEntity.ok(employees);
    }

    private String getCurrentUsername() {
        // Extract from SecurityContext
        return "admin"; // Simplified for example
    }
}
```

### DTO with Schema Annotations

```java
package com.hospital.module.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request object for creating a new employee")
public class CreateEmployeeRequest {

    @Schema(description = "Employee's first name", example = "John", required = true)
    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name must not exceed 100 characters")
    private String firstName;

    @Schema(description = "Employee's father name", example = "Michael", required = true)
    @NotBlank(message = "Father name is required")
    @Size(max = 100)
    private String fatherName;

    @Schema(description = "Employee's family name", example = "Doe", required = true)
    @NotBlank(message = "Family name is required")
    @Size(max = 100)
    private String familyName;

    @Schema(description = "Unique username for login", example = "johndoe", required = true)
    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50)
    private String username;

    @Schema(description = "Unique email address", example = "john.doe@hospital.com", required = true)
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @Schema(description = "Password (minimum 8 characters)", example = "SecurePass123", required = true)
    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    @Schema(description = "Date of birth", example = "1990-05-15", required = true)
    @NotNull(message = "Date of birth is required")
    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    @Schema(description = "Phone number", example = "1234567890", required = true)
    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Invalid phone number")
    private String phone;

    @Schema(description = "Residential address", example = "123 Main St, City, State", required = true)
    @NotBlank(message = "Address is required")
    private String address;

    @Schema(description = "Gender", example = "Male", allowableValues = {"Male", "Female", "Other"}, required = true)
    @NotBlank(message = "Gender is required")
    @Pattern(regexp = "^(Male|Female|Other)$")
    private String gender;

    @Schema(description = "Employee type/role", example = "Doctor",
            allowableValues = {"Doctor", "Nurse", "Pharmacist", "Receptionist", "Accountant", "Lab", "Xray", "Admin"},
            required = true)
    @NotBlank(message = "Employee type is required")
    private String employeeType;

    @Schema(description = "Category ID", example = "1", required = true)
    @NotNull(message = "Category ID is required")
    private Long categoryId;

    @Schema(description = "Base64 encoded profile photo", example = "data:image/png;base64,iVBORw0KGgo...")
    private String photo;

    @Schema(description = "List of qualifications")
    private List<QualificationDTO> qualifications;

    @Schema(description = "List of work experiences")
    private List<WorkExperienceDTO> workExperiences;
}
```

### Application Properties

```properties
# application.yml
hospital:
  api:
    version: 1.0.0
    server:
      url: http://localhost:8080

springdoc:
  api-docs:
    path: /api-docs
    enabled: true
  swagger-ui:
    path: /swagger-ui.html
    enabled: true
    operations-sorter: method
    tags-sorter: alpha
    display-request-duration: true
    default-models-expand-depth: 3
    default-model-expand-depth: 3
  show-actuator: false
  paths-to-match: /api/**
  packages-to-scan: com.hospital.module
```

## Acceptance Criteria

### 1. Swagger UI Accessibility

**GIVEN** application is running
**WHEN** I navigate to http://localhost:8080/swagger-ui.html
**THEN** Swagger UI should load successfully
**AND** display "Hospital Management System API" title
**AND** show all API endpoints grouped by tags

### 2. OpenAPI JSON Specification

**GIVEN** application is running
**WHEN** I access http://localhost:8080/api-docs
**THEN** OpenAPI 3.0 JSON specification should be returned
**AND** contain all endpoints with request/response schemas
**AND** be valid according to OpenAPI 3.0 spec

### 3. API Endpoint Organization

**GIVEN** Swagger UI is open
**WHEN** I view the API list
**THEN** endpoints should be grouped by tags:
- Employee Management
- Patient Management
- Drug Management
- Clinical Management
- Room Management
- Billing Management
- Messaging
**AND** each tag should have a clear description

### 4. Authentication Documentation

**GIVEN** Swagger UI is open
**WHEN** I view any protected endpoint
**THEN** it should show lock icon indicating authentication required
**AND** I should see "Bearer Authentication" in security schemes
**AND** instructions for obtaining JWT token should be visible

### 5. Try It Out Functionality

**GIVEN** I have a valid JWT token
**WHEN** I click "Authorize" button and enter token
**AND** click "Try it out" on any endpoint
**THEN** I should be able to execute the request
**AND** see the actual response with status code
**AND** view response headers

### 6. Request Schema Documentation

**GIVEN** I view a POST or PUT endpoint
**WHEN** I expand the request body section
**THEN** I should see:
- Complete JSON schema
- Required fields marked
- Field descriptions
- Example values
- Validation rules (min/max length, patterns)

### 7. Response Schema Documentation

**GIVEN** I view any endpoint
**WHEN** I expand response sections (200, 400, 404, etc.)
**THEN** each response should show:
- HTTP status code
- Description of when this response occurs
- Response schema with example
- All possible fields

### 8. Validation Error Examples

**GIVEN** I view Create Employee endpoint
**WHEN** I look at 400 Bad Request response
**THEN** it should show ErrorResponse schema
**AND** include example with validation error structure:
```json
{
  "timestamp": "2025-01-09T10:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "errors": [
    {
      "field": "email",
      "message": "Email must be valid"
    }
  ]
}
```

### 9. Enum Documentation

**GIVEN** a field has restricted values (e.g., employeeType)
**WHEN** I view the schema
**THEN** all allowed values should be listed
**AND** example should use one of the allowed values

### 10. Pagination Parameters

**GIVEN** an endpoint supports pagination
**WHEN** I view the parameters
**THEN** I should see:
- page (default: 0)
- size (default: 20)
- sort (optional, example: "firstName,asc")
**AND** descriptions for each parameter

### 11. API Versioning Visibility

**GIVEN** API is versioned (e.g., /api/v1/)
**WHEN** I view Swagger UI
**THEN** version should be displayed in API title
**AND** base path should show /api/v1

### 12. Code Generation Support

**GIVEN** OpenAPI specification is accessible
**WHEN** I use code generator tool (openapi-generator)
**THEN** client code should be generated successfully
**AND** contain all DTOs and API methods
**AND** compile without errors

### 13. Documentation Completeness

**GIVEN** all controllers are annotated
**WHEN** I review Swagger UI
**THEN** every endpoint should have:
- Summary (one-line description)
- Description (detailed explanation)
- Parameter descriptions
- Response descriptions
- Example values

### 14. Error Response Consistency

**GIVEN** multiple endpoints
**WHEN** I view error responses (400, 401, 403, 404, 409, 500)
**THEN** all should use consistent ErrorResponse schema
**AND** include timestamp, status, error, message fields

### 15. Export OpenAPI Spec

**GIVEN** Swagger UI is open
**WHEN** I click "Download" button
**THEN** I should be able to download:
- OpenAPI 3.0 JSON specification
- OpenAPI 3.0 YAML specification
**AND** use it to import into Postman or Insomnia

## Technical Implementation

### Maven Dependencies

```xml
<dependencies>
    <!-- SpringDoc OpenAPI -->
    <dependency>
        <groupId>org.springdoc</groupId>
        <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
        <version>2.3.0</version>
    </dependency>

    <!-- For authentication documentation -->
    <dependency>
        <groupId>org.springdoc</groupId>
        <artifactId>springdoc-openapi-security</artifactId>
        <version>1.7.0</version>
    </dependency>
</dependencies>
```

### Custom Operation Customizer

```java
@Component
public class CustomOperationCustomizer implements OperationCustomizer {

    @Override
    public Operation customize(Operation operation, HandlerMethod handlerMethod) {
        // Add common error responses to all endpoints
        ApiResponses apiResponses = operation.getResponses();

        if (!apiResponses.containsKey("500")) {
            ApiResponse response500 = new ApiResponse()
                    .description("Internal Server Error")
                    .content(new Content()
                            .addMediaType("application/json",
                                    new MediaType().schema(new Schema().$ref("#/components/schemas/ErrorResponse"))));
            apiResponses.addApiResponse("500", response500);
        }

        return operation;
    }
}
```

## Business Rules to Preserve

1. **Complete Documentation:** Every public endpoint must be documented
2. **Authentication Clarity:** Protected endpoints must show security requirements
3. **Example Values:** All DTOs must have realistic example values
4. **Error Documentation:** All possible error responses must be documented
5. **Validation Rules:** All input validation rules must be visible in documentation

## Testing Requirements

```bash
# Test Swagger UI accessibility
curl http://localhost:8080/swagger-ui.html
# Expected: HTML page loads

# Test OpenAPI JSON endpoint
curl http://localhost:8080/api-docs | jq .
# Expected: Valid JSON with "openapi": "3.0.1"

# Test authentication in Swagger UI
1. Start application
2. Open http://localhost:8080/swagger-ui.html
3. Click "Authorize"
4. Enter JWT token
5. Try executing an endpoint
# Expected: Request includes Authorization header

# Validate OpenAPI spec
npm install -g @apidevtools/swagger-cli
swagger-cli validate http://localhost:8080/api-docs
# Expected: Specification is valid
```

## Rollback Plan

1. **Remove SpringDoc dependency:**
   ```xml
   <!-- Comment out in pom.xml -->
   <!-- <dependency>
       <groupId>org.springdoc</groupId>
       <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
   </dependency> -->
   ```

2. **Remove annotations:**
   - Keep @RestController, @RequestMapping
   - Remove @Tag, @Operation, @ApiResponse annotations
   - Application still functions, just without documentation

3. **Disable Swagger UI:**
   ```properties
   springdoc.swagger-ui.enabled=false
   springdoc.api-docs.enabled=false
   ```

## Definition of Done

- [ ] SpringDoc OpenAPI dependency added
- [ ] OpenAPIConfig class created
- [ ] application.properties configured for Swagger UI
- [ ] Swagger UI accessible at /swagger-ui.html
- [ ] OpenAPI JSON accessible at /api-docs
- [ ] All controllers annotated with @Tag
- [ ] All endpoints annotated with @Operation
- [ ] All request DTOs annotated with @Schema
- [ ] All response codes documented with @ApiResponse
- [ ] Authentication documented with @SecurityRequirement
- [ ] "Try it out" functionality working
- [ ] Example values provided for all DTOs
- [ ] Error responses documented consistently
- [ ] README updated with API documentation link
- [ ] Team trained on using Swagger UI
- [ ] OpenAPI spec validated with swagger-cli
- [ ] Postman collection generated from OpenAPI spec
- [ ] Documentation reviewed by frontend team
