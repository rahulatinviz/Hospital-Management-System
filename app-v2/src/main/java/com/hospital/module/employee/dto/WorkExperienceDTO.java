package com.hospital.module.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * DTO for Employee Work Experience
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkExperienceDTO {

    private Long id;

    @NotBlank(message = "Organization name is required")
    private String organizationName;

    @NotBlank(message = "Position is required")
    private String position;

    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    private LocalDate endDate; // Can be null if current job
}
