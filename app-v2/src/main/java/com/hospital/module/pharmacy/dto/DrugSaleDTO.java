package com.hospital.module.pharmacy.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO for SelledDrug entity
 * Used in HMS-SVC-013: Drug Sales Processing
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugSaleDTO {

    private Long id;
    private Integer quantity;
    private String unitPerDay;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate selledDate;

    // Drug information
    private Long drugId;
    private String drugName;
    private BigDecimal drugCost;

    // Pharmacist information
    private Long pharmacistId;
    private String pharmacistName;

    // Patient information
    private Long patientId;
    private String patientName;

    // Computed fields
    private BigDecimal totalCost;

    // Audit fields
    private LocalDateTime createdDate;
    private LocalDateTime lastModifiedDate;
}
