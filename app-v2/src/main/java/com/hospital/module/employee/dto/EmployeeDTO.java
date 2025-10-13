package com.hospital.module.employee.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO for Employee response
 * Does not expose password field for security
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeDTO {

    private Long id;
    private String firstName;
    private String fatherName;
    private String familyName;
    private String username;
    private String email;
    private LocalDate dateOfBirth;
    private String phone;
    private String address;
    private String gender;
    private String employeeType;
    private LocalDateTime joinDate;
    private String photo;
    private CategoryDTO category;
    private List<QualificationDTO> qualifications;
    private List<WorkExperienceDTO> workExperiences;

    // Audit fields
    private LocalDateTime createdAt;
    private String createdBy;
    private LocalDateTime updatedAt;
    private String updatedBy;
}
