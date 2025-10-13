package com.hospital.module.billing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO for detailed patient bill
 * HMS-SVC-022: Fee Calculation
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientBillDTO {

    private Long id;
    private Long patientId;
    private String patientName;
    private String patientPhone;
    private String patientEmail;

    private List<BillLineItemDTO> bedChargeItems;
    private List<BillLineItemDTO> drugChargeItems;
    private List<BillLineItemDTO> procedureChargeItems;

    private BigDecimal bedCharges;
    private BigDecimal drugCharges;
    private BigDecimal procedureCharges;
    private BigDecimal subtotal;
    private BigDecimal discount;
    private BigDecimal totalCharges;

    private BigDecimal totalPaid;
    private BigDecimal outstandingBalance;

    private String billStatus; // UNPAID, PARTIAL, PAID
    private String billDate;
}
