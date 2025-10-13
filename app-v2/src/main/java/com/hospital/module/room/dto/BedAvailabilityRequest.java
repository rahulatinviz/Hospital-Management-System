package com.hospital.module.room.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * DTO for checking bed availability
 * Used in HMS-SVC-020: Bed Availability Check
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BedAvailabilityRequest {

    private Long roomId;
    private Long roomTypeId;
    private LocalDate checkDate;
    private String department;
}
