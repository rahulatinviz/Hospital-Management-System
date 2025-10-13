package com.hospital.module.messaging.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for Message entity
 * HMS-SVC-025: Message Compose
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageDTO {

    private Long id;
    private String subject;
    private String messageBody;
    private LocalDateTime messageDate;
    private Boolean messageStatus; // false = unread, true = read

    // Sender information
    private Long fromEmployeeId;
    private String fromEmployeeName;

    // Recipient information
    private Long toEmployeeId;
    private String toEmployeeName;
    private Long toPatientId;
    private String toPatientName;

    // Audit fields
    private LocalDateTime createdAt;
    private String recipientType; // EMPLOYEE or PATIENT
}
