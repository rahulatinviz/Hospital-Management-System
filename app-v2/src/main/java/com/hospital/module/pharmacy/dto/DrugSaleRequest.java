package com.hospital.module.pharmacy.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * DTO for processing drug sales
 * Used in HMS-SVC-013: Drug Sales Processing
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DrugSaleRequest {

    @NotNull(message = "Drug ID is required")
    private Long drugId;

    @NotNull(message = "Patient ID is required")
    private Long patientId;

    @NotNull(message = "Pharmacist ID is required")
    private Long pharmacistId;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    @Size(max = 50, message = "Unit per day cannot exceed 50 characters")
    private String unitPerDay;

    private LocalDate startDate;

    private LocalDate endDate;

    @NotNull(message = "Selled date is required")
    private LocalDate selledDate;
}
