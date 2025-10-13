package com.hospital.module.employee.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for employee search criteria
 * Used for HMS-SVC-005 (Employee Search Operation)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeSearchCriteria {

    private String keyword; // Search in name, email, username
    private Long categoryId;
    private String employeeType;
    private String gender;
    private Integer page;
    private Integer size;
    private String sortBy;
    private String sortDirection; // ASC or DESC
}
