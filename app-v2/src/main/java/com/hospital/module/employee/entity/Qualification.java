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
 * Qualification Entity - Represents educational qualifications of employees
 */
@Entity
@Table(
    name = "qualification",
    indexes = {
        @Index(name = "idx_qualification_employee", columnList = "employee_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "employee")
@EqualsAndHashCode(of = "id", callSuper = false)
public class Qualification extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Qualification name is required")
    @Size(max = 200, message = "Qualification name cannot exceed 200 characters")
    @Column(name = "qualification_name", nullable = false, length = 200)
    private String qualificationName;

    @NotBlank(message = "Degree is required")
    @Size(max = 200, message = "Degree cannot exceed 200 characters")
    @Column(name = "degree", nullable = false, length = 200)
    private String degree;

    @NotBlank(message = "Institute name is required")
    @Size(max = 300, message = "Institute name cannot exceed 300 characters")
    @Column(name = "institute_name", nullable = false, length = 300)
    private String instituteName;

    @Column(name = "qualification_date")
    private LocalDate qualificationDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    // Manual setter for employee to ensure bidirectional relationship
    public void setEmployee(Employee employee) {
        this.employee = employee;
    }
}
