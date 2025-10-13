package com.hospital.module.employee.repository;

import com.hospital.module.employee.entity.Nurse;
import com.hospital.module.employee.entity.NurseServiceTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository for NurseServiceTime entity.
 * Manages nurse service schedules and time tracking.
 *
 * Migrates from legacy HospitalService method:
 * - getAllServiceTime(int nurseID)
 */
@Repository
public interface NurseServiceTimeRepository extends JpaRepository<NurseServiceTime, Long>,
                                                     JpaSpecificationExecutor<NurseServiceTime> {

    /**
     * Find all service times for a specific nurse
     * Migrates: getAllServiceTime(int nurseID)
     */
    List<NurseServiceTime> findByNurseAndDeletedFalse(Nurse nurse);

    /**
     * Find all service times by nurse ID
     */
    @Query("SELECT nst FROM NurseServiceTime nst WHERE nst.nurse.id = :nurseId AND nst.deleted = false")
    List<NurseServiceTime> findByNurseIdAndDeletedFalse(@Param("nurseId") Long nurseId);

    /**
     * Find service times by date
     */
    List<NurseServiceTime> findByServiceDateAndDeletedFalse(LocalDate serviceDate);

    /**
     * Find service times by nurse and date range
     */
    @Query("SELECT nst FROM NurseServiceTime nst " +
           "WHERE nst.nurse.id = :nurseId " +
           "AND nst.serviceDate BETWEEN :startDate AND :endDate " +
           "AND nst.deleted = false " +
           "ORDER BY nst.serviceDate DESC")
    List<NurseServiceTime> findByNurseIdAndDateRange(
        @Param("nurseId") Long nurseId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    /**
     * Find service times for today by nurse
     */
    @Query("SELECT nst FROM NurseServiceTime nst " +
           "WHERE nst.nurse.id = :nurseId " +
           "AND nst.serviceDate = CURRENT_DATE " +
           "AND nst.deleted = false")
    List<NurseServiceTime> findTodayServicesByNurseId(@Param("nurseId") Long nurseId);

    /**
     * Count total service days for a nurse
     */
    long countByNurseAndDeletedFalse(Nurse nurse);

    /**
     * Calculate total service hours for a nurse
     * Uses native SQL to sum hours
     */
    @Query(value = "SELECT SUM(hours_worked) " +
                   "FROM nurse_service_time " +
                   "WHERE nurse_id = :nurseId AND deleted = false",
           nativeQuery = true)
    Double calculateTotalHoursForNurse(@Param("nurseId") Long nurseId);

    /**
     * Find nurses scheduled for a specific date
     */
    @Query("SELECT DISTINCT nst.nurse FROM NurseServiceTime nst " +
           "WHERE nst.serviceDate = :date " +
           "AND nst.deleted = false")
    List<Nurse> findNursesScheduledForDate(@Param("date") LocalDate date);
}
