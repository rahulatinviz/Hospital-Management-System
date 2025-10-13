package com.hospital.module.messaging.service;

import com.hospital.common.exception.BusinessRuleViolationException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.common.util.AuditLogger;
import com.hospital.module.employee.entity.Employee;
import com.hospital.module.employee.repository.EmployeeRepository;
import com.hospital.module.messaging.dto.ComposeMessageRequest;
import com.hospital.module.messaging.dto.InboxDTO;
import com.hospital.module.messaging.dto.MessageDTO;
import com.hospital.module.messaging.dto.MessageThreadDTO;
import com.hospital.module.messaging.entity.Message;
import com.hospital.module.messaging.mapper.MessageMapper;
import com.hospital.module.messaging.repository.MessageRepository;
import com.hospital.module.patient.entity.Patient;
import com.hospital.module.patient.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for Internal Messaging System
 * Implements HMS-SVC-024 through HMS-SVC-026
 *
 * Migrated from legacy AdminListener.java methods:
 * - composeEmail() -> sendMessage()
 * - viewMessage() -> getInbox()
 * - getAllMessagesForEmployee() -> getInbox()
 * - getAllUnreadMessagesForEmployee() -> getUnreadMessages()
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class MessagingService {

    private final MessageRepository messageRepository;
    private final EmployeeRepository employeeRepository;
    private final PatientRepository patientRepository;
    private final MessageMapper messageMapper;
    private final AuditLogger auditLogger;

    // ========== HMS-SVC-024: MESSAGING SERVICE FOUNDATION ==========
    // Service foundation with dependency injection established above

    // ========== HMS-SVC-025: MESSAGE COMPOSE ==========

    /**
     * Send a new message
     * Migrates from: AdminListener.composeEmail()
     *
     * @param request Message composition request
     * @param senderUsername Username of the sender
     * @return Message DTO
     */
    public MessageDTO sendMessage(ComposeMessageRequest request, String senderUsername) {
        log.debug("Sending message from '{}' - Subject: '{}'", senderUsername, request.getSubject());

        // Validate sender exists
        Employee sender = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(senderUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", senderUsername));

        // Validate recipient (either employee OR patient, not both)
        if (request.getToEmployeeId() != null && request.getToPatientId() != null) {
            throw new BusinessRuleViolationException("Message can be sent to either employee or patient, not both");
        }

        if (request.getToEmployeeId() == null && request.getToPatientId() == null) {
            throw new BusinessRuleViolationException("Message must have a recipient (employee or patient)");
        }

        // Create message entity
        Message message = messageMapper.toEntity(request);
        message.setFromEmployee(sender);
        message.setMessageDate(LocalDateTime.now());
        message.setMessageStatus(false); // false = unread

        // Set recipient
        if (request.getToEmployeeId() != null) {
            Employee recipient = employeeRepository.findById(request.getToEmployeeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getToEmployeeId()));
            message.setToEmployee(recipient);
        } else {
            Patient patient = patientRepository.findById(request.getToPatientId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient", "id", request.getToPatientId()));
            message.setPatient(patient);
        }

        // Save message
        Message savedMessage = messageRepository.save(message);

        log.info("Message sent successfully - ID: {}, From: {} To: {}",
                savedMessage.getId(),
                sender.getFirstName(),
                savedMessage.getToEmployee() != null ? savedMessage.getToEmployee().getFirstName() :
                        savedMessage.getPatient().getName());

        // Audit log
        Long recipientId = savedMessage.getToEmployee() != null ?
                savedMessage.getToEmployee().getId() : savedMessage.getPatient().getId();
        auditLogger.logMessageSent(savedMessage.getId(), sender.getId(), recipientId, senderUsername);

        // Convert to DTO and return
        return messageMapper.toDTO(savedMessage);
    }

    /**
     * Compose message (simplified method)
     *
     * @param subject Message subject
     * @param body Message body
     * @param recipientId Recipient ID (employee or patient)
     * @param senderUsername Sender username
     * @return Message DTO
     */
    public MessageDTO composeMessage(String subject, String body, Long recipientId, String senderUsername) {
        log.debug("Composing message from '{}' to recipient ID: {}", senderUsername, recipientId);

        // Try to find recipient as employee first
        boolean isEmployee = employeeRepository.existsById(recipientId);

        ComposeMessageRequest request = ComposeMessageRequest.builder()
                .subject(subject)
                .messageBody(body)
                .toEmployeeId(isEmployee ? recipientId : null)
                .toPatientId(!isEmployee ? recipientId : null)
                .build();

        return sendMessage(request, senderUsername);
    }

    /**
     * Reply to a message
     *
     * @param messageId Original message ID
     * @param replyBody Reply message body
     * @param senderUsername Username of the user replying
     * @return Reply message DTO
     */
    public MessageDTO replyToMessage(Long messageId, String replyBody, String senderUsername) {
        log.debug("Replying to message ID: {} by user: {}", messageId, senderUsername);

        // Find original message
        Message originalMessage = messageRepository.findByIdAndDeletedFalse(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message", "id", messageId));

        // Create reply
        ComposeMessageRequest replyRequest = ComposeMessageRequest.builder()
                .subject("Re: " + originalMessage.getSubject())
                .messageBody(replyBody)
                .toEmployeeId(originalMessage.getFromEmployee().getId())
                .build();

        return sendMessage(replyRequest, senderUsername);
    }

    /**
     * Get message thread with replies
     *
     * @param messageId Message ID
     * @return Message thread DTO
     */
    @Transactional(readOnly = true)
    public MessageThreadDTO getMessageThread(Long messageId) {
        log.debug("Getting message thread for message ID: {}", messageId);

        Message message = messageRepository.findByIdAndDeletedFalse(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message", "id", messageId));

        // For MVP, we don't have a reply tracking system
        // So we just return the original message
        MessageDTO messageDTO = messageMapper.toDTO(message);

        return MessageThreadDTO.builder()
                .originalMessage(messageDTO)
                .replies(new ArrayList<>())
                .totalReplies(0)
                .build();
    }

    // ========== HMS-SVC-026: MESSAGE ROUTING ==========

    /**
     * Route message to recipient
     * In the current implementation, messages are already routed on send
     * This method provides explicit routing confirmation
     *
     * @param messageId Message ID
     * @return Success message
     */
    public String routeMessage(Long messageId) {
        log.debug("Routing message ID: {}", messageId);

        // Validate message exists
        Message message = messageRepository.findByIdAndDeletedFalse(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message", "id", messageId));

        log.info("Message ID: {} routed to recipient: {}",
                messageId,
                message.getToEmployee() != null ? message.getToEmployee().getFirstName() :
                        message.getPatient().getName());

        return String.format("Message routed successfully to %s",
                message.getToEmployee() != null ? message.getToEmployee().getFirstName() :
                        message.getPatient().getName());
    }

    /**
     * Mark message as read
     * Migrates from: Message.markAsRead() entity method
     *
     * @param messageId Message ID
     * @param username Username of user marking as read
     * @return Updated message DTO
     */
    public MessageDTO markAsRead(Long messageId, String username) {
        log.debug("Marking message ID: {} as read by user: {}", messageId, username);

        // Find message
        Message message = messageRepository.findByIdAndDeletedFalse(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message", "id", messageId));

        // Validate user is the recipient
        Employee user = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(username)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", username));

        if (message.getToEmployee() != null && !message.getToEmployee().getId().equals(user.getId())) {
            throw new BusinessRuleViolationException("Only the recipient can mark a message as read");
        }

        // Mark as read
        message.markAsRead();
        Message updatedMessage = messageRepository.save(message);

        log.info("Message ID: {} marked as read by user: {}", messageId, username);

        // Audit log
        auditLogger.logMessageRead(messageId, username);

        return messageMapper.toDTO(updatedMessage);
    }

    /**
     * Mark message as unread
     *
     * @param messageId Message ID
     * @param username Username of user marking as unread
     * @return Updated message DTO
     */
    public MessageDTO markAsUnread(Long messageId, String username) {
        log.debug("Marking message ID: {} as unread by user: {}", messageId, username);

        // Find message
        Message message = messageRepository.findByIdAndDeletedFalse(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message", "id", messageId));

        // Validate user is the recipient
        Employee user = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(username)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", username));

        if (message.getToEmployee() != null && !message.getToEmployee().getId().equals(user.getId())) {
            throw new BusinessRuleViolationException("Only the recipient can mark a message as unread");
        }

        // Mark as unread
        message.markAsUnread();
        Message updatedMessage = messageRepository.save(message);

        log.info("Message ID: {} marked as unread by user: {}", messageId, username);

        return messageMapper.toDTO(updatedMessage);
    }

    /**
     * Get unread messages for a user
     * Migrates from: HospitalService.getAllUnreadMessagesForEmployee()
     *
     * @param username Username
     * @return List of unread messages
     */
    @Transactional(readOnly = true)
    public List<MessageDTO> getUnreadMessages(String username) {
        log.debug("Getting unread messages for user: {}", username);

        // Find employee
        Employee employee = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(username)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", username));

        // Get unread messages
        List<Message> unreadMessages = messageRepository.findAllUnreadMessagesForEmployee(employee.getId());

        log.info("Found {} unread messages for user: {}", unreadMessages.size(), username);

        return unreadMessages.stream()
                .map(messageMapper::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get inbox for a user with pagination
     * Migrates from: AdminListener.viewMessage() / getAllMessagesForEmployee()
     *
     * @param username Username
     * @param pageable Pagination parameters
     * @return Page of messages
     */
    @Transactional(readOnly = true)
    public Page<MessageDTO> getInbox(String username, Pageable pageable) {
        log.debug("Getting inbox for user: {}", username);

        // Find employee
        Employee employee = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(username)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", username));

        // Get messages with pagination
        Page<Message> messagesPage = messageRepository.findAllMessagesForEmployee(employee.getId(), pageable);

        log.info("Retrieved {} messages for user: {}", messagesPage.getTotalElements(), username);

        return messagesPage.map(messageMapper::toDTO);
    }

    /**
     * Get inbox summary with unread count
     *
     * @param username Username
     * @return Inbox summary DTO
     */
    @Transactional(readOnly = true)
    public InboxDTO getInboxSummary(String username) {
        log.debug("Getting inbox summary for user: {}", username);

        // Find employee
        Employee employee = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(username)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", username));

        // Get statistics
        long totalMessages = messageRepository.findAllMessagesForEmployee(employee.getId()).size();
        long unreadMessages = messageRepository.countUnreadMessagesForEmployee(employee.getId());

        // Get recent messages (last 5)
        Page<Message> recentMessagesPage = messageRepository.findAllMessagesForEmployee(
                employee.getId(), PageRequest.of(0, 5));
        List<MessageDTO> recentMessages = recentMessagesPage.getContent().stream()
                .map(messageMapper::toDTO)
                .collect(Collectors.toList());

        log.info("Inbox summary for user: {} - Total: {}, Unread: {}", username, totalMessages, unreadMessages);

        return InboxDTO.builder()
                .username(username)
                .totalMessages(totalMessages)
                .unreadMessages(unreadMessages)
                .recentMessages(recentMessages)
                .build();
    }

    /**
     * Get sent messages for a user
     * Migrates from: HospitalService.getAllMessagesSentByEmployee()
     *
     * @param username Username
     * @param pageable Pagination parameters
     * @return Page of sent messages
     */
    @Transactional(readOnly = true)
    public Page<MessageDTO> getSentMessages(String username, Pageable pageable) {
        log.debug("Getting sent messages for user: {}", username);

        // Find employee
        Employee employee = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(username)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", username));

        // Get sent messages with pagination
        Page<Message> sentMessagesPage = messageRepository.findAllMessagesSentByEmployee(employee.getId(), pageable);

        log.info("Retrieved {} sent messages for user: {}", sentMessagesPage.getTotalElements(), username);

        return sentMessagesPage.map(messageMapper::toDTO);
    }

    /**
     * Search messages for a user
     *
     * @param username Username
     * @param keyword Search keyword
     * @return List of matching messages
     */
    @Transactional(readOnly = true)
    public List<MessageDTO> searchMessages(String username, String keyword) {
        log.debug("Searching messages for user: {} with keyword: {}", username, keyword);

        // Find employee
        Employee employee = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(username)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", username));

        // Search messages
        List<Message> messages = messageRepository.searchMessagesForEmployee(employee.getId(), keyword);

        log.info("Found {} messages matching keyword '{}' for user: {}", messages.size(), keyword, username);

        return messages.stream()
                .map(messageMapper::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get message by ID
     *
     * @param messageId Message ID
     * @return Message DTO
     */
    @Transactional(readOnly = true)
    public MessageDTO getMessageById(Long messageId) {
        log.debug("Getting message by ID: {}", messageId);

        Message message = messageRepository.findByIdAndDeletedFalse(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message", "id", messageId));

        return messageMapper.toDTO(message);
    }

    /**
     * Delete message (soft delete)
     *
     * @param messageId Message ID
     * @param username Username of user deleting message
     */
    public void deleteMessage(Long messageId, String username) {
        log.debug("Deleting message ID: {} by user: {}", messageId, username);

        // Find message
        Message message = messageRepository.findByIdAndDeletedFalse(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message", "id", messageId));

        // Validate user can delete (sender or recipient)
        Employee user = employeeRepository.findByUsernameIgnoreCaseAndDeletedFalse(username)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "username", username));

        boolean canDelete = message.getFromEmployee().getId().equals(user.getId()) ||
                (message.getToEmployee() != null && message.getToEmployee().getId().equals(user.getId()));

        if (!canDelete) {
            throw new BusinessRuleViolationException("Only sender or recipient can delete a message");
        }

        // Soft delete
        message.setDeleted(true);
        messageRepository.save(message);

        log.info("Message ID: {} deleted by user: {}", messageId, username);
    }

    /**
     * Get messages for a patient
     *
     * @param patientId Patient ID
     * @return List of messages
     */
    @Transactional(readOnly = true)
    public List<MessageDTO> getMessagesForPatient(Long patientId) {
        log.debug("Getting messages for patient ID: {}", patientId);

        // Validate patient exists
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient", "id", patientId);
        }

        List<Message> messages = messageRepository.findAllMessagesForPatient(patientId);

        log.info("Found {} messages for patient ID: {}", messages.size(), patientId);

        return messages.stream()
                .map(messageMapper::toDTO)
                .collect(Collectors.toList());
    }
}
