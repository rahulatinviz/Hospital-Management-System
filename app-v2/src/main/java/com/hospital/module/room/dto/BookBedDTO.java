package com.hospital.module.room.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for BookBed entity
 * Used in HMS-SVC-019: Bed Booking Operation
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookBedDTO {

    private Long id;
    private LocalDateTime datePlaced;
    private String department;
    private Boolean status;

    // Patient information
    private Long patientId;
    private String patientFirstName;
    private String patientFamilyName;
    private String patientNationalId;

    // Room information
    private Long roomId;
    private Integer roomNumber;
    private String roomTypeName;
    private Integer numberOfBeds;
    private Integer numberOfAvailableBeds;

    // Audit fields
    private LocalDateTime createdDate;
    private LocalDateTime lastModifiedDate;
    private Boolean deleted;
}
