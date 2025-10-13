package com.hospital.module.clinical.entity;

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

import java.time.LocalDate;

/**
 * Disease Entity - Represents disease diagnoses for patients
 */
@Entity
@Table(
    name = "disease",
    indexes = {
        @Index(name = "idx_disease_patient", columnList = "patient_id"),
        @Index(name = "idx_disease_employee", columnList = "employee_id"),
        @Index(name = "idx_disease_date", columnList = "disease_date")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"patient", "employee"})
@EqualsAndHashCode(of = "id", callSuper = false)
public class Disease extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Disease name is required")
    @Size(max = 300, message = "Disease name cannot exceed 300 characters")
    @Column(name = "disease_name", nullable = false, length = 300)
    private String diseaseName;

    @Lob
    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

    @NotNull(message = "Disease date is required")
    @Column(name = "disease_date", nullable = false)
    private LocalDate diseaseDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", nullable = false)
    @NotNull(message = "Patient is required")
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    @NotNull(message = "Doctor/Employee is required")
    private Employee employee;
}
