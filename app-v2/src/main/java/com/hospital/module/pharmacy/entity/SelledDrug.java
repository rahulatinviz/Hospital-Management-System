package com.hospital.module.pharmacy.entity;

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
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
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
 * SelledDrug Entity - Represents drug sales/dispensing transactions
 */
@Entity
@Table(
    name = "selled_drug",
    indexes = {
        @Index(name = "idx_selled_drug_patient", columnList = "patient_id"),
        @Index(name = "idx_selled_drug_pharmacist", columnList = "pharmacist_id"),
        @Index(name = "idx_selled_drug_drug", columnList = "drug_id"),
        @Index(name = "idx_selled_drug_date", columnList = "selled_date")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"drug", "pharmacist", "patient"})
@EqualsAndHashCode(of = "id", callSuper = false)
public class SelledDrug extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Size(max = 50, message = "Unit per day cannot exceed 50 characters")
    @Column(name = "unit_per_day", length = 50)
    private String unitPerDay;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @NotNull(message = "Selled date is required")
    @Column(name = "selled_date", nullable = false)
    private LocalDate selledDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "drug_id", nullable = false)
    @NotNull(message = "Drug is required")
    private Drug drug;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pharmacist_id", nullable = false)
    @NotNull(message = "Pharmacist is required")
    private Employee pharmacist;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", nullable = false)
    @NotNull(message = "Patient is required")
    private Patient patient;
}
