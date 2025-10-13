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
 * WorkExperience Entity - Represents work experience history of employees
 */
@Entity
@Table(
    name = "work_experience",
    indexes = {
        @Index(name = "idx_work_experience_employee", columnList = "employee_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "employee")
@EqualsAndHashCode(of = "id", callSuper = false)
public class WorkExperience extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Organization name is required")
    @Size(max = 300, message = "Organization name cannot exceed 300 characters")
    @Column(name = "organization_name", nullable = false, length = 300)
    private String organizationName;

    @NotBlank(message = "Position is required")
    @Size(max = 200, message = "Position cannot exceed 200 characters")
    @Column(name = "position", nullable = false, length = 200)
    private String position;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    // Manual setter for employee to ensure bidirectional relationship
    public void setEmployee(Employee employee) {
        this.employee = employee;
    }
}
