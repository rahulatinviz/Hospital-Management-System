package com.hospital.module.patient.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO for Patient response
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientDTO {

    private Long id;
    private String name;
    private String fatherName;
    private String familyName;
    private String email;
    private String address;
    private String gender;
    private String phone;
    private LocalDate dateOfBirth;
    private LocalDateTime joiningDate;
    private BloodGroupDTO bloodGroup;
    private NextOfKinDTO nextOfKin;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
