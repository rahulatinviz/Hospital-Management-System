package com.hospital.common.exception;

/**
 * Exception thrown when there is insufficient stock for pharmacy operations
 *
 * Returns HTTP 400 (Bad Request) status code
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String message) {
        super(message);
    }

    public InsufficientStockException(String drugName, int requested, int available) {
        super(String.format("Insufficient stock for %s. Requested: %d, Available: %d",
                drugName, requested, available));
    }

    public InsufficientStockException(String message, Throwable cause) {
        super(message, cause);
    }
}
