package com.hospital.module.pharmacy.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO for Drug entity
 * Used in HMS-SVC-012: Drug Inventory Management
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugDTO {

    private Long id;
    private String name;
    private BigDecimal cost;
    private Integer quantity;
    private LocalDate startDate;
    private LocalDate expiryDate;
    private Long addedByEmployeeId;
    private String addedByEmployeeName;

    // Audit fields
    private LocalDateTime createdDate;
    private LocalDateTime lastModifiedDate;
    private Boolean deleted;

    // Computed fields
    private Boolean isExpired;
    private Boolean isLowStock;
    private Boolean isOutOfStock;
}
