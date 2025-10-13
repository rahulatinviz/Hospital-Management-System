package com.hospital.module.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * DTO for Employee Qualification
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QualificationDTO {

    private Long id;

    @NotBlank(message = "Institute name is required")
    private String instituteName;

    @NotBlank(message = "Qualification name is required")
    private String qualificationName;

    @NotBlank(message = "Degree is required")
    private String degree;

    @NotNull(message = "Qualification date is required")
    private LocalDate qualificationDate;
}
