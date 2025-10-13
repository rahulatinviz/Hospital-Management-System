package com.hospital.common.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test for AuditLogger
 *
 * Tests Story HMS-INF-004: Logging Configuration
 * Verifies audit logging for sensitive operations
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
class AuditLoggerTest {

    @Autowired
    private AuditLogger auditLogger;

    @BeforeEach
    void setUp() {
        assertNotNull(auditLogger, "AuditLogger should be autowired");
    }

    /**
     * Test employee creation audit log
     */
    @Test
    void testLogEmployeeCreated() {
        assertDoesNotThrow(() -> {
            auditLogger.logEmployeeCreated("admin", 1L, "doctor@hospital.com");
        }, "Employee creation audit log should not throw exception");
    }

    /**
     * Test employee update audit log
     */
    @Test
    void testLogEmployeeUpdated() {
        assertDoesNotThrow(() -> {
            auditLogger.logEmployeeUpdated("admin", 1L, "Updated salary");
        }, "Employee update audit log should not throw exception");
    }

    /**
     * Test employee deletion audit log
     */
    @Test
    void testLogEmployeeDeleted() {
        assertDoesNotThrow(() -> {
            auditLogger.logEmployeeDeleted("admin", 1L, "doctor@hospital.com");
        }, "Employee deletion audit log should not throw exception");
    }

    /**
     * Test password change audit log
     */
    @Test
    void testLogPasswordChanged() {
        assertDoesNotThrow(() -> {
            auditLogger.logPasswordChanged("admin", 1L);
        }, "Password change audit log should not throw exception");
    }

    /**
     * Test successful login audit log
     */
    @Test
    void testLogLoginSuccess() {
        assertDoesNotThrow(() -> {
            auditLogger.logLoginSuccess("doctor@hospital.com", "192.168.1.100");
        }, "Login success audit log should not throw exception");
    }

    /**
     * Test failed login audit log
     */
    @Test
    void testLogLoginFailure() {
        assertDoesNotThrow(() -> {
            auditLogger.logLoginFailure("unknown@hospital.com", "192.168.1.100",
                    "Invalid credentials");
        }, "Login failure audit log should not throw exception");
    }

    /**
     * Test drug sale audit log
     */
    @Test
    void testLogDrugSale() {
        assertDoesNotThrow(() -> {
            auditLogger.logDrugSale("pharmacist", 1L, "Paracetamol", 10, 150.00);
        }, "Drug sale audit log should not throw exception");
    }

    /**
     * Test drug inventory update audit log
     */
    @Test
    void testLogDrugInventoryUpdate() {
        assertDoesNotThrow(() -> {
            auditLogger.logDrugInventoryUpdate("pharmacist", 1L, "Paracetamol",
                    100, 110);
        }, "Drug inventory update audit log should not throw exception");
    }

    /**
     * Test patient data access audit log
     */
    @Test
    void testLogPatientDataAccess() {
        assertDoesNotThrow(() -> {
            auditLogger.logPatientDataAccess("doctor", 1L, "view");
        }, "Patient data access audit log should not throw exception");
    }

    /**
     * Test financial transaction audit log
     */
    @Test
    void testLogFinancialTransaction() {
        assertDoesNotThrow(() -> {
            auditLogger.logFinancialTransaction("accountant", "PAYMENT",
                    5000.00, "PATIENT-123");
        }, "Financial transaction audit log should not throw exception");
    }

    /**
     * Test generic audit event log
     */
    @Test
    void testLogAuditEvent() {
        assertDoesNotThrow(() -> {
            auditLogger.logAuditEvent("admin", "SYSTEM_CONFIG_CHANGE",
                    "Updated system settings");
        }, "Generic audit event log should not throw exception");
    }

    /**
     * Test audit logging with null username (should use SYSTEM)
     */
    @Test
    void testAuditLogWithNullUsername() {
        assertDoesNotThrow(() -> {
            auditLogger.logAuditEvent(null, "SCHEDULED_TASK",
                    "Automated backup completed");
        }, "Audit log with null username should not throw exception");
    }

    /**
     * Test multiple audit logs in sequence
     */
    @Test
    void testMultipleAuditLogs() {
        assertDoesNotThrow(() -> {
            auditLogger.logLoginSuccess("user1", "192.168.1.1");
            auditLogger.logEmployeeCreated("user1", 10L, "employee@test.com");
            auditLogger.logPasswordChanged("user1", 10L);
            auditLogger.logEmployeeDeleted("user1", 10L, "employee@test.com");
        }, "Multiple audit logs should not throw exception");
    }
}
