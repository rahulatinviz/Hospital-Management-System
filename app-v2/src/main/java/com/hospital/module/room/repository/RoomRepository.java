package com.hospital.module.room.repository;

import com.hospital.module.room.entity.Room;
import com.hospital.module.room.entity.RoomType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Room entity.
 * Manages hospital room and bed availability.
 *
 * Migrates from legacy HospitalService methods:
 * - getAllAvailableRoom()
 * - deleteAllRoomBooked(int roomID)
 */
@Repository
public interface RoomRepository extends JpaRepository<Room, Long>,
                                         JpaSpecificationExecutor<Room> {

    // ========== SOFT DELETE SUPPORT ==========
    Optional<Room> findByIdAndDeletedFalse(Long id);
    List<Room> findAllByDeletedFalse();
    Page<Room> findAllByDeletedFalse(Pageable pageable);

    // ========== PESSIMISTIC LOCKING FOR CONCURRENCY CONTROL ==========
    /**
     * Find room by ID with pessimistic write lock for concurrent bed bookings
     * Used in HMS-SVC-019: Bed Booking Operation
     * Prevents race conditions in bed allocation
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Room r WHERE r.id = :id AND r.deleted = false")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);

    // ========== BASIC QUERIES ==========
    Optional<Room> findByRoomNumberAndDeletedFalse(Integer roomNumber);
    boolean existsByRoomNumber(Integer roomNumber);
    boolean existsByRoomNumberAndIdNot(Integer roomNumber, Long id);

    // ========== AVAILABILITY QUERIES ==========
    /**
     * Find all available rooms (numberOfAvailableBeds > 0)
     * Migrates: getAllAvailableRoom()
     */
    @Query("SELECT r FROM Room r WHERE r.numberOfAvailableBeds > 0 AND r.deleted = false ORDER BY r.roomNumber ASC")
    List<Room> findAllAvailableRooms();

    /**
     * Find available rooms with pagination
     */
    @Query("SELECT r FROM Room r WHERE r.numberOfAvailableBeds > 0 AND r.deleted = false")
    Page<Room> findAllAvailableRooms(Pageable pageable);

    /**
     * Find rooms with no available beds
     */
    @Query("SELECT r FROM Room r WHERE r.numberOfAvailableBeds = 0 AND r.deleted = false")
    List<Room> findFullyOccupiedRooms();

    // ========== ROOM TYPE QUERIES ==========
    List<Room> findByRoomTypeAndDeletedFalse(RoomType roomType);
    Page<Room> findByRoomTypeAndDeletedFalse(RoomType roomType, Pageable pageable);

    /**
     * Find available rooms by room type
     */
    @Query("SELECT r FROM Room r WHERE r.roomType = :roomType AND r.numberOfAvailableBeds > 0 AND r.deleted = false")
    List<Room> findAvailableRoomsByType(@Param("roomType") RoomType roomType);

    // ========== STATISTICS ==========
    /**
     * Get total bed count
     */
    @Query("SELECT SUM(r.numberOfBeds) FROM Room r WHERE r.deleted = false")
    Long getTotalBedCount();

    /**
     * Get available bed count
     */
    @Query("SELECT SUM(r.numberOfAvailableBeds) FROM Room r WHERE r.deleted = false")
    Long getAvailableBedCount();

    /**
     * Get occupied bed count
     */
    @Query("SELECT SUM(r.numberOfBeds - r.numberOfAvailableBeds) FROM Room r WHERE r.deleted = false")
    Long getOccupiedBedCount();

    /**
     * Get room statistics by type
     */
    @Query("SELECT r.roomType, COUNT(r), SUM(r.numberOfBeds), SUM(r.numberOfAvailableBeds) " +
           "FROM Room r WHERE r.deleted = false GROUP BY r.roomType")
    List<Object[]> getRoomStatisticsByType();

    // ========== BULK OPERATIONS ==========
    /**
     * Allocate a bed in a room
     */
    @Modifying
    @Query("UPDATE Room r SET r.numberOfAvailableBeds = r.numberOfAvailableBeds - 1 " +
           "WHERE r.id = :id AND r.numberOfAvailableBeds > 0")
    int allocateBed(@Param("id") Long id);

    /**
     * Release a bed in a room
     */
    @Modifying
    @Query("UPDATE Room r SET r.numberOfAvailableBeds = r.numberOfAvailableBeds + 1 " +
           "WHERE r.id = :id AND r.numberOfAvailableBeds < r.numberOfBeds")
    int releaseBed(@Param("id") Long id);

    // ========== OPTIMIZED FETCH QUERIES ==========
    @EntityGraph(attributePaths = {"roomType"})
    Optional<Room> findWithRoomTypeById(Long id);

    @EntityGraph(attributePaths = {"roomType"})
    @Query("SELECT r FROM Room r WHERE r.deleted = false")
    Page<Room> findAllWithRoomType(Pageable pageable);
}
