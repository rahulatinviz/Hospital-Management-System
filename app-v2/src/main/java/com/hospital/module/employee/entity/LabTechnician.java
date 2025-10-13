package com.hospital.module.employee.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * LabTechnician Entity - Extends Employee to represent lab technicians in the hospital
 * Uses JOINED inheritance strategy
 */
@Entity
@Table(name = "lab_technician")
@PrimaryKeyJoinColumn(name = "employee_id")
@Getter
@Setter
@NoArgsConstructor
@ToString(callSuper = true)
public class LabTechnician extends Employee {
    // Lab technician-specific fields can be added here in future if needed
}
