package com.hospital.module.billing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO for payment record
 * HMS-SVC-023: Payment Processing
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentDTO {

    private Long id;
    private Long patientId;
    private String patientName;
    private BigDecimal amount;
    private String paymentMethod;
    private String transactionReference;
    private String paymentStatus; // PENDING, COMPLETED, FAILED
    private LocalDateTime paymentDate;
    private String processedBy;
    private String notes;
}
