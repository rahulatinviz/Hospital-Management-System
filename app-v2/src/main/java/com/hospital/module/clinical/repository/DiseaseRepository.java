package com.hospital.module.clinical.repository;

import com.hospital.module.clinical.entity.Disease;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Disease entity.
 * Manages disease diagnoses and patient medical history.
 *
 * Migrates from legacy HospitalService method:
 * - getAllDiseaseByEmployeeID(int employeeID)
 */
@Repository
public interface DiseaseRepository extends JpaRepository<Disease, Long>,
                                            JpaSpecificationExecutor<Disease> {

    // ========== SOFT DELETE SUPPORT ==========
    Optional<Disease> findByIdAndDeletedFalse(Long id);
    List<Disease> findAllByDeletedFalse();
    Page<Disease> findAllByDeletedFalse(Pageable pageable);

    // ========== PATIENT QUERIES ==========
    /**
     * Find all diseases diagnosed for a patient
     */
    @Query("SELECT d FROM Disease d WHERE d.patient.id = :patientId AND d.deleted = false ORDER BY d.diseaseDate DESC")
    List<Disease> findByPatientIdAndDeletedFalse(@Param("patientId") Long patientId);

    /**
     * Find patient diseases with pagination
     */
    @Query("SELECT d FROM Disease d WHERE d.patient.id = :patientId AND d.deleted = false")
    Page<Disease> findByPatientIdAndDeletedFalse(@Param("patientId") Long patientId, Pageable pageable);

    /**
     * Find patient diseases by date range
     */
    @Query("SELECT d FROM Disease d WHERE d.patient.id = :patientId " +
           "AND d.diseaseDate BETWEEN :startDate AND :endDate " +
           "AND d.deleted = false ORDER BY d.diseaseDate DESC")
    List<Disease> findByPatientIdAndDateRange(
        @Param("patientId") Long patientId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    // ========== EMPLOYEE QUERIES ==========
    /**
     * Find all diseases diagnosed by an employee (doctor)
     * Migrates: getAllDiseaseByEmployeeID(int employeeID)
     */
    @Query("SELECT d FROM Disease d WHERE d.employee.id = :employeeId AND d.deleted = false ORDER BY d.diseaseDate DESC")
    List<Disease> findByEmployeeIdAndDeletedFalse(@Param("employeeId") Long employeeId);

    /**
     * Find employee diagnoses with pagination
     */
    @Query("SELECT d FROM Disease d WHERE d.employee.id = :employeeId AND d.deleted = false")
    Page<Disease> findByEmployeeIdAndDeletedFalse(@Param("employeeId") Long employeeId, Pageable pageable);

    // ========== DISEASE NAME QUERIES ==========
    /**
     * Search diseases by name
     */
    @Query("SELECT d FROM Disease d WHERE " +
           "LOWER(d.diseaseName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "AND d.deleted = false ORDER BY d.diseaseDate DESC")
    List<Disease> searchByDiseaseName(@Param("keyword") String keyword);

    /**
     * Search diseases by name with pagination
     */
    @Query("SELECT d FROM Disease d WHERE " +
           "LOWER(d.diseaseName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "AND d.deleted = false")
    Page<Disease> searchByDiseaseNameWithPagination(@Param("keyword") String keyword, Pageable pageable);

    /**
     * Find all patients diagnosed with a specific disease
     */
    @Query("SELECT d FROM Disease d WHERE " +
           "LOWER(d.diseaseName) = LOWER(:diseaseName) " +
           "AND d.deleted = false ORDER BY d.diseaseDate DESC")
    List<Disease> findByDiseaseNameIgnoreCaseAndDeletedFalse(String diseaseName);

    // ========== DATE RANGE QUERIES ==========
    /**
     * Find diseases diagnosed in a date range
     */
    List<Disease> findByDiseaseDateBetweenAndDeletedFalse(LocalDate startDate, LocalDate endDate);

    /**
     * Find recent diagnoses (last N days)
     */
    @Query("SELECT d FROM Disease d WHERE d.diseaseDate >= :since AND d.deleted = false ORDER BY d.diseaseDate DESC")
    List<Disease> findRecentDiagnoses(@Param("since") LocalDate since);

    // ========== STATISTICS ==========
    /**
     * Count diagnoses for a patient
     */
    @Query("SELECT COUNT(d) FROM Disease d WHERE d.patient.id = :patientId AND d.deleted = false")
    long countByPatientId(@Param("patientId") Long patientId);

    /**
     * Count diagnoses by a doctor
     */
    @Query("SELECT COUNT(d) FROM Disease d WHERE d.employee.id = :employeeId AND d.deleted = false")
    long countByEmployeeId(@Param("employeeId") Long employeeId);

    /**
     * Get most common diseases
     */
    @Query("SELECT d.diseaseName, COUNT(d) as count FROM Disease d " +
           "WHERE d.deleted = false " +
           "GROUP BY d.diseaseName " +
           "ORDER BY count DESC")
    List<Object[]> getMostCommonDiseases(Pageable pageable);

    /**
     * Get diagnosis statistics by month
     */
    @Query(value = "SELECT DATE_FORMAT(disease_date, '%Y-%m') as month, COUNT(*) as count " +
                   "FROM disease " +
                   "WHERE deleted = false " +
                   "AND disease_date >= DATE_SUB(CURDATE(), INTERVAL 12 MONTH) " +
                   "GROUP BY DATE_FORMAT(disease_date, '%Y-%m') " +
                   "ORDER BY month DESC",
           nativeQuery = true)
    List<Object[]> getMonthlyDiagnosisStatistics();

    // ========== OPTIMIZED FETCH QUERIES ==========
    @EntityGraph(attributePaths = {"patient", "employee"})
    Optional<Disease> findWithRelationshipsById(Long id);

    @EntityGraph(attributePaths = {"patient", "employee"})
    @Query("SELECT d FROM Disease d WHERE d.deleted = false")
    Page<Disease> findAllWithRelationships(Pageable pageable);
}
