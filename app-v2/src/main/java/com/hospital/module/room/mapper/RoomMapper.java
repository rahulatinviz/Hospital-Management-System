package com.hospital.module.room.mapper;

import com.hospital.module.room.dto.RoomDTO;
import com.hospital.module.room.dto.RoomTypeDTO;
import com.hospital.module.room.entity.Room;
import com.hospital.module.room.entity.RoomType;
import org.mapstruct.Mapper;

import java.util.List;

/**
 * MapStruct mapper for Room entity and DTOs
 */
@Mapper(componentModel = "spring")
public interface RoomMapper {

    RoomDTO toDTO(Room room);

    List<RoomDTO> toDTOList(List<Room> rooms);

    RoomTypeDTO roomTypeToDTO(RoomType roomType);
}
