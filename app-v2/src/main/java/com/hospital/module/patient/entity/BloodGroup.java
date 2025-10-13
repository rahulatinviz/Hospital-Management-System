package com.hospital.module.patient.entity;

import com.hospital.common.entity.BaseAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * BloodGroup Entity - Represents blood group types for patients
 * (e.g., A+, A-, B+, B-, AB+, AB-, O+, O-)
 */
@Entity
@Table(
    name = "blood_group",
    indexes = {
        @Index(name = "idx_blood_group_name", columnList = "blood_group_name", unique = true)
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
@EqualsAndHashCode(of = "id", callSuper = false)
public class BloodGroup extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Blood group name is required")
    @Size(max = 10, message = "Blood group name cannot exceed 10 characters")
    @Pattern(regexp = "^(A|B|AB|O)[+-]$", message = "Blood group must be valid (A+, A-, B+, B-, AB+, AB-, O+, O-)")
    @Column(name = "blood_group_name", nullable = false, unique = true, length = 10)
    private String bloodGroupName;
}
