package com.hospital.module.billing.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Request DTO for fee calculation
 * HMS-SVC-022: Fee Calculation
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeeCalculationRequest {

    @NotNull(message = "Patient ID is required")
    private Long patientId;

    private LocalDate startDate;
    private LocalDate endDate;
    private Boolean includeBedCharges;
    private Boolean includeDrugCharges;
    private Boolean includeProcedureCharges;
}
