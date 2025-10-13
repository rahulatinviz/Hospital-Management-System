package com.hospital.module.room.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for Room response
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomDTO {

    private Long id;
    private Integer roomNumber;
    private Integer numberOfBeds;
    private Integer numberOfAvailableBeds;
    private RoomTypeDTO roomType;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
