package com.hospital.module.messaging.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for message routing
 * HMS-SVC-026: Message Routing
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageRoutingRequest {

    @NotNull(message = "Message ID is required")
    private Long messageId;

    private String routingRule; // DIRECT, BROADCAST, ROLE_BASED
    private String targetRole;
}
