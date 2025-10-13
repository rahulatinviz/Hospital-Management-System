package com.hospital.common.config;

import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test for database connection
 *
 * Tests Story HMS-INF-001: Spring Boot Project Setup
 * Verifies that the application can establish a database connection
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
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class DatabaseConnectionTest {

    @Autowired
    private DataSource dataSource;

    /**
     * Test that DataSource bean is properly configured
     */
    @Test
    void testDataSourceConfigured() {
        assertNotNull(dataSource, "DataSource should be configured");
    }

    /**
     * Test that a database connection can be obtained
     */
    @Test
    void testDatabaseConnection() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            assertNotNull(connection, "Connection should not be null");
            assertFalse(connection.isClosed(), "Connection should be open");
            assertTrue(connection.isValid(5), "Connection should be valid");
        }
    }

    /**
     * Test that HikariCP is being used
     */
    @Test
    void testHikariCPConfiguration() {
        assertTrue(dataSource instanceof HikariDataSource,
                "DataSource should be HikariDataSource");

        HikariDataSource hikariDataSource = (HikariDataSource) dataSource;
        assertEquals(10, hikariDataSource.getMaximumPoolSize(),
                "Maximum pool size should be 10");
        assertEquals(5, hikariDataSource.getMinimumIdle(),
                "Minimum idle connections should be 5");
    }
}
