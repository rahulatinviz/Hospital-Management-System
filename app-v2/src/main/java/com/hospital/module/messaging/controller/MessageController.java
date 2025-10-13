package com.hospital.module.messaging.controller;

import com.hospital.module.messaging.dto.*;
import com.hospital.module.messaging.service.MessagingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * REST Controller for Messaging System
 * Implements HMS-CTL-007: Message Controller REST API
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/messages")
@RequiredArgsConstructor
@Validated
@Tag(name = "Messaging System", description = "APIs for internal messaging between employees and patients")
@SecurityRequirement(name = "Bearer Authentication")
public class MessageController {

    private final MessagingService messagingService;

    @GetMapping("/inbox")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get user inbox", description = "Retrieve messages in current user's inbox")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved inbox")
    public ResponseEntity<Page<MessageDTO>> getInbox(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("GET /api/v1/messages/inbox - user: {}", user.getUsername());

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "messageDate"));
        Page<MessageDTO> inbox = messagingService.getInbox(user.getUsername(), pageable);

        return ResponseEntity.ok(inbox);
    }

    @GetMapping("/sent")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get sent messages", description = "Retrieve messages sent by current user")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved sent messages")
    public ResponseEntity<Page<MessageDTO>> getSentMessages(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("GET /api/v1/messages/sent - user: {}", user.getUsername());

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "sentDate"));
        Page<MessageDTO> sentMessages = messagingService.getSentMessages(user.getUsername(), pageable);

        return ResponseEntity.ok(sentMessages);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get message by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Message found"),
            @ApiResponse(responseCode = "404", description = "Message not found"),
            @ApiResponse(responseCode = "403", description = "Not authorized to view this message")
    })
    public ResponseEntity<MessageDTO> getMessageById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("GET /api/v1/messages/{} - user: {}", id, user.getUsername());

        MessageDTO message = messagingService.getMessageById(id);

        return ResponseEntity.ok(message);
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Compose and send message", description = "Create and send a new message")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Message sent successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "404", description = "Recipient not found")
    })
    public ResponseEntity<MessageDTO> composeMessage(
            @Valid @RequestBody ComposeMessageRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/messages - Composing message from: {}", user.getUsername());

        MessageDTO sentMessage = messagingService.sendMessage(request, user.getUsername());

        URI location = URI.create("/api/v1/messages/" + sentMessage.getId());
        return ResponseEntity.created(location).body(sentMessage);
    }

    @PostMapping("/{id}/reply")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Reply to a message")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Reply sent successfully"),
            @ApiResponse(responseCode = "404", description = "Original message not found")
    })
    public ResponseEntity<MessageDTO> replyToMessage(
            @PathVariable Long id,
            @RequestParam String content,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/messages/{}/reply - user: {}", id, user.getUsername());

        MessageDTO reply = messagingService.replyToMessage(id, content, user.getUsername());

        URI location = URI.create("/api/v1/messages/" + reply.getId());
        return ResponseEntity.created(location).body(reply);
    }

    @PutMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Mark message as read")
    @ApiResponse(responseCode = "200", description = "Message marked as read")
    public ResponseEntity<Void> markAsRead(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("PUT /api/v1/messages/{}/read - user: {}", id, user.getUsername());

        messagingService.markAsRead(id, user.getUsername());

        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Delete message")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Message deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Message not found")
    })
    public ResponseEntity<Void> deleteMessage(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("DELETE /api/v1/messages/{} - user: {}", id, user.getUsername());

        messagingService.deleteMessage(id, user.getUsername());

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/threads/{threadId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get message thread", description = "Retrieve all messages in a conversation thread")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved thread")
    public ResponseEntity<MessageThreadDTO> getMessageThread(
            @PathVariable Long threadId,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("GET /api/v1/messages/threads/{} - user: {}", threadId, user.getUsername());

        MessageThreadDTO thread = messagingService.getMessageThread(threadId);

        return ResponseEntity.ok(thread);
    }

    @GetMapping("/unread-count")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get unread message count", description = "Get the count of unread messages for current user")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved count")
    public ResponseEntity<Integer> getUnreadCount(@AuthenticationPrincipal UserDetails user) {
        log.debug("GET /api/v1/messages/unread-count - user: {}", user.getUsername());

        int count = messagingService.getUnreadMessages(user.getUsername()).size();

        return ResponseEntity.ok(count);
    }

    @PostMapping("/route")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Route message to employee", description = "Administrative function to route messages")
    @ApiResponse(responseCode = "200", description = "Message routed successfully")
    public ResponseEntity<String> routeMessage(
            @Valid @RequestBody MessageRoutingRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/messages/route - from admin: {}", user.getUsername());

        String result = messagingService.routeMessage(request.getMessageId());

        return ResponseEntity.ok(result);
    }
}
