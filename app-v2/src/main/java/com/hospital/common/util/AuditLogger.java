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
     * Logs employee creation (overloaded for backward compatibility with story spec)
     *
     * @param employeeId ID of the created employee
     * @param createdBy user who performed the action
     */
    public void logEmployeeCreated(Long employeeId, String createdBy) {
        setAuditContext(createdBy, "EMPLOYEE_CREATED");
        AUDIT_LOG.info("Employee created - ID: {}", employeeId);
        clearAuditContext();
    }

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
     * Logs drug sold (overloaded for story spec compatibility)
     *
     * @param drugId ID of the drug sold
     * @param quantity quantity sold
     * @param soldBy user who performed the sale
     */
    public void logDrugSold(Long drugId, Integer quantity, String soldBy) {
        setAuditContext(soldBy, "DRUG_SOLD");
        AUDIT_LOG.info("Drug sold - Drug ID: {}, Quantity: {}", drugId, quantity);
        clearAuditContext();
    }

    /**
     * Logs drug created
     *
     * @param drugId ID of the created drug
     * @param createdBy user who created the drug
     */
    public void logDrugCreated(Long drugId, String createdBy) {
        setAuditContext(createdBy, "DRUG_CREATED");
        AUDIT_LOG.info("Drug created - ID: {}", drugId);
        clearAuditContext();
    }

    /**
     * Logs drug updated
     *
     * @param username user who updated the drug
     * @param drugId ID of the updated drug
     * @param changes description of changes
     */
    public void logDrugUpdated(String username, Long drugId, String changes) {
        setAuditContext(username, "DRUG_UPDATED");
        AUDIT_LOG.info("Drug updated - ID: {}, Changes: {}", drugId, changes);
        clearAuditContext();
    }

    /**
     * Logs drug deleted
     *
     * @param username user who deleted the drug
     * @param drugId ID of the deleted drug
     * @param drugName name of the deleted drug
     */
    public void logDrugDeleted(String username, Long drugId, String drugName) {
        setAuditContext(username, "DRUG_DELETED");
        AUDIT_LOG.info("Drug deleted - ID: {}, Name: {}", drugId, drugName);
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
     * Logs patient creation
     *
     * @param patientId ID of the created patient
     * @param createdBy user who performed the action
     */
    public void logPatientCreated(Long patientId, String createdBy) {
        setAuditContext(createdBy, "PATIENT_CREATED");
        AUDIT_LOG.info("Patient created - ID: {}", patientId);
        clearAuditContext();
    }

    /**
     * Logs patient update
     *
     * @param username user who performed the action
     * @param patientId ID of the updated patient
     * @param changes description of changes
     */
    public void logPatientUpdated(String username, Long patientId, String changes) {
        setAuditContext(username, "PATIENT_UPDATED");
        AUDIT_LOG.info("Patient updated - ID: {}, Changes: {}", patientId, changes);
        clearAuditContext();
    }

    /**
     * Logs patient deletion
     *
     * @param username user who performed the action
     * @param patientId ID of the deleted patient
     * @param patientName name of the deleted patient
     */
    public void logPatientDeleted(String username, Long patientId, String patientName) {
        setAuditContext(username, "PATIENT_DELETED");
        AUDIT_LOG.info("Patient deleted - ID: {}, Name: {}", patientId, patientName);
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
     * Logs bed booking
     *
     * @param bookingId ID of the booking
     * @param patientId ID of the patient
     * @param bookedBy user who performed the booking
     */
    public void logBedBooked(Long bookingId, Long patientId, String bookedBy) {
        setAuditContext(bookedBy, "BED_BOOKED");
        AUDIT_LOG.info("Bed booked - Booking ID: {}, Patient ID: {}", bookingId, patientId);
        clearAuditContext();
    }

    /**
     * Logs bed booking updated
     *
     * @param username user who updated the booking
     * @param bookingId ID of the booking
     * @param changes description of changes
     */
    public void logBedBookingUpdated(String username, Long bookingId, String changes) {
        setAuditContext(username, "BED_BOOKING_UPDATED");
        AUDIT_LOG.info("Bed booking updated - Booking ID: {}, Changes: {}", bookingId, changes);
        clearAuditContext();
    }

    /**
     * Logs bed booking deleted
     *
     * @param username user who deleted the booking
     * @param bookingId ID of the booking
     */
    public void logBedBookingDeleted(String username, Long bookingId) {
        setAuditContext(username, "BED_BOOKING_DELETED");
        AUDIT_LOG.info("Bed booking deleted - Booking ID: {}", bookingId);
        clearAuditContext();
    }

    /**
     * Logs disease tracked
     *
     * @param diseaseId ID of the disease tracked
     * @param patientId ID of the patient
     * @param createdBy user who tracked the disease
     */
    public void logDiseaseTracked(Long diseaseId, Long patientId, String createdBy) {
        setAuditContext(createdBy, "DISEASE_TRACKED");
        AUDIT_LOG.info("Disease tracked - Disease ID: {}, Patient ID: {}", diseaseId, patientId);
        clearAuditContext();
    }

    /**
     * Logs disease updated
     *
     * @param diseaseId ID of the disease
     * @param updatedBy user who updated the disease
     */
    public void logDiseaseUpdated(Long diseaseId, String updatedBy) {
        setAuditContext(updatedBy, "DISEASE_UPDATED");
        AUDIT_LOG.info("Disease updated - Disease ID: {}", diseaseId);
        clearAuditContext();
    }

    /**
     * Logs disease deleted
     *
     * @param diseaseId ID of the disease
     * @param deletedBy user who deleted the disease
     */
    public void logDiseaseDeleted(Long diseaseId, String deletedBy) {
        setAuditContext(deletedBy, "DISEASE_DELETED");
        AUDIT_LOG.info("Disease deleted - Disease ID: {}", diseaseId);
        clearAuditContext();
    }

    /**
     * Logs medical record updated
     *
     * @param patientId ID of the patient
     * @param doctorUsername username of the doctor
     * @param changes description of changes
     */
    public void logMedicalRecordUpdated(Long patientId, String doctorUsername, String changes) {
        setAuditContext(doctorUsername, "MEDICAL_RECORD_UPDATED");
        AUDIT_LOG.info("Medical record updated - Patient ID: {}, Changes: {}", patientId, changes);
        clearAuditContext();
    }

    /**
     * Logs patient assigned to doctor
     *
     * @param patientId ID of the patient
     * @param doctorId ID of the doctor
     * @param assignedBy user who performed the assignment
     */
    public void logPatientAssignedToDoctor(Long patientId, Long doctorId, String assignedBy) {
        setAuditContext(assignedBy, "PATIENT_ASSIGNED_TO_DOCTOR");
        AUDIT_LOG.info("Patient assigned to doctor - Patient ID: {}, Doctor ID: {}", patientId, doctorId);
        clearAuditContext();
    }

    /**
     * Logs message sent
     *
     * @param messageId ID of the message
     * @param senderId ID of the sender
     * @param recipientId ID of the recipient
     * @param sentBy username of the sender
     */
    public void logMessageSent(Long messageId, Long senderId, Long recipientId, String sentBy) {
        setAuditContext(sentBy, "MESSAGE_SENT");
        AUDIT_LOG.info("Message sent - Message ID: {}, Sender ID: {}, Recipient ID: {}",
                messageId, senderId, recipientId);
        clearAuditContext();
    }

    /**
     * Logs message read
     *
     * @param messageId ID of the message
     * @param readBy username of the user who read the message
     */
    public void logMessageRead(Long messageId, String readBy) {
        setAuditContext(readBy, "MESSAGE_READ");
        AUDIT_LOG.info("Message read - Message ID: {}", messageId);
        clearAuditContext();
    }

    /**
     * Logs fees calculated
     *
     * @param patientId ID of the patient
     * @param totalAmount total amount calculated
     * @param calculatedBy user who calculated fees
     */
    public void logFeesCalculated(Long patientId, Double totalAmount, String calculatedBy) {
        setAuditContext(calculatedBy, "FEES_CALCULATED");
        AUDIT_LOG.info("Fees calculated - Patient ID: {}, Total Amount: {}", patientId, totalAmount);
        clearAuditContext();
    }

    /**
     * Logs payment processed
     *
     * @param paymentId ID of the payment
     * @param amount payment amount
     * @param processedBy user who processed the payment
     */
    public void logPaymentProcessed(Long paymentId, Double amount, String processedBy) {
        setAuditContext(processedBy, "PAYMENT_PROCESSED");
        AUDIT_LOG.info("Payment processed - Payment ID: {}, Amount: {}", paymentId, amount);
        clearAuditContext();
    }

    /**
     * Logs invoice generated
     *
     * @param invoiceId ID of the invoice
     * @param patientId ID of the patient
     * @param generatedBy user who generated the invoice
     */
    public void logInvoiceGenerated(Long invoiceId, Long patientId, String generatedBy) {
        setAuditContext(generatedBy, "INVOICE_GENERATED");
        AUDIT_LOG.info("Invoice generated - Invoice ID: {}, Patient ID: {}", invoiceId, patientId);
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
