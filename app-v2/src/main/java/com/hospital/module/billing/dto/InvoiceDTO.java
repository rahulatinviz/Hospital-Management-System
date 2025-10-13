package com.hospital.module.billing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO for invoice summary
 * HMS-SVC-023: Payment Processing
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceDTO {

    private Long id;
    private Long invoiceId;
    private String invoiceNumber;
    private Long patientId;
    private String patientName;
    private String patientAddress;
    private String patientPhone;

    private LocalDateTime invoiceDate;
    private LocalDateTime dueDate;

    private List<BillLineItemDTO> lineItems;

    private BigDecimal subtotal;
    private BigDecimal discount;
    private BigDecimal totalAmount;
    private BigDecimal amountPaid;
    private BigDecimal amountDue;

    private String invoiceStatus; // DRAFT, ISSUED, PAID, CANCELLED
    private String generatedBy;
}
