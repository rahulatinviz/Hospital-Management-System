package com.hospital.module.room.service;

import com.hospital.common.exception.BusinessRuleViolationException;
import com.hospital.common.exception.DuplicateResourceException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.common.util.AuditLogger;
import com.hospital.module.room.dto.CreateRoomRequest;
import com.hospital.module.room.dto.RoomDTO;
import com.hospital.module.room.dto.UpdateRoomRequest;
import com.hospital.module.room.entity.Room;
import com.hospital.module.room.entity.RoomType;
import com.hospital.module.room.mapper.RoomMapper;
import com.hospital.module.room.repository.RoomRepository;
import com.hospital.module.room.repository.RoomTypeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service for Room Management
 * Implements HMS-SVC-027
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class RoomManagementService {

    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final RoomMapper roomMapper;
    private final AuditLogger auditLogger;

    public RoomDTO createRoom(CreateRoomRequest request, String createdBy) {
        log.debug("Creating room with number: {}", request.getRoomNumber());

        // Validate room number uniqueness
        if (roomRepository.existsByRoomNumber(request.getRoomNumber())) {
            throw new DuplicateResourceException("Room", "roomNumber", request.getRoomNumber());
        }

        // Get room type
        RoomType roomType = roomTypeRepository.findById(request.getRoomTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("RoomType", "id", request.getRoomTypeId()));

        // Create room
        Room room = new Room();
        room.setRoomNumber(request.getRoomNumber());
        room.setNumberOfBeds(request.getNumberOfBeds());
        room.setNumberOfAvailableBeds(request.getNumberOfBeds()); // Initially all beds available
        room.setRoomType(roomType);

        Room savedRoom = roomRepository.save(room);

        log.info("Room created successfully with ID: {}", savedRoom.getId());
        auditLogger.logAuditEvent(createdBy, "ROOM_CREATED", "Room " + savedRoom.getRoomNumber() + " created");

        return roomMapper.toDTO(savedRoom);
    }

    public RoomDTO updateRoom(UpdateRoomRequest request, String updatedBy) {
        log.debug("Updating room with ID: {}", request.getId());

        Room room = roomRepository.findById(request.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Room", "id", request.getId()));

        // Validate room number uniqueness (excluding current room)
        if (!room.getRoomNumber().equals(request.getRoomNumber())) {
            if (roomRepository.existsByRoomNumber(request.getRoomNumber())) {
                throw new DuplicateResourceException("Room", "roomNumber", request.getRoomNumber());
            }
        }

        // Get room type
        RoomType roomType = roomTypeRepository.findById(request.getRoomTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("RoomType", "id", request.getRoomTypeId()));

        // Update fields
        room.setRoomNumber(request.getRoomNumber());

        // Handle bed count changes
        int bedDifference = request.getNumberOfBeds() - room.getNumberOfBeds();
        room.setNumberOfBeds(request.getNumberOfBeds());
        room.setNumberOfAvailableBeds(room.getNumberOfAvailableBeds() + bedDifference);

        room.setRoomType(roomType);

        Room updatedRoom = roomRepository.save(room);

        log.info("Room updated successfully with ID: {}", updatedRoom.getId());
        auditLogger.logAuditEvent(updatedBy, "ROOM_UPDATED", "Room " + updatedRoom.getRoomNumber() + " updated");

        return roomMapper.toDTO(updatedRoom);
    }

    public void deleteRoom(Long roomId, String deletedBy) {
        log.debug("Deleting room with ID: {}", roomId);

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room", "id", roomId));

        // Check if room has any bookings
        if (room.getNumberOfAvailableBeds() < room.getNumberOfBeds()) {
            throw new BusinessRuleViolationException("Cannot delete room with active bookings");
        }

        roomRepository.delete(room);

        log.info("Room deleted successfully with ID: {}", roomId);
        auditLogger.logAuditEvent(deletedBy, "ROOM_DELETED", "Room " + room.getRoomNumber() + " deleted");
    }

    @Transactional(readOnly = true)
    public RoomDTO getRoomById(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room", "id", roomId));
        return roomMapper.toDTO(room);
    }

    @Transactional(readOnly = true)
    public Page<RoomDTO> getAllRooms(Pageable pageable) {
        return roomRepository.findAll(pageable).map(roomMapper::toDTO);
    }

    /**
     * Get available rooms with optional room type filter
     */
    @Transactional(readOnly = true)
    public java.util.List<RoomDTO> getAvailableRooms(Long roomTypeId) {
        log.debug("Getting available rooms with room type filter: {}", roomTypeId);

        java.util.List<Room> availableRooms;
        if (roomTypeId != null) {
            // Filter by room type
            availableRooms = roomRepository.findAllAvailableRooms().stream()
                    .filter(room -> room.getRoomType().getId().equals(roomTypeId))
                    .collect(java.util.stream.Collectors.toList());
        } else {
            // Get all available rooms
            availableRooms = roomRepository.findAllAvailableRooms();
        }

        return availableRooms.stream()
                .map(roomMapper::toDTO)
                .collect(java.util.stream.Collectors.toList());
    }
}
