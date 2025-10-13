package com.hospital.module.patient.repository;

import com.hospital.module.patient.entity.BloodGroup;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Patient entity.
 * Provides CRUD operations and custom queries for patient management.
 *
 * Migrates from legacy HospitalService generic CRUD methods for Patient entity
 */
@Repository
public interface PatientRepository extends JpaRepository<Patient, Long>,
                                            JpaSpecificationExecutor<Patient> {

    // ========== SOFT DELETE SUPPORT ==========

    /**
     * Find patient by ID excluding soft-deleted records
     */
    Optional<Patient> findByIdAndDeletedFalse(Long id);

    /**
     * Find all patients excluding soft-deleted records
     */
    List<Patient> findAllByDeletedFalse();

    /**
     * Find all patients with pagination excluding soft-deleted records
     */
    Page<Patient> findAllByDeletedFalse(Pageable pageable);

    // ========== BASIC QUERIES ==========

    /**
     * Find patient by email (case-insensitive) excluding soft-deleted
     */
    Optional<Patient> findByEmailIgnoreCaseAndDeletedFalse(String email);

    /**
     * Find patient by phone excluding soft-deleted
     */
    Optional<Patient> findByPhoneAndDeletedFalse(String phone);

    /**
     * Check if email exists
     */
    boolean existsByEmailIgnoreCase(String email);

    /**
     * Check if phone exists
     */
    boolean existsByPhone(String phone);

    /**
     * Check if email exists excluding specific patient ID
     */
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    /**
     * Check if phone exists excluding specific patient ID
     */
    boolean existsByPhoneAndIdNot(String phone, Long id);

    // ========== BLOOD GROUP QUERIES ==========

    /**
     * Find patients by blood group excluding soft-deleted
     */
    List<Patient> findByBloodGroupAndDeletedFalse(BloodGroup bloodGroup);

    /**
     * Find patients by blood group with pagination
     */
    Page<Patient> findByBloodGroupAndDeletedFalse(BloodGroup bloodGroup, Pageable pageable);

    /**
     * Count patients by blood group
     */
    long countByBloodGroupAndDeletedFalse(BloodGroup bloodGroup);

    /**
     * Get patient statistics by blood group
     */
    @Query("SELECT p.bloodGroup, COUNT(p) FROM Patient p " +
           "WHERE p.deleted = false AND p.bloodGroup IS NOT NULL " +
           "GROUP BY p.bloodGroup " +
           "ORDER BY COUNT(p) DESC")
    List<Object[]> getPatientStatisticsByBloodGroup();

    // ========== SEARCH QUERIES ==========

    /**
     * Search patients by name (name, father name, or family name)
     * Case-insensitive partial match
     */
    @Query("SELECT p FROM Patient p WHERE " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.fatherName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.familyName) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND p.deleted = false")
    List<Patient> searchByName(@Param("keyword") String keyword);

    /**
     * Search patients by name with pagination
     */
    @Query("SELECT p FROM Patient p WHERE " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.fatherName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.familyName) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND p.deleted = false")
    Page<Patient> searchByName(@Param("keyword") String keyword, Pageable pageable);

    /**
     * Search patients by email or phone
     */
    @Query("SELECT p FROM Patient p WHERE " +
           "(LOWER(p.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "p.phone LIKE CONCAT('%', :keyword, '%')) " +
           "AND p.deleted = false")
    List<Patient> searchByEmailOrPhone(@Param("keyword") String keyword);

    /**
     * Global search across all patient fields
     */
    @Query("SELECT p FROM Patient p WHERE " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.fatherName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.familyName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "p.phone LIKE CONCAT('%', :keyword, '%') OR " +
           "LOWER(p.address) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND p.deleted = false")
    Page<Patient> globalSearch(@Param("keyword") String keyword, Pageable pageable);

    // ========== DATE RANGE QUERIES ==========

    /**
     * Find patients by joining date range
     */
    @Query("SELECT p FROM Patient p WHERE " +
           "p.joiningDate BETWEEN :startDate AND :endDate " +
           "AND p.deleted = false " +
           "ORDER BY p.joiningDate DESC")
    List<Patient> findByJoiningDateBetween(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );

    /**
     * Find patients by joining date range with pagination
     */
    @Query("SELECT p FROM Patient p WHERE " +
           "p.joiningDate BETWEEN :startDate AND :endDate " +
           "AND p.deleted = false")
    Page<Patient> findByJoiningDateBetween(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        Pageable pageable
    );

    /**
     * Find patients by date of birth range
     */
    List<Patient> findByDateOfBirthBetweenAndDeletedFalse(LocalDate startDate, LocalDate endDate);

    /**
     * Find recently registered patients (last N days)
     */
    @Query("SELECT p FROM Patient p WHERE " +
           "p.joiningDate >= :since " +
           "AND p.deleted = false " +
           "ORDER BY p.joiningDate DESC")
    List<Patient> findRecentlyRegistered(@Param("since") LocalDateTime since);

    // ========== GENDER-BASED QUERIES ==========

    /**
     * Find patients by gender
     */
    List<Patient> findByGenderAndDeletedFalse(String gender);

    /**
     * Count patients by gender
     */
    long countByGenderAndDeletedFalse(String gender);

    /**
     * Get patient statistics by gender
     */
    @Query("SELECT p.gender, COUNT(p) FROM Patient p " +
           "WHERE p.deleted = false " +
           "GROUP BY p.gender")
    List<Object[]> getPatientStatisticsByGender();

    // ========== AGE-BASED QUERIES ==========

    /**
     * Find patients by age range (calculated from date of birth)
     * Uses native SQL for better age calculation performance
     */
    @Query(value = "SELECT * FROM patient WHERE " +
                   "TIMESTAMPDIFF(YEAR, date_of_birth, CURDATE()) BETWEEN :minAge AND :maxAge " +
                   "AND deleted = false " +
                   "ORDER BY date_of_birth DESC",
           nativeQuery = true)
    List<Patient> findByAgeRange(@Param("minAge") int minAge, @Param("maxAge") int maxAge);

    /**
     * Find pediatric patients (age < 18)
     */
    @Query(value = "SELECT * FROM patient WHERE " +
                   "TIMESTAMPDIFF(YEAR, date_of_birth, CURDATE()) < 18 " +
                   "AND deleted = false " +
                   "ORDER BY date_of_birth DESC",
           nativeQuery = true)
    List<Patient> findPediatricPatients();

    /**
     * Find geriatric patients (age >= 65)
     */
    @Query(value = "SELECT * FROM patient WHERE " +
                   "TIMESTAMPDIFF(YEAR, date_of_birth, CURDATE()) >= 65 " +
                   "AND deleted = false " +
                   "ORDER BY date_of_birth DESC",
           nativeQuery = true)
    List<Patient> findGeriatricPatients();

    // ========== OPTIMIZED FETCH QUERIES ==========

    /**
     * Find patient with eagerly loaded relationships
     * Uses @EntityGraph to avoid N+1 queries
     */
    @EntityGraph(attributePaths = {"bloodGroup", "nextOfKin"})
    Optional<Patient> findWithRelationshipsById(Long id);

    /**
     * Find patient with eagerly loaded relationships (excluding soft-deleted)
     */
    @EntityGraph(attributePaths = {"bloodGroup", "nextOfKin"})
    @Query("SELECT p FROM Patient p WHERE p.id = :id AND p.deleted = false")
    Optional<Patient> findWithRelationshipsByIdAndDeletedFalse(@Param("id") Long id);

    /**
     * Find all patients with blood group loaded (for listing pages)
     */
    @EntityGraph(attributePaths = {"bloodGroup"})
    @Query("SELECT p FROM Patient p WHERE p.deleted = false")
    Page<Patient> findAllWithBloodGroup(Pageable pageable);

    // ========== BULK OPERATIONS ==========

    /**
     * Soft delete patient (set deleted flag to true)
     */
    @Modifying
    @Query("UPDATE Patient p SET p.deleted = true WHERE p.id = :id")
    int softDelete(@Param("id") Long id);

    /**
     * Restore soft-deleted patient
     */
    @Modifying
    @Query("UPDATE Patient p SET p.deleted = false WHERE p.id = :id")
    int restore(@Param("id") Long id);

    // ========== STATISTICS ==========

    /**
     * Get total patient count excluding soft-deleted
     */
    long countByDeletedFalse();

    /**
     * Get patient registration statistics by month
     */
    @Query(value = "SELECT DATE_FORMAT(joining_date, '%Y-%m') as month, COUNT(*) as count " +
                   "FROM patient " +
                   "WHERE deleted = false " +
                   "AND joining_date >= DATE_SUB(CURDATE(), INTERVAL 12 MONTH) " +
                   "GROUP BY DATE_FORMAT(joining_date, '%Y-%m') " +
                   "ORDER BY month DESC",
           nativeQuery = true)
    List<Object[]> getMonthlyRegistrationStatistics();
}
