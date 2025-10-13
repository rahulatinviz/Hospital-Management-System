package com.hospital.module.room.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO for bed availability information
 * Used in HMS-SVC-020: Bed Availability Check
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BedAvailabilityDTO {

    private Long roomId;
    private Integer roomNumber;
    private String roomTypeName;
    private BigDecimal roomTypeCost;
    private Integer totalBeds;
    private Integer availableBeds;
    private Integer occupiedBeds;
    private Boolean hasAvailability;
    private Double occupancyRate; // Percentage of occupied beds

    // Additional information
    private Integer activeBookings;
    private String availabilityStatus; // "AVAILABLE", "PARTIALLY_AVAILABLE", "FULLY_OCCUPIED"
}
