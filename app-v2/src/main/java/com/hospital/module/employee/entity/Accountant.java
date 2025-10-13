package com.hospital.module.employee.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Accountant Entity - Extends Employee to represent accountants in the hospital
 * Uses JOINED inheritance strategy
 */
@Entity
@Table(name = "accountant")
@PrimaryKeyJoinColumn(name = "employee_id")
@Getter
@Setter
@NoArgsConstructor
@ToString(callSuper = true)
public class Accountant extends Employee {
    // Accountant-specific fields can be added here in future if needed
}
