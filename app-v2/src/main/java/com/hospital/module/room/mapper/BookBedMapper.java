package com.hospital.module.room.mapper;

import com.hospital.module.room.dto.BedAvailabilityDTO;
import com.hospital.module.room.dto.BookBedDTO;
import com.hospital.module.room.dto.BookBedRequest;
import com.hospital.module.room.dto.UpdateBookBedRequest;
import com.hospital.module.room.entity.BookBed;
import com.hospital.module.room.entity.Room;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

/**
 * MapStruct mapper for BookBed entity
 * Used in HMS-SVC-018 through HMS-SVC-020
 */
@Mapper(componentModel = "spring")
public interface BookBedMapper {

    // ========== BOOKBED MAPPINGS ==========

    /**
     * Convert BookBed entity to BookBedDTO
     */
    @Mapping(target = "patientId", source = "patient.id")
    @Mapping(target = "patientFirstName", source = "patient.name")
    @Mapping(target = "patientFamilyName", source = "patient.familyName")
    @Mapping(target = "patientNationalId", ignore = true) // Patient doesn't have nationalId in this version
    @Mapping(target = "roomId", source = "room.id")
    @Mapping(target = "roomNumber", source = "room.roomNumber")
    @Mapping(target = "roomTypeName", expression = "java(getRoomTypeName(bookBed))")
    @Mapping(target = "numberOfBeds", source = "room.numberOfBeds")
    @Mapping(target = "numberOfAvailableBeds", source = "room.numberOfAvailableBeds")
    BookBedDTO toDTO(BookBed bookBed);

    /**
     * Convert BookBedRequest to BookBed entity
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "patient", ignore = true) // Set manually in service
    @Mapping(target = "room", ignore = true) // Set manually in service
    BookBed toEntity(BookBedRequest request);

    /**
     * Update BookBed entity from UpdateBookBedRequest
     */
    @Mapping(target = "patient", ignore = true) // Set manually in service
    @Mapping(target = "room", ignore = true) // Set manually in service
    void updateEntityFromDTO(UpdateBookBedRequest request, @org.mapstruct.MappingTarget BookBed bookBed);

    // ========== BED AVAILABILITY MAPPINGS ==========

    /**
     * Convert Room entity to BedAvailabilityDTO
     */
    @Mapping(target = "roomId", source = "id")
    @Mapping(target = "roomNumber", source = "roomNumber")
    @Mapping(target = "roomTypeName", expression = "java(getRoomTypeNameFromRoom(room))")
    @Mapping(target = "roomTypeCost", expression = "java(getRoomTypeCost(room))")
    @Mapping(target = "totalBeds", source = "numberOfBeds")
    @Mapping(target = "availableBeds", source = "numberOfAvailableBeds")
    @Mapping(target = "occupiedBeds", expression = "java(calculateOccupiedBeds(room))")
    @Mapping(target = "hasAvailability", expression = "java(room.hasBedAvailable())")
    @Mapping(target = "occupancyRate", expression = "java(calculateOccupancyRate(room))")
    @Mapping(target = "activeBookings", ignore = true) // Set in service
    @Mapping(target = "availabilityStatus", expression = "java(determineAvailabilityStatus(room))")
    BedAvailabilityDTO toAvailabilityDTO(Room room);

    // ========== HELPER METHODS ==========

    /**
     * Get room type name from BookBed
     */
    @Named("getRoomTypeName")
    default String getRoomTypeName(BookBed bookBed) {
        if (bookBed.getRoom() == null || bookBed.getRoom().getRoomType() == null) {
            return null;
        }
        return bookBed.getRoom().getRoomType().getTypeOfRoom();
    }

    /**
     * Get room type name from Room
     */
    @Named("getRoomTypeNameFromRoom")
    default String getRoomTypeNameFromRoom(Room room) {
        if (room == null || room.getRoomType() == null) {
            return null;
        }
        return room.getRoomType().getTypeOfRoom();
    }

    /**
     * Get room type cost
     */
    @Named("getRoomTypeCost")
    default java.math.BigDecimal getRoomTypeCost(Room room) {
        if (room == null || room.getRoomType() == null) {
            return null;
        }
        return room.getRoomType().getRoomCost();
    }

    /**
     * Calculate occupied beds
     */
    @Named("calculateOccupiedBeds")
    default Integer calculateOccupiedBeds(Room room) {
        if (room == null || room.getNumberOfBeds() == null || room.getNumberOfAvailableBeds() == null) {
            return 0;
        }
        return room.getNumberOfBeds() - room.getNumberOfAvailableBeds();
    }

    /**
     * Calculate occupancy rate (percentage)
     */
    @Named("calculateOccupancyRate")
    default Double calculateOccupancyRate(Room room) {
        if (room == null || room.getNumberOfBeds() == null || room.getNumberOfBeds() == 0) {
            return 0.0;
        }
        int occupied = calculateOccupiedBeds(room);
        return (occupied * 100.0) / room.getNumberOfBeds();
    }

    /**
     * Determine availability status
     */
    @Named("determineAvailabilityStatus")
    default String determineAvailabilityStatus(Room room) {
        if (room == null || room.getNumberOfAvailableBeds() == null) {
            return "UNKNOWN";
        }
        if (room.getNumberOfAvailableBeds() == 0) {
            return "FULLY_OCCUPIED";
        } else if (room.getNumberOfAvailableBeds() < room.getNumberOfBeds()) {
            return "PARTIALLY_AVAILABLE";
        } else {
            return "AVAILABLE";
        }
    }
}
