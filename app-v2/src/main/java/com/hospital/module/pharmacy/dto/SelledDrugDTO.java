package com.hospital.module.pharmacy.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO for SelledDrug entity (detailed version)
 * Used for invoice and report generation
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SelledDrugDTO {

    private Long id;
    private Integer quantity;
    private String unitPerDay;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate selledDate;

    // Drug details
    private Long drugId;
    private String drugName;
    private BigDecimal unitCost;

    // Pharmacist details
    private Long pharmacistId;
    private String pharmacistFirstName;
    private String pharmacistFamilyName;
    private String pharmacistEmail;

    // Patient details
    private Long patientId;
    private String patientFirstName;
    private String patientFamilyName;
    private String patientNationalId;

    // Financial
    private BigDecimal totalAmount;

    // Audit
    private LocalDateTime createdDate;
    private String createdBy;
    private Boolean deleted;
}
