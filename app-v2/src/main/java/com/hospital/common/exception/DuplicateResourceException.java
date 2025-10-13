package com.hospital.common.exception;

/**
 * Exception thrown when attempting to create a resource that already exists
 *
 * Returns HTTP 409 (Conflict) status code
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }

    public DuplicateResourceException(String resourceName, String fieldName, Object fieldValue) {
        super(String.format("%s already exists with %s: '%s'", resourceName, fieldName, fieldValue));
    }

    public DuplicateResourceException(String message, Throwable cause) {
        super(message, cause);
    }
}
