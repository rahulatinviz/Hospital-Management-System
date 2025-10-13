package com.hospital.module.room.repository;

import com.hospital.module.room.entity.BookBed;
import com.hospital.module.room.entity.Room;
import com.hospital.module.patient.entity.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for BookBed entity.
 * Manages bed bookings and allocations.
 *
 * Migrates from legacy HospitalService method:
 * - deleteAllRoomBooked(int roomID)
 */
@Repository
public interface BookBedRepository extends JpaRepository<BookBed, Long>,
                                            JpaSpecificationExecutor<BookBed> {

    // ========== SOFT DELETE SUPPORT ==========
    Optional<BookBed> findByIdAndDeletedFalse(Long id);
    List<BookBed> findAllByDeletedFalse();
    Page<BookBed> findAllByDeletedFalse(Pageable pageable);

    // ========== PATIENT QUERIES ==========
    @Query("SELECT bb FROM BookBed bb WHERE bb.patient.id = :patientId AND bb.deleted = false ORDER BY bb.datePlaced DESC")
    List<BookBed> findByPatientIdAndDeletedFalse(@Param("patientId") Long patientId);

    @Query("SELECT bb FROM BookBed bb WHERE bb.patient.id = :patientId AND bb.status = true AND bb.deleted = false")
    List<BookBed> findActiveBookingsForPatient(@Param("patientId") Long patientId);

    // ========== ROOM QUERIES ==========
    @Query("SELECT bb FROM BookBed bb WHERE bb.room.id = :roomId AND bb.deleted = false ORDER BY bb.datePlaced DESC")
    List<BookBed> findByRoomIdAndDeletedFalse(@Param("roomId") Long roomId);

    @Query("SELECT bb FROM BookBed bb WHERE bb.room.id = :roomId AND bb.status = true AND bb.deleted = false")
    List<BookBed> findActiveBookingsForRoom(@Param("roomId") Long roomId);

    /**
     * Delete all bookings for a room
     * Migrates: deleteAllRoomBooked(int roomID)
     */
    @Modifying
    @Query("UPDATE BookBed bb SET bb.deleted = true WHERE bb.room.id = :roomId")
    int deleteAllRoomBookings(@Param("roomId") Long roomId);

    // ========== STATUS QUERIES ==========
    List<BookBed> findByStatusAndDeletedFalse(Boolean status);
    Page<BookBed> findByStatusAndDeletedFalse(Boolean status, Pageable pageable);

    @Query("SELECT bb FROM BookBed bb WHERE bb.status = true AND bb.deleted = false ORDER BY bb.datePlaced DESC")
    List<BookBed> findAllActiveBookings();

    // ========== DEPARTMENT QUERIES ==========
    List<BookBed> findByDepartmentAndDeletedFalse(String department);

    @Query("SELECT bb FROM BookBed bb WHERE bb.department = :department AND bb.status = true AND bb.deleted = false")
    List<BookBed> findActiveBookingsByDepartment(@Param("department") String department);

    // ========== DATE RANGE QUERIES ==========
    @Query("SELECT bb FROM BookBed bb WHERE bb.datePlaced BETWEEN :startDate AND :endDate AND bb.deleted = false")
    List<BookBed> findByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // ========== STATISTICS ==========
    @Query("SELECT COUNT(bb) FROM BookBed bb WHERE bb.status = true AND bb.deleted = false")
    long countActiveBookings();

    @Query("SELECT bb.department, COUNT(bb) FROM BookBed bb WHERE bb.status = true AND bb.deleted = false GROUP BY bb.department")
    List<Object[]> getBookingStatisticsByDepartment();

    // ========== OPTIMIZED FETCH QUERIES ==========
    @EntityGraph(attributePaths = {"patient", "room", "room.roomType"})
    Optional<BookBed> findWithRelationshipsById(Long id);

    @EntityGraph(attributePaths = {"patient", "room"})
    @Query("SELECT bb FROM BookBed bb WHERE bb.deleted = false")
    Page<BookBed> findAllWithRelationships(Pageable pageable);
}
