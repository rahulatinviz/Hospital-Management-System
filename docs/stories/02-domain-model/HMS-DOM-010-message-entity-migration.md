# HMS-DOM-010: Message Entity Migration

## Story Information
- **Story ID:** HMS-DOM-010
- **Title:** Migrate Message Entity from Hibernate 4 to Spring Data JPA
- **Module:** Internal Messaging
- **Phase:** 2 (Domain Model Migration)
- **Priority:** Medium
- **Estimated Effort:** 2 hours
- **Dependencies:** HMS-DOM-001 (Employee), HMS-DOM-002 (Patient)

## Description
Migrate internal messaging system for employee-to-employee and employee-to-patient communication with read status tracking.

## Current State
```java
@Entity
@Table(name = "Messages")
public class Message implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "messageId")
    private Integer messageId;

    private String message;
    private Date sentDate;
    private String subject;

    @OneToOne(fetch = FetchType.EAGER, targetEntity = Employee.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "fromemployee_id")
    private Employee fromEmployee;

    @OneToOne(fetch = FetchType.EAGER, targetEntity = Employee.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "toemployee_id")
    private Employee toEmployee;

    @OneToOne(fetch = FetchType.EAGER, targetEntity = Patient.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "patient_id")
    private Patient patient;
}
```

## Target State
```java
@Entity
@Table(name = "message", indexes = {
    @Index(name = "idx_message_sender", columnList = "sender_id"),
    @Index(name = "idx_message_recipient_emp", columnList = "recipient_employee_id"),
    @Index(name = "idx_message_recipient_pat", columnList = "recipient_patient_id"),
    @Index(name = "idx_message_sent_date", columnList = "sent_date"),
    @Index(name = "idx_message_read_status", columnList = "is_read")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id", nullable = false)
    @NotNull(message = "Sender is required")
    private Employee sender;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_employee_id")
    private Employee recipientEmployee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_patient_id")
    private Patient recipientPatient;

    @NotBlank(message = "Subject is required")
    @Size(max = 200)
    @Column(name = "subject", nullable = false, length = 200)
    private String subject;

    @NotBlank(message = "Message content is required")
    @Size(max = 5000)
    @Column(name = "message_content", nullable = false, length = 5000)
    private String messageContent;

    @NotNull
    @Column(name = "sent_date", nullable = false)
    private LocalDateTime sentDate;

    @Column(name = "is_read", nullable = false)
    @Builder.Default
    private Boolean isRead = false;

    @Column(name = "read_date")
    private LocalDateTime readDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "message_type", nullable = false, length = 20)
    @Builder.Default
    private MessageType messageType = MessageType.GENERAL;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", length = 20)
    @Builder.Default
    private MessagePriority priority = MessagePriority.NORMAL;

    @Column(name = "deleted", nullable = false)
    @Builder.Default
    private Boolean deleted = false;

    @PrePersist
    protected void onCreate() {
        if (sentDate == null) {
            sentDate = LocalDateTime.now();
        }
        if (recipientEmployee == null && recipientPatient == null) {
            throw new IllegalStateException("Message must have at least one recipient");
        }
    }

    public void markAsRead() {
        this.isRead = true;
        this.readDate = LocalDateTime.now();
    }
}

enum MessageType {
    GENERAL, URGENT, NOTIFICATION, APPOINTMENT, PRESCRIPTION
}

enum MessagePriority {
    LOW, NORMAL, HIGH, URGENT
}
```

## Acceptance Criteria
1. Sender is Employee (required)
2. Recipient can be Employee OR Patient (at least one required)
3. Subject and content validated (not blank, max length)
4. Sent date auto-set to current timestamp
5. Read status tracking with read date
6. Message type categorization
7. Priority levels
8. markAsRead() method updates status and timestamp

## Business Rules
1. **Sender Required:** Every message must have a sender (employee)
2. **Recipient Required:** Must have employee recipient OR patient recipient
3. **Read Tracking:** Track when message was read
4. **Type Categories:** GENERAL, URGENT, NOTIFICATION, APPOINTMENT, PRESCRIPTION
5. **Priority Levels:** LOW, NORMAL, HIGH, URGENT for filtering
6. **No Editing:** Messages cannot be edited after sending (immutable)

## Database Migration
```sql
-- V2_10__migrate_message_table.sql
ALTER TABLE Messages RENAME TO message;
ALTER TABLE message
    CHANGE COLUMN messageId id BIGINT AUTO_INCREMENT,
    CHANGE COLUMN fromemployee_id sender_id BIGINT NOT NULL,
    CHANGE COLUMN toemployee_id recipient_employee_id BIGINT DEFAULT NULL,
    CHANGE COLUMN patient_id recipient_patient_id BIGINT DEFAULT NULL,
    CHANGE COLUMN message message_content VARCHAR(5000) NOT NULL,
    CHANGE COLUMN subject subject VARCHAR(200) NOT NULL,
    CHANGE COLUMN sentDate sent_date DATETIME NOT NULL,
    ADD COLUMN is_read BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN read_date DATETIME DEFAULT NULL,
    ADD COLUMN message_type VARCHAR(20) NOT NULL DEFAULT 'GENERAL',
    ADD COLUMN priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX idx_message_sender ON message(sender_id);
CREATE INDEX idx_message_recipient_emp ON message(recipient_employee_id);
CREATE INDEX idx_message_recipient_pat ON message(recipient_patient_id);
CREATE INDEX idx_message_sent_date ON message(sent_date);
CREATE INDEX idx_message_read_status ON message(is_read);
```

## Testing
```java
@Test
void message_markAsRead_ShouldUpdateStatusAndDate() {
    Message message = Message.builder()
        .isRead(false)
        .build();

    message.markAsRead();

    assertThat(message.getIsRead()).isTrue();
    assertThat(message.getReadDate()).isNotNull();
}

@Test
void message_WithoutRecipient_ShouldFailOnPrePersist() {
    Message message = Message.builder()
        .sender(new Employee())
        .subject("Test")
        .messageContent("Content")
        // No recipient
        .build();

    assertThatThrownBy(() -> {
        message.onCreate();
    }).isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("must have at least one recipient");
}
```

## Definition of Done
- [ ] Message entity created with all fields
- [ ] MessageType and MessagePriority enums created
- [ ] markAsRead() method implemented
- [ ] @PrePersist validation for recipient
- [ ] Database migration tested
- [ ] DTOs created
- [ ] Unit tests passing
