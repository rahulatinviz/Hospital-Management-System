package com.hospital.module.billing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO for individual bill line item
 * HMS-SVC-022: Fee Calculation
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillLineItemDTO {

    private String description;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
    private String itemDate;
    private String itemType; // BED, DRUG, PROCEDURE
}
