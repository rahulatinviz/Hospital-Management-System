package com.hospital.module.patient.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for Blood Group
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BloodGroupDTO {

    private Long id;
    private String groupName;
}
