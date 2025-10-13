package com.hospital.module.employee.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Doctor Entity - Extends Employee to represent doctors in the hospital
 * Uses JOINED inheritance strategy
 */
@Entity
@Table(name = "doctor")
@PrimaryKeyJoinColumn(name = "employee_id")
@Getter
@Setter
@NoArgsConstructor
@ToString(callSuper = true)
public class Doctor extends Employee {
    // Doctor-specific fields can be added here in future if needed
    // Currently, doctors are employees with Doctor category
}
