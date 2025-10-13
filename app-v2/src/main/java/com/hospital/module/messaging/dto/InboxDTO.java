package com.hospital.module.messaging.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO for inbox summary with unread count
 * HMS-SVC-026: Message Routing
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboxDTO {

    private String username;
    private Long totalMessages;
    private Long unreadMessages;
    private List<MessageDTO> recentMessages;
}
