package com.hospital.module.messaging.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO for message thread with replies
 * HMS-SVC-025: Message Compose
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageThreadDTO {

    private MessageDTO originalMessage;
    private List<MessageDTO> replies;
    private Integer totalReplies;
}
