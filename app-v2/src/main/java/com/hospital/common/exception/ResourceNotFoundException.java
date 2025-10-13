package com.hospital.common.exception;

/**
 * Exception thrown when a requested resource is not found
 *
 * Returns HTTP 404 (Not Found) status code
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String resourceName, String fieldName, Object fieldValue) {
        super(String.format("%s not found with %s: '%s'", resourceName, fieldName, fieldValue));
    }

    public ResourceNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
