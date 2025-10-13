package com.hospital.common.exception;

/**
 * Exception thrown when trying to book a bed that is not available
 */
public class BedNotAvailableException extends RuntimeException {

    public BedNotAvailableException(String message) {
        super(message);
    }

    public BedNotAvailableException(Integer roomNumber) {
        super(String.format("No beds available in room %d", roomNumber));
    }
}
