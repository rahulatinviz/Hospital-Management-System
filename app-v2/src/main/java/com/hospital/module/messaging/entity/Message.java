package com.hospital.module.messaging.entity;

import com.hospital.common.entity.BaseAuditEntity;
import com.hospital.module.employee.entity.Employee;
import com.hospital.module.patient.entity.Patient;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * Message Entity - Represents messages/communications in the hospital system
 * Can be sent between employees or from employees to patients
 */
@Entity
@Table(
    name = "message",
    indexes = {
        @Index(name = "idx_message_from_employee", columnList = "from_employee_id"),
        @Index(name = "idx_message_to_employee", columnList = "to_employee_id"),
        @Index(name = "idx_message_patient", columnList = "patient_id"),
        @Index(name = "idx_message_date", columnList = "message_date"),
        @Index(name = "idx_message_status", columnList = "message_status")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"fromEmployee", "toEmployee", "patient"})
@EqualsAndHashCode(of = "id", callSuper = false)
public class Message extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Subject is required")
    @Size(max = 500, message = "Subject cannot exceed 500 characters")
    @Column(name = "subject", nullable = false, length = 500)
    private String subject;

    @NotBlank(message = "Message body is required")
    @Lob
    @Column(name = "message_body", nullable = false, columnDefinition = "TEXT")
    private String messageBody;

    @NotNull(message = "Message date is required")
    @Column(name = "message_date", nullable = false)
    private LocalDateTime messageDate;

    @NotNull(message = "Message status is required")
    @Column(name = "message_status", nullable = false)
    @Builder.Default
    private Boolean messageStatus = false; // false = unread, true = read

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_employee_id", nullable = false)
    @NotNull(message = "From employee is required")
    private Employee fromEmployee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_employee_id")
    private Employee toEmployee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id")
    private Patient patient;

    // Business logic method to mark message as read
    public void markAsRead() {
        this.messageStatus = true;
    }

    // Business logic method to mark message as unread
    public void markAsUnread() {
        this.messageStatus = false;
    }
}
