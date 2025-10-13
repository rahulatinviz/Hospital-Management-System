package com.hospital;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

/**
 * Basic integration test to verify Spring Boot application context loads successfully
 *
 * Tests Story HMS-INF-001: Spring Boot Project Setup
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=sa",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class HospitalManagementApplicationTests {

    /**
     * Test that the Spring application context loads successfully
     */
    @Test
    void contextLoads() {
        // This test will fail if the application context cannot be loaded
        // It verifies that all beans are properly configured and can be instantiated
    }
}
