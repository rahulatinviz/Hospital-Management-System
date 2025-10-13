package com.hospital.module.clinical.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for doctor to update patient medical record
 * HMS-SVC-017: Doctor Functionality
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateMedicalRecordRequest {

    @NotNull(message = "Patient ID is required")
    private Long patientId;

    @Size(max = 5000, message = "Medical notes cannot exceed 5000 characters")
    private String medicalNotes;

    @Size(max = 500, message = "Diagnosis cannot exceed 500 characters")
    private String diagnosis;

    @Size(max = 1000, message = "Treatment plan cannot exceed 1000 characters")
    private String treatmentPlan;
}
