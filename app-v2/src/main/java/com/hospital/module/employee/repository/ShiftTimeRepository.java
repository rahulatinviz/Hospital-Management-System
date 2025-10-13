package com.hospital.module.employee.repository;

import com.hospital.module.employee.entity.ShiftTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for ShiftTime entity.
 * Manages employee shift schedules.
 */
@Repository
public interface ShiftTimeRepository extends JpaRepository<ShiftTime, Long>,
                                              JpaSpecificationExecutor<ShiftTime> {

    /**
     * Find shift by ID excluding soft-deleted
     */
    Optional<ShiftTime> findByIdAndDeletedFalse(Long id);

    /**
     * Find all shifts excluding soft-deleted
     */
    List<ShiftTime> findAllByDeletedFalse();

    /**
     * Find shifts by shift name
     */
    List<ShiftTime> findByShiftNameContainingIgnoreCaseAndDeletedFalse(String shiftName);

    /**
     * Find shifts that start at or after a specific time
     */
    List<ShiftTime> findByStartTimeGreaterThanEqualAndDeletedFalse(LocalTime startTime);

    /**
     * Find shifts that end at or before a specific time
     */
    List<ShiftTime> findByEndTimeLessThanEqualAndDeletedFalse(LocalTime endTime);

    /**
     * Check if shift name exists
     */
    boolean existsByShiftNameIgnoreCase(String shiftName);
}
