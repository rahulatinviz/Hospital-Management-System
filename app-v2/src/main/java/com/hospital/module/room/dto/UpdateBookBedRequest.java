package com.hospital.module.room.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for updating an existing bed booking
 * Used in HMS-SVC-019: Bed Booking Operation
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateBookBedRequest {

    @NotNull(message = "Booking ID is required")
    private Long id;

    @NotNull(message = "Patient ID is required")
    private Long patientId;

    @NotNull(message = "Room ID is required")
    private Long roomId;

    @NotBlank(message = "Department is required")
    @Size(max = 100, message = "Department cannot exceed 100 characters")
    private String department;

    private LocalDateTime datePlaced;

    @NotNull(message = "Status is required")
    private Boolean status;
}
