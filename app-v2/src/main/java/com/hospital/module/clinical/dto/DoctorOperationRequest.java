package com.hospital.module.clinical.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for doctor operations
 * HMS-SVC-017: Doctor Functionality
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoctorOperationRequest {

    @NotNull(message = "Patient ID is required")
    private Long patientId;

    @NotNull(message = "Doctor ID is required")
    private Long doctorId;
}
