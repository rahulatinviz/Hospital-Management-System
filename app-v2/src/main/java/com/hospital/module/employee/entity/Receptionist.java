package com.hospital.module.employee.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Receptionist Entity - Extends Employee to represent receptionists in the hospital
 * Uses JOINED inheritance strategy
 */
@Entity
@Table(name = "receptionist")
@PrimaryKeyJoinColumn(name = "employee_id")
@Getter
@Setter
@NoArgsConstructor
@ToString(callSuper = true)
public class Receptionist extends Employee {
    // Receptionist-specific fields can be added here in future if needed
}
