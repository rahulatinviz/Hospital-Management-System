package com.hospital.module.room.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for updating an existing room
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRoomRequest {

    @NotNull(message = "Room ID is required")
    private Long id;

    @NotNull(message = "Room number is required")
    private Integer roomNumber;

    @NotNull(message = "Number of beds is required")
    @Min(value = 1, message = "Number of beds must be at least 1")
    private Integer numberOfBeds;

    @NotNull(message = "Room type ID is required")
    private Long roomTypeId;
}
