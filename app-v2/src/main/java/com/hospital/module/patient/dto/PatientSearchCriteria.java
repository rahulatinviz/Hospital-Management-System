package com.hospital.module.patient.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for Patient search criteria
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientSearchCriteria {

    private String keyword;
    private String gender;
    private Long bloodGroupId;
    private Integer minAge;
    private Integer maxAge;
    private Integer page;
    private Integer size;
    private String sortBy;
    private String sortDirection;
}
