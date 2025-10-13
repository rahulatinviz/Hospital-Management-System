package com.hospital.module.messaging.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for composing a new message
 * HMS-SVC-025: Message Compose
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComposeMessageRequest {

    @NotBlank(message = "Subject is required")
    @Size(max = 500, message = "Subject cannot exceed 500 characters")
    private String subject;

    @NotBlank(message = "Message body is required")
    @Size(max = 10000, message = "Message body cannot exceed 10000 characters")
    private String messageBody;

    private Long toEmployeeId;
    private Long toPatientId;
}
