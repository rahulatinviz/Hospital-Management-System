package com.hospital.module.billing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO for calculated fees
 * HMS-SVC-022: Fee Calculation
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeeCalculationDTO {

    private Long patientId;
    private String patientName;
    private BigDecimal bedCharges;
    private BigDecimal drugCharges;
    private BigDecimal procedureCharges;
    private BigDecimal subtotal;
    private BigDecimal discount;
    private BigDecimal totalCharges;
    private String calculatedBy;
    private String calculationDate;
}
