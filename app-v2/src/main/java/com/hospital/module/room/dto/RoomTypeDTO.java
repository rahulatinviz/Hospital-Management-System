package com.hospital.module.room.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for Room Type
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomTypeDTO {

    private Long id;
    private String typeName;
    private String description;
}
