package com.hospital.module.room.controller;

import com.hospital.module.room.dto.CreateRoomRequest;
import com.hospital.module.room.dto.RoomDTO;
import com.hospital.module.room.dto.UpdateRoomRequest;
import com.hospital.module.room.service.RoomManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * REST Controller for Room Management
 * Implements HMS-CTL-004: Room Controller REST API
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/rooms")
@RequiredArgsConstructor
@Validated
@Tag(name = "Room Management", description = "APIs for managing hospital rooms and their availability")
@SecurityRequirement(name = "Bearer Authentication")
public class RoomController {

    private final RoomManagementService roomManagementService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'NURSE')")
    @Operation(summary = "List all rooms", description = "Retrieve a paginated list of all hospital rooms")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved rooms"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<Page<RoomDTO>> getAllRooms(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.debug("GET /api/v1/rooms - page: {}, size: {}", page, size);

        Sort.Direction direction = "DESC".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<RoomDTO> rooms = roomManagementService.getAllRooms(pageable);

        return ResponseEntity.ok(rooms);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'NURSE', 'DOCTOR')")
    @Operation(summary = "Get room by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Room found"),
            @ApiResponse(responseCode = "404", description = "Room not found")
    })
    public ResponseEntity<RoomDTO> getRoomById(@PathVariable Long id) {
        log.debug("GET /api/v1/rooms/{}", id);
        RoomDTO room = roomManagementService.getRoomById(id);
        return ResponseEntity.ok(room);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create new room")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Room created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "409", description = "Room number already exists")
    })
    public ResponseEntity<RoomDTO> createRoom(
            @Valid @RequestBody CreateRoomRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/rooms - Creating room: {}", request.getRoomNumber());

        RoomDTO createdRoom = roomManagementService.createRoom(request, user.getUsername());

        URI location = URI.create("/api/v1/rooms/" + createdRoom.getId());
        return ResponseEntity.created(location).body(createdRoom);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update room")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Room updated successfully"),
            @ApiResponse(responseCode = "404", description = "Room not found")
    })
    public ResponseEntity<RoomDTO> updateRoom(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRoomRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("PUT /api/v1/rooms/{}", id);
        request.setId(id);

        RoomDTO updatedRoom = roomManagementService.updateRoom(request, user.getUsername());

        return ResponseEntity.ok(updatedRoom);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete room")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Room deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Room not found")
    })
    public ResponseEntity<Void> deleteRoom(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("DELETE /api/v1/rooms/{}", id);

        roomManagementService.deleteRoom(id, user.getUsername());

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/available")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'NURSE')")
    @Operation(summary = "Get available rooms", description = "Retrieve rooms with available beds")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved available rooms")
    public ResponseEntity<List<RoomDTO>> getAvailableRooms(
            @RequestParam(required = false) Long roomTypeId) {

        log.debug("GET /api/v1/rooms/available - roomTypeId: {}", roomTypeId);

        List<RoomDTO> availableRooms = roomManagementService.getAvailableRooms(roomTypeId);

        return ResponseEntity.ok(availableRooms);
    }
}
