package com.hospital.module.clinical.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO for Disease entity
 * HMS-SVC-016: Disease Tracking
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiseaseDTO {

    private Long id;
    private String diseaseName;
    private String note;
    private LocalDate diseaseDate;

    // Patient information
    private Long patientId;
    private String patientName;

    // Doctor information
    private Long employeeId;
    private String employeeName;
    private String doctorSpecialization;

    // Audit fields
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
}
