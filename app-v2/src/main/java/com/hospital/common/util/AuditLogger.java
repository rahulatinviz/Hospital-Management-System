package com.hospital.common.util;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/**
 * Centralized audit logging service for sensitive operations
 *
 * Logs security-related and business-critical operations including:
 * - Employee CRUD operations
 * - Password changes
 * - Login attempts (success/failure)
 * - Drug sales and inventory changes
 * - Patient data modifications
 * - Financial transactions
 *
 * Audit logs are written to a separate log file (audit.log) with
 * correlation ID and user information.
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@Component
public class AuditLogger {

    private static final String AUDIT_LOGGER_NAME = "com.hospital.common.util.AuditLogger";
    private static final org.slf4j.Logger AUDIT_LOG = org.slf4j.LoggerFactory.getLogger(AUDIT_LOGGER_NAME);

    /**
     * Logs employee creation
     *
     * @param username user who performed the action
     * @param employeeId ID of the created employee
     * @param employeeEmail email of the created employee
     */
    public void logEmployeeCreated(String username, Long employeeId, String employeeEmail) {
        setAuditContext(username, "EMPLOYEE_CREATED");
        AUDIT_LOG.info("Employee created - ID: {}, Email: {}", employeeId, employeeEmail);
        clearAuditContext();
    }

    /**
     * Logs employee update
     *
     * @param username user who performed the action
     * @param employeeId ID of the updated employee
     * @param changes description of changes
     */
    public void logEmployeeUpdated(String username, Long employeeId, String changes) {
        setAuditContext(username, "EMPLOYEE_UPDATED");
        AUDIT_LOG.info("Employee updated - ID: {}, Changes: {}", employeeId, changes);
        clearAuditContext();
    }

    /**
     * Logs employee deletion
     *
     * @param username user who performed the action
     * @param employeeId ID of the deleted employee
     * @param employeeEmail email of the deleted employee
     */
    public void logEmployeeDeleted(String username, Long employeeId, String employeeEmail) {
        setAuditContext(username, "EMPLOYEE_DELETED");
        AUDIT_LOG.info("Employee deleted - ID: {}, Email: {}", employeeId, employeeEmail);
        clearAuditContext();
    }

    /**
     * Logs password change
     *
     * @param username user who changed password
     * @param targetUserId ID of user whose password was changed
     */
    public void logPasswordChanged(String username, Long targetUserId) {
        setAuditContext(username, "PASSWORD_CHANGED");
        AUDIT_LOG.info("Password changed for user ID: {}", targetUserId);
        clearAuditContext();
    }

    /**
     * Logs successful login attempt
     *
     * @param username user who logged in
     * @param ipAddress IP address of the login
     */
    public void logLoginSuccess(String username, String ipAddress) {
        setAuditContext(username, "LOGIN_SUCCESS");
        AUDIT_LOG.info("Successful login from IP: {}", ipAddress);
        clearAuditContext();
    }

    /**
     * Logs failed login attempt
     *
     * @param username attempted username
     * @param ipAddress IP address of the attempt
     * @param reason reason for failure
     */
    public void logLoginFailure(String username, String ipAddress, String reason) {
        setAuditContext(username, "LOGIN_FAILURE");
        AUDIT_LOG.warn("Failed login attempt from IP: {}, Reason: {}", ipAddress, reason);
        clearAuditContext();
    }

    /**
     * Logs drug sale transaction
     *
     * @param username user who performed the sale
     * @param drugId ID of the drug sold
     * @param drugName name of the drug
     * @param quantity quantity sold
     * @param totalAmount total transaction amount
     */
    public void logDrugSale(String username, Long drugId, String drugName, int quantity, double totalAmount) {
        setAuditContext(username, "DRUG_SALE");
        AUDIT_LOG.info("Drug sale - ID: {}, Name: {}, Quantity: {}, Amount: {}",
                drugId, drugName, quantity, totalAmount);
        clearAuditContext();
    }

    /**
     * Logs drug inventory update
     *
     * @param username user who performed the update
     * @param drugId ID of the drug
     * @param drugName name of the drug
     * @param oldQuantity old quantity
     * @param newQuantity new quantity
     */
    public void logDrugInventoryUpdate(String username, Long drugId, String drugName,
                                        int oldQuantity, int newQuantity) {
        setAuditContext(username, "DRUG_INVENTORY_UPDATE");
        AUDIT_LOG.info("Drug inventory updated - ID: {}, Name: {}, Old Qty: {}, New Qty: {}",
                drugId, drugName, oldQuantity, newQuantity);
        clearAuditContext();
    }

    /**
     * Logs patient data access
     *
     * @param username user who accessed the data
     * @param patientId ID of the patient
     * @param accessType type of access (view, update, delete)
     */
    public void logPatientDataAccess(String username, Long patientId, String accessType) {
        setAuditContext(username, "PATIENT_DATA_ACCESS");
        AUDIT_LOG.info("Patient data accessed - Patient ID: {}, Access Type: {}", patientId, accessType);
        clearAuditContext();
    }

    /**
     * Logs financial transaction
     *
     * @param username user who performed the transaction
     * @param transactionType type of transaction
     * @param amount transaction amount
     * @param referenceId reference ID (patient ID, invoice ID, etc.)
     */
    public void logFinancialTransaction(String username, String transactionType,
                                         double amount, String referenceId) {
        setAuditContext(username, "FINANCIAL_TRANSACTION");
        AUDIT_LOG.info("Financial transaction - Type: {}, Amount: {}, Reference: {}",
                transactionType, amount, referenceId);
        clearAuditContext();
    }

    /**
     * Logs a generic audit event
     *
     * @param username user who performed the action
     * @param action action performed
     * @param details additional details
     */
    public void logAuditEvent(String username, String action, String details) {
        setAuditContext(username, action);
        AUDIT_LOG.info("Audit event - Details: {}", details);
        clearAuditContext();
    }

    /**
     * Sets audit context in MDC
     */
    private void setAuditContext(String username, String action) {
        MDC.put("username", username != null ? username : "SYSTEM");
        MDC.put("action", action);
    }

    /**
     * Clears audit context from MDC
     */
    private void clearAuditContext() {
        MDC.remove("username");
        MDC.remove("action");
    }
}
