package com.hospital.common.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration test for CorrelationIdFilter
 *
 * Tests Story HMS-INF-004: Logging Configuration
 * Verifies X-Correlation-ID header is added to all requests
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@WebMvcTest(
        controllers = CorrelationIdFilterTest.TestController.class,
        excludeAutoConfiguration = {
                DataSourceAutoConfiguration.class,
                HibernateJpaAutoConfiguration.class,
                org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration.class,
                SecurityAutoConfiguration.class
        },
        useDefaultFilters = false)
@Import({CorrelationIdFilter.class, CorrelationIdFilterTest.TestController.class})
@TestPropertySource(properties = {
        "spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false"
})
class CorrelationIdFilterTest {

    @Autowired
    private MockMvc mockMvc;

    /**
     * Test that correlation ID is generated when not provided
     */
    @Test
    void testCorrelationIdGeneratedWhenNotProvided() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/correlation"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-ID"))
                .andReturn();

        String correlationId = result.getResponse().getHeader("X-Correlation-ID");
        assertNotNull(correlationId, "Correlation ID should be generated");
        assertFalse(correlationId.trim().isEmpty(), "Correlation ID should not be empty");

        // Verify it's a valid UUID format
        assertTrue(correlationId.matches(
                        "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$"),
                "Correlation ID should be a valid UUID");
    }

    /**
     * Test that provided correlation ID is preserved
     */
    @Test
    void testProvidedCorrelationIdPreserved() throws Exception {
        String providedCorrelationId = "my-custom-correlation-id";

        mockMvc.perform(get("/test/correlation")
                        .header("X-Correlation-ID", providedCorrelationId))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-ID", providedCorrelationId));
    }

    /**
     * Test that correlation ID is added to all requests
     */
    @Test
    void testCorrelationIdAddedToAllRequests() throws Exception {
        // Test multiple endpoints
        mockMvc.perform(get("/test/correlation"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-ID"));

        mockMvc.perform(get("/test/another"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-ID"));
    }

    /**
     * Test that empty correlation ID header generates new ID
     */
    @Test
    void testEmptyCorrelationIdGeneratesNewId() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/correlation")
                        .header("X-Correlation-ID", ""))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-ID"))
                .andReturn();

        String correlationId = result.getResponse().getHeader("X-Correlation-ID");
        assertNotNull(correlationId);
        assertFalse(correlationId.trim().isEmpty());
    }

    /**
     * Test controller for correlation ID testing
     */
    @RestController
    static class TestController {

        @GetMapping("/test/correlation")
        public String testCorrelation() {
            return "OK";
        }

        @GetMapping("/test/another")
        public String testAnother() {
            return "OK";
        }
    }
}
