package com.hospital.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Standard API Response wrapper
 * Provides consistent response format across all REST endpoints
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private T data;
    private String message;
    private LocalDateTime timestamp;
    private String status;
    private PaginationMetadata pagination;

    /**
     * Create successful response with data
     */
    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .data(data)
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Create successful response with data and message
     */
    public static <T> ApiResponse<T> success(T data, String message) {
        return ApiResponse.<T>builder()
                .data(data)
                .message(message)
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Create successful response with data and pagination
     */
    public static <T> ApiResponse<T> success(T data, PaginationMetadata pagination) {
        return ApiResponse.<T>builder()
                .data(data)
                .pagination(pagination)
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Create error response with message
     */
    public static <T> ApiResponse<T> error(String message) {
        return ApiResponse.<T>builder()
                .message(message)
                .status("ERROR")
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Create error response with custom status and message
     */
    public static <T> ApiResponse<T> error(String status, String message) {
        return ApiResponse.<T>builder()
                .message(message)
                .status(status)
                .timestamp(LocalDateTime.now())
                .build();
    }
}
