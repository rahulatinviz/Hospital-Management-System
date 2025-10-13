package com.hospital.common.config;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test for HikariCP connection pool configuration
 *
 * Tests Story HMS-INF-002: Database Configuration
 * Verifies HikariCP is properly initialized with correct settings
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
class ConnectionPoolTest {

    @Autowired
    private DataSource dataSource;

    /**
     * Test that HikariCP is initialized
     */
    @Test
    void testHikariCPInitialized() {
        assertNotNull(dataSource, "DataSource should be initialized");
        assertTrue(dataSource instanceof HikariDataSource,
                "DataSource should be HikariDataSource");
    }

    /**
     * Test HikariCP pool configuration
     */
    @Test
    void testHikariCPPoolConfiguration() {
        HikariDataSource hikariDataSource = (HikariDataSource) dataSource;

        assertEquals(10, hikariDataSource.getMaximumPoolSize(),
                "Maximum pool size should be 10");
        assertEquals(5, hikariDataSource.getMinimumIdle(),
                "Minimum idle connections should be 5");
        assertEquals(30000, hikariDataSource.getConnectionTimeout(),
                "Connection timeout should be 30000ms (30 seconds)");
        assertEquals(60000, hikariDataSource.getLeakDetectionThreshold(),
                "Leak detection threshold should be 60000ms (60 seconds)");
        assertEquals("HospitalHikariCP", hikariDataSource.getPoolName(),
                "Pool name should be HospitalHikariCP");
    }

    /**
     * Test that pool MXBean is available for monitoring
     */
    @Test
    void testHikariCPMXBeanAvailable() {
        HikariDataSource hikariDataSource = (HikariDataSource) dataSource;
        HikariPoolMXBean poolMXBean = hikariDataSource.getHikariPoolMXBean();

        assertNotNull(poolMXBean, "HikariCP MXBean should be available for monitoring");
        assertTrue(poolMXBean.getIdleConnections() >= 0,
                "Idle connections should be non-negative");
        assertTrue(poolMXBean.getActiveConnections() >= 0,
                "Active connections should be non-negative");
        assertTrue(poolMXBean.getTotalConnections() >= 0,
                "Total connections should be non-negative");
    }

    /**
     * Test that pool can provide connections
     */
    @Test
    void testPoolProvidesConnections() throws Exception {
        HikariDataSource hikariDataSource = (HikariDataSource) dataSource;

        try (var connection1 = hikariDataSource.getConnection();
             var connection2 = hikariDataSource.getConnection()) {

            assertNotNull(connection1, "First connection should not be null");
            assertNotNull(connection2, "Second connection should not be null");
            assertNotSame(connection1, connection2,
                    "Pool should provide different connection instances");
        }
    }
}
