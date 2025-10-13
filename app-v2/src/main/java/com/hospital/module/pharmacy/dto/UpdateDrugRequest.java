package com.hospital.module.pharmacy.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO for updating an existing drug in the pharmacy inventory
 * Used in HMS-SVC-012: Drug Inventory Management
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateDrugRequest {

    @NotNull(message = "Drug ID is required")
    private Long id;

    @NotBlank(message = "Drug name is required")
    @Size(max = 200, message = "Drug name cannot exceed 200 characters")
    private String name;

    @NotNull(message = "Cost is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Cost must be greater than 0")
    private BigDecimal cost;

    @NotNull(message = "Quantity is required")
    @Min(value = 0, message = "Quantity cannot be negative")
    private Integer quantity;

    private LocalDate startDate;

    private LocalDate expiryDate;
}
