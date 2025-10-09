# HMS-INF-003: Global Exception Handling Framework

## Story Information

- **Story ID:** HMS-INF-003
- **Title:** Implement Global Exception Handling with @ControllerAdvice
- **Module:** Infrastructure
- **Phase:** 1 (Foundation & Setup)
- **Priority:** High
- **Estimated Effort:** 4 hours
- **Dependencies:** HMS-INF-001

## Description

As a developer, I want to implement a global exception handling framework using Spring's @ControllerAdvice, so that all API errors are handled consistently and return meaningful error responses instead of the legacy pattern of redirecting to JSP error pages.

## Current State

- Exceptions caught in try-catch blocks within Listener classes
- Error handling via JSP redirects (e.g., `response.sendRedirect("empmgmt.jsp?error=true")`)
- No consistent error response format
- Stack traces printed to console
- No proper HTTP status codes for different error types

## Target State

- Centralized exception handling with @ControllerAdvice
- Consistent JSON error response format
- Proper HTTP status codes (400, 404, 409, 500)
- Custom exception classes for business logic errors
- Validation error handling for DTOs
- Security exception handling

## Acceptance Criteria

1. **GIVEN** any controller throws an exception
   **WHEN** the exception is caught by @ControllerAdvice
   **THEN** it should return a consistent JSON error response

2. **GIVEN** a resource is not found (e.g., employee, patient)
   **WHEN** ResourceNotFoundException is thrown
   **THEN** HTTP 404 response should be returned

3. **GIVEN** a duplicate record attempt (e.g., duplicate email)
   **WHEN** DuplicateResourceException is thrown
   **THEN** HTTP 409 (Conflict) response should be returned

4. **GIVEN** validation fails on DTO
   **WHEN** @Valid annotation triggers MethodArgumentNotValidException
   **THEN** HTTP 400 response should be returned with field-level errors

5. **GIVEN** an unexpected system error occurs
   **WHEN** any unhandled exception is thrown
   **THEN** HTTP 500 response should be returned without exposing internals

## Technical Implementation

### Error Response DTO
```java
package com.hospital.common.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime timestamp;

    private int status;
    private String error;
    private String message;
    private String path;
    private List<FieldError> fieldErrors;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class FieldError {
        private String field;
        private String message;
        private Object rejectedValue;
    }
}
```

### Custom Exception Classes
```java
package com.hospital.common.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String resourceName, String fieldName, Object fieldValue) {
        super(String.format("%s not found with %s: '%s'", resourceName, fieldName, fieldValue));
    }
}

public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String resourceName, String fieldName, Object fieldValue) {
        super(String.format("%s already exists with %s: '%s'", resourceName, fieldName, fieldValue));
    }
}

public class BusinessRuleViolationException extends RuntimeException {
    public BusinessRuleViolationException(String message) {
        super(message);
    }
}

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String drugName, int available, int requested) {
        super(String.format("Insufficient stock for drug '%s'. Available: %d, Requested: %d",
                           drugName, available, requested));
    }
}
```

### Global Exception Handler
```java
package com.hospital.common.exception;

import com.hospital.common.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(
            ResourceNotFoundException ex, WebRequest request) {

        log.error("Resource not found: {}", ex.getMessage());

        ErrorResponse errorResponse = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.NOT_FOUND.value())
                .error(HttpStatus.NOT_FOUND.getReasonPhrase())
                .message(ex.getMessage())
                .path(request.getDescription(false).replace("uri=", ""))
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateResource(
            DuplicateResourceException ex, WebRequest request) {

        log.error("Duplicate resource: {}", ex.getMessage());

        ErrorResponse errorResponse = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.CONFLICT.value())
                .error(HttpStatus.CONFLICT.getReasonPhrase())
                .message(ex.getMessage())
                .path(request.getDescription(false).replace("uri=", ""))
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(BusinessRuleViolationException.class)
    public ResponseEntity<ErrorResponse> handleBusinessRuleViolation(
            BusinessRuleViolationException ex, WebRequest request) {

        log.error("Business rule violation: {}", ex.getMessage());

        ErrorResponse errorResponse = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message(ex.getMessage())
                .path(request.getDescription(false).replace("uri=", ""))
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientStock(
            InsufficientStockException ex, WebRequest request) {

        log.error("Insufficient stock: {}", ex.getMessage());

        ErrorResponse errorResponse = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message(ex.getMessage())
                .path(request.getDescription(false).replace("uri=", ""))
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(
            MethodArgumentNotValidException ex, WebRequest request) {

        List<ErrorResponse.FieldError> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> new ErrorResponse.FieldError(
                        error.getField(),
                        error.getDefaultMessage(),
                        error.getRejectedValue()
                ))
                .collect(Collectors.toList());

        log.error("Validation failed: {} errors", fieldErrors.size());

        ErrorResponse errorResponse = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Validation failed")
                .path(request.getDescription(false).replace("uri=", ""))
                .fieldErrors(fieldErrors)
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationException(
            AuthenticationException ex, WebRequest request) {

        log.error("Authentication failed: {}", ex.getMessage());

        ErrorResponse errorResponse = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.UNAUTHORIZED.value())
                .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                .message("Invalid credentials")
                .path(request.getDescription(false).replace("uri=", ""))
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException ex, WebRequest request) {

        log.error("Access denied: {}", ex.getMessage());

        ErrorResponse errorResponse = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.FORBIDDEN.value())
                .error(HttpStatus.FORBIDDEN.getReasonPhrase())
                .message("You don't have permission to access this resource")
                .path(request.getDescription(false).replace("uri=", ""))
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGlobalException(
            Exception ex, WebRequest request) {

        log.error("Unexpected error occurred", ex);

        ErrorResponse errorResponse = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
                .message("An unexpected error occurred. Please contact support.")
                .path(request.getDescription(false).replace("uri=", ""))
                .build();

        return new ResponseEntity<>(errorResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
```

## Business Rules to Preserve

- All business rule violations must be caught and reported with appropriate messages
- Stock validation for drug sales must be enforced (quantity check)
- Duplicate email detection must be maintained
- All errors must be logged for audit purposes

## Testing Requirements

### Unit Tests

1. **Exception Handler Tests**
   ```java
   @WebMvcTest
   class GlobalExceptionHandlerTest {

       @Autowired
       private MockMvc mockMvc;

       @MockBean
       private EmployeeService employeeService;

       @Test
       void shouldReturn404WhenResourceNotFound() throws Exception {
           when(employeeService.getById(999L))
               .thenThrow(new ResourceNotFoundException("Employee", "id", 999L));

           mockMvc.perform(get("/api/employees/999"))
                  .andExpect(status().isNotFound())
                  .andExpect(jsonPath("$.status").value(404))
                  .andExpect(jsonPath("$.message").exists())
                  .andExpect(jsonPath("$.timestamp").exists());
       }

       @Test
       void shouldReturn409WhenDuplicateResource() throws Exception {
           CreateEmployeeRequest request = new CreateEmployeeRequest();
           request.setEmail("test@test.com");

           when(employeeService.create(any()))
               .thenThrow(new DuplicateResourceException("Employee", "email", "test@test.com"));

           mockMvc.perform(post("/api/employees")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(request)))
                  .andExpect(status().isConflict())
                  .andExpect(jsonPath("$.status").value(409));
       }

       @Test
       void shouldReturn400WhenValidationFails() throws Exception {
           CreateEmployeeRequest request = new CreateEmployeeRequest();
           // Leave required fields empty

           mockMvc.perform(post("/api/employees")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(objectMapper.writeValueAsString(request)))
                  .andExpect(status().isBadRequest())
                  .andExpect(jsonPath("$.fieldErrors").isArray())
                  .andExpect(jsonPath("$.fieldErrors.length()").value(greaterThan(0)));
       }

       @Test
       void shouldReturn500ForUnexpectedErrors() throws Exception {
           when(employeeService.getById(1L))
               .thenThrow(new RuntimeException("Database connection lost"));

           mockMvc.perform(get("/api/employees/1"))
                  .andExpect(status().isInternalServerError())
                  .andExpect(jsonPath("$.status").value(500))
                  .andExpect(jsonPath("$.message").value(containsString("unexpected error")));
       }
   }
   ```

### Test Coverage Target
- 100% coverage for GlobalExceptionHandler
- All exception types tested

## Rollback Plan

1. If global exception handling causes issues:
   - Disable @RestControllerAdvice temporarily
   - Add @Profile("!rollback") to GlobalExceptionHandler
   - Return to controller-level exception handling

2. If error response format is incompatible with frontend:
   - Modify ErrorResponse structure
   - Maintain backward compatibility with query parameter approach

## Definition of Done

- [ ] ErrorResponse DTO created with consistent structure
- [ ] All custom exception classes created
- [ ] GlobalExceptionHandler implemented with @RestControllerAdvice
- [ ] All exception types handled (404, 409, 400, 401, 403, 500)
- [ ] Unit tests pass with 100% coverage
- [ ] Exception handler tested with MockMvc
- [ ] Error logging verified
- [ ] Documentation updated with error response examples
- [ ] Code reviewed and approved
