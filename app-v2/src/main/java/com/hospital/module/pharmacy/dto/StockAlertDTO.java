package com.hospital.module.pharmacy.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO for stock alerts
 * Used in HMS-SVC-014: Stock Alert System
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockAlertDTO {

    private Long drugId;
    private String drugName;
    private Integer currentQuantity;
    private Integer threshold;
    private String alertLevel; // "OUT_OF_STOCK", "LOW_STOCK", "CRITICAL"
    private BigDecimal cost;
    private LocalDate expiryDate;
    private Boolean isExpired;

    // Computed fields
    private String alertMessage;
    private Integer recommendedOrderQuantity;
}
