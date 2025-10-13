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
 * DTO for creating a new bed booking
 * Used in HMS-SVC-019: Bed Booking Operation
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookBedRequest {

    @NotNull(message = "Patient ID is required")
    private Long patientId;

    @NotNull(message = "Room ID is required")
    private Long roomId;

    @NotBlank(message = "Department is required")
    @Size(max = 100, message = "Department cannot exceed 100 characters")
    private String department;

    @NotNull(message = "Date placed is required")
    private LocalDateTime datePlaced;

    @Builder.Default
    private Boolean status = true; // true = active, false = inactive
}
