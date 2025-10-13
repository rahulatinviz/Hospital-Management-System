package com.hospital.module.employee.entity;

import com.hospital.common.entity.BaseAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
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

import java.time.LocalDate;

/**
 * NurseServiceTime Entity - Represents nurse shift assignments
 * Links nurses to their shift times and departments for specific dates
 */
@Entity
@Table(
    name = "nurse_service_time",
    indexes = {
        @Index(name = "idx_nurse_service_time_nurse", columnList = "nurse_id"),
        @Index(name = "idx_nurse_service_time_shift", columnList = "shift_time_id"),
        @Index(name = "idx_nurse_service_time_date", columnList = "service_date")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"nurse", "shiftTime"})
@EqualsAndHashCode(of = "id", callSuper = false)
public class NurseServiceTime extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Service date is required")
    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    @NotBlank(message = "Department is required")
    @Size(max = 100, message = "Department cannot exceed 100 characters")
    @Column(name = "department", nullable = false, length = 100)
    private String department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nurse_id", nullable = false)
    @NotNull(message = "Nurse is required")
    private Nurse nurse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_time_id", nullable = false)
    @NotNull(message = "Shift time is required")
    private ShiftTime shiftTime;
}
