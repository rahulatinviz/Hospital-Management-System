package com.hospital.common.exception;

import com.hospital.common.config.CorrelationIdFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration test for GlobalExceptionHandler
 *
 * Tests Story HMS-INF-003: Exception Handling Framework
 * Verifies proper HTTP status codes and error responses
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@WebMvcTest(
        controllers = GlobalExceptionHandlerTest.TestController.class,
        excludeAutoConfiguration = {
                DataSourceAutoConfiguration.class,
                HibernateJpaAutoConfiguration.class,
                org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration.class,
                SecurityAutoConfiguration.class
        },
        useDefaultFilters = false)
@Import({GlobalExceptionHandler.class, CorrelationIdFilter.class, GlobalExceptionHandlerTest.TestController.class})
@TestPropertySource(properties = {
        "spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false"
})
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    /**
     * Test ResourceNotFoundException returns 404
     */
    @Test
    void testResourceNotFoundException_Returns404() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/test/not-found"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    /**
     * Test DuplicateResourceException returns 409
     */
    @Test
    void testDuplicateResourceException_Returns409() throws Exception {
        mockMvc.perform(get("/test/duplicate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/test/duplicate"));
    }

    /**
     * Test BusinessRuleViolationException returns 400
     */
    @Test
    void testBusinessRuleViolationException_Returns400() throws Exception {
        mockMvc.perform(get("/test/business-rule"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/test/business-rule"));
    }

    /**
     * Test InsufficientStockException returns 400
     */
    @Test
    void testInsufficientStockException_Returns400() throws Exception {
        mockMvc.perform(get("/test/insufficient-stock"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/test/insufficient-stock"));
    }

    /**
     * Test MethodArgumentNotValidException returns 400 with field errors
     */
    @Test
    void testValidationException_Returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Validation failed for one or more fields"))
                .andExpect(jsonPath("$.fieldErrors").exists())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    /**
     * Test AuthenticationException returns 401
     */
    @Test
    void testAuthenticationException_Returns401() throws Exception {
        mockMvc.perform(get("/test/auth-error"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/test/auth-error"));
    }

    /**
     * Test AccessDeniedException returns 403
     */
    @Test
    void testAccessDeniedException_Returns403() throws Exception {
        mockMvc.perform(get("/test/access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("Access denied: You do not have permission to access this resource"))
                .andExpect(jsonPath("$.path").value("/test/access-denied"));
    }

    /**
     * Test generic Exception returns 500
     */
    @Test
    void testGenericException_Returns500() throws Exception {
        mockMvc.perform(get("/test/generic-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/test/generic-error"));
    }

    /**
     * Test that correlation ID is included in error response
     */
    @Test
    void testCorrelationIdIncludedInErrorResponse() throws Exception {
        String correlationId = "test-correlation-id";

        mockMvc.perform(get("/test/not-found")
                        .header("X-Correlation-ID", correlationId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.correlationId").value(correlationId));
    }

    /**
     * Test controller that throws various exceptions for testing
     */
    @RestController
    @RequestMapping("/test")
    @Validated
    static class TestController {

        @GetMapping("/not-found")
        public void throwResourceNotFoundException() {
            throw new ResourceNotFoundException("Test resource not found");
        }

        @GetMapping("/duplicate")
        public void throwDuplicateResourceException() {
            throw new DuplicateResourceException("Test duplicate resource");
        }

        @GetMapping("/business-rule")
        public void throwBusinessRuleViolationException() {
            throw new BusinessRuleViolationException("Test business rule violation");
        }

        @GetMapping("/insufficient-stock")
        public void throwInsufficientStockException() {
            throw new InsufficientStockException("Test drug", 10, 5);
        }

        @PostMapping("/validate")
        public void validateRequest(@Valid @RequestBody TestRequest request) {
            // This method will never be reached if validation fails
        }

        @GetMapping("/auth-error")
        public void throwAuthenticationException() {
            throw new BadCredentialsException("Test authentication error");
        }

        @GetMapping("/access-denied")
        public void throwAccessDeniedException() {
            throw new AccessDeniedException("Test access denied");
        }

        @GetMapping("/generic-error")
        public void throwGenericException() throws Exception {
            throw new Exception("Test generic error");
        }
    }

    /**
     * Test DTO for validation testing
     */
    static class TestRequest {
        @NotBlank(message = "Name is required")
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
