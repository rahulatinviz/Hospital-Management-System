package com.hospital.module.clinical.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Request DTO for creating a new disease record
 * HMS-SVC-016: Disease Tracking
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateDiseaseRequest {

    @NotBlank(message = "Disease name is required")
    @Size(max = 300, message = "Disease name cannot exceed 300 characters")
    private String diseaseName;

    @Size(max = 5000, message = "Note cannot exceed 5000 characters")
    private String note;

    @NotNull(message = "Disease date is required")
    @PastOrPresent(message = "Disease date cannot be in the future")
    private LocalDate diseaseDate;

    @NotNull(message = "Patient ID is required")
    private Long patientId;

    @NotNull(message = "Doctor/Employee ID is required")
    private Long employeeId;
}
