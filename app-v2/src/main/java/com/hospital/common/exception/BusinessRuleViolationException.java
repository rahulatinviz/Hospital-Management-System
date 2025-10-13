package com.hospital.common.exception;

/**
 * Exception thrown when a business rule is violated
 *
 * Returns HTTP 400 (Bad Request) status code
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
public class BusinessRuleViolationException extends RuntimeException {

    public BusinessRuleViolationException(String message) {
        super(message);
    }

    public BusinessRuleViolationException(String message, Throwable cause) {
        super(message, cause);
    }
}
