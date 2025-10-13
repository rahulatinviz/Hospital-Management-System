package com.hospital.module.pharmacy.repository;

import com.hospital.module.pharmacy.entity.Drug;
import com.hospital.module.pharmacy.entity.SelledDrug;
import com.hospital.module.patient.entity.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository for SelledDrug entity.
 * Manages drug sales and prescription history.
 *
 * Migrates from legacy HospitalService methods:
 * - sellDrug(SelledDrug selledDrug)
 * - getAllSelledDrugForPatient(int patientID)
 * - getMaxIDObject()
 */
@Repository
public interface SelledDrugRepository extends JpaRepository<SelledDrug, Long>,
                                               JpaSpecificationExecutor<SelledDrug> {

    // ========== SOFT DELETE SUPPORT ==========
    Optional<SelledDrug> findByIdAndDeletedFalse(Long id);
    List<SelledDrug> findAllByDeletedFalse();
    Page<SelledDrug> findAllByDeletedFalse(Pageable pageable);

    // ========== PATIENT QUERIES ==========
    /**
     * Find all drug sales for a specific patient
     * Migrates: getAllSelledDrugForPatient(int patientID)
     */
    @Query("SELECT sd FROM SelledDrug sd WHERE sd.patient.id = :patientId AND sd.deleted = false ORDER BY sd.selledDate DESC")
    List<SelledDrug> findByPatientIdAndDeletedFalse(@Param("patientId") Long patientId);

    /**
     * Find all drug sales for a patient with pagination
     */
    @Query("SELECT sd FROM SelledDrug sd WHERE sd.patient.id = :patientId AND sd.deleted = false")
    Page<SelledDrug> findByPatientIdAndDeletedFalse(@Param("patientId") Long patientId, Pageable pageable);

    /**
     * Find drug sales for a patient by date range
     */
    @Query("SELECT sd FROM SelledDrug sd WHERE sd.patient.id = :patientId " +
           "AND sd.selledDate BETWEEN :startDate AND :endDate " +
           "AND sd.deleted = false ORDER BY sd.selledDate DESC")
    List<SelledDrug> findByPatientIdAndDateRange(
        @Param("patientId") Long patientId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    // ========== DRUG QUERIES ==========
    /**
     * Find all sales for a specific drug
     */
    @Query("SELECT sd FROM SelledDrug sd WHERE sd.drug.id = :drugId AND sd.deleted = false ORDER BY sd.selledDate DESC")
    List<SelledDrug> findByDrugIdAndDeletedFalse(@Param("drugId") Long drugId);

    /**
     * Get total quantity sold for a drug
     */
    @Query("SELECT COALESCE(SUM(sd.quantity), 0) FROM SelledDrug sd WHERE sd.drug.id = :drugId AND sd.deleted = false")
    Long getTotalQuantitySoldForDrug(@Param("drugId") Long drugId);

    // ========== PHARMACIST QUERIES ==========
    /**
     * Find all sales by a specific pharmacist
     */
    @Query("SELECT sd FROM SelledDrug sd WHERE sd.pharmacist.id = :pharmacistId AND sd.deleted = false ORDER BY sd.selledDate DESC")
    List<SelledDrug> findByPharmacistIdAndDeletedFalse(@Param("pharmacistId") Long pharmacistId);

    // ========== DATE RANGE QUERIES ==========
    /**
     * Find sales by date range
     */
    List<SelledDrug> findBySelledDateBetweenAndDeletedFalse(LocalDate startDate, LocalDate endDate);

    /**
     * Find today's sales
     */
    @Query("SELECT sd FROM SelledDrug sd WHERE sd.selledDate = CURRENT_DATE AND sd.deleted = false ORDER BY sd.createdDate DESC")
    List<SelledDrug> findTodaySales();

    /**
     * Find sales for last N days
     */
    @Query("SELECT sd FROM SelledDrug sd WHERE sd.selledDate >= :since AND sd.deleted = false ORDER BY sd.selledDate DESC")
    List<SelledDrug> findRecentSales(@Param("since") LocalDate since);

    // ========== STATISTICS ==========
    /**
     * Get total revenue from drug sales
     */
    @Query("SELECT SUM(sd.quantity * sd.drug.cost) FROM SelledDrug sd " +
           "JOIN sd.drug d WHERE sd.deleted = false")
    Double getTotalRevenue();

    /**
     * Get revenue for date range
     */
    @Query("SELECT SUM(sd.quantity * sd.drug.cost) FROM SelledDrug sd " +
           "JOIN sd.drug d " +
           "WHERE sd.selledDate BETWEEN :startDate AND :endDate " +
           "AND sd.deleted = false")
    Double getRevenueForDateRange(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    /**
     * Get most sold drugs
     */
    @Query("SELECT sd.drug, SUM(sd.quantity) as totalQty FROM SelledDrug sd " +
           "WHERE sd.deleted = false " +
           "GROUP BY sd.drug " +
           "ORDER BY totalQty DESC")
    List<Object[]> getMostSoldDrugs(Pageable pageable);

    /**
     * Get daily sales statistics
     */
    @Query(value = "SELECT DATE(selled_date) as date, COUNT(*) as transactions, SUM(quantity) as totalQuantity " +
                   "FROM selled_drug " +
                   "WHERE deleted = false " +
                   "AND selled_date >= DATE_SUB(CURDATE(), INTERVAL 30 DAY) " +
                   "GROUP BY DATE(selled_date) " +
                   "ORDER BY date DESC",
           nativeQuery = true)
    List<Object[]> getDailySalesStatistics();
}
