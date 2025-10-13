package com.hospital.module.employee.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * XrayTechnician Entity - Extends Employee to represent X-ray technicians in the hospital
 * Uses JOINED inheritance strategy
 */
@Entity
@Table(name = "xray_technician")
@PrimaryKeyJoinColumn(name = "employee_id")
@Getter
@Setter
@NoArgsConstructor
@ToString(callSuper = true)
public class XrayTechnician extends Employee {
    // X-ray technician-specific fields can be added here in future if needed
}
