package com.hospital.module.employee.repository;

import com.hospital.module.employee.entity.Category;
import com.hospital.module.employee.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Employee entity.
 * Provides CRUD operations and custom queries for employee management.
 *
 * Migrates from legacy HospitalService methods:
 * - getEmployee(String loginEmailOrName, String password)
 * - getEmployees(String type)
 * - getListEmployeeWithout(int employeeID)
 * - deleteAllMessageForEmployee(int employeeID)
 * - getEmployeeStatistic()
 */
@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long>,
                                             JpaSpecificationExecutor<Employee> {

    // ========== SOFT DELETE SUPPORT ==========

    /**
     * Find employee by ID excluding soft-deleted records
     */
    Optional<Employee> findByIdAndDeletedFalse(Long id);

    /**
     * Find all employees excluding soft-deleted records
     */
    List<Employee> findAllByDeletedFalse();

    /**
     * Find all employees with pagination excluding soft-deleted records
     */
    Page<Employee> findAllByDeletedFalse(Pageable pageable);

    // ========== BASIC QUERIES ==========

    /**
     * Find employee by email (case-insensitive) excluding soft-deleted
     * Migrates: Part of getEmployee() authentication logic
     */
    Optional<Employee> findByEmailIgnoreCaseAndDeletedFalse(String email);

    /**
     * Find employee by username (case-insensitive) excluding soft-deleted
     * Migrates: Part of getEmployee() authentication logic
     */
    Optional<Employee> findByUsernameIgnoreCaseAndDeletedFalse(String username);

    /**
     * Find employee by email (for authentication - includes soft-deleted)
     */
    Optional<Employee> findByEmail(String email);

    /**
     * Find employee by username (for authentication - includes soft-deleted)
     */
    Optional<Employee> findByUsername(String username);

    /**
     * Check if email exists (including soft-deleted for unique validation)
     */
    boolean existsByEmailIgnoreCase(String email);

    /**
     * Check if email exists (case-sensitive, for story spec compatibility)
     */
    boolean existsByEmail(String email);

    /**
     * Check if username exists (including soft-deleted for unique validation)
     */
    boolean existsByUsernameIgnoreCase(String username);

    /**
     * Check if username exists (case-sensitive, for story spec compatibility)
     */
    boolean existsByUsername(String username);

    /**
     * Check if email exists excluding specific employee ID (for updates)
     */
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    /**
     * Check if username exists excluding specific employee ID (for updates)
     */
    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

    // ========== AUTHENTICATION QUERIES ==========

    /**
     * Find employee by login (email OR username) and password
     * Migrates: getEmployee(String loginEmailOrName, String password)
     *
     * @param loginEmailOrName Either email or username
     * @param password Encrypted password
     * @return Employee if found and credentials match
     */
    @Query("SELECT e FROM Employee e WHERE " +
           "(LOWER(e.email) = LOWER(:loginEmailOrName) OR LOWER(e.username) = LOWER(:loginEmailOrName)) " +
           "AND e.password = :password AND e.deleted = false")
    Optional<Employee> findByLoginAndPassword(
        @Param("loginEmailOrName") String loginEmailOrName,
        @Param("password") String password
    );

    // ========== CATEGORY-BASED QUERIES ==========

    /**
     * Find employees by category excluding soft-deleted
     * Migrates: getEmployees(String type) - now using Category entity instead of String
     */
    List<Employee> findByCategoryAndDeletedFalse(Category category);

    /**
     * Find employees by category with pagination
     */
    Page<Employee> findByCategoryAndDeletedFalse(Category category, Pageable pageable);

    /**
     * Count employees by category excluding soft-deleted
     */
    long countByCategoryAndDeletedFalse(Category category);

    // ========== EXCLUSION QUERIES ==========

    /**
     * Find all employees except one specific employee
     * Migrates: getListEmployeeWithout(int employeeID)
     * Used for message recipient selection
     *
     * @param excludeId Employee ID to exclude
     * @return List of all other employees
     */
    @Query("SELECT e FROM Employee e WHERE e.id <> :excludeId AND e.deleted = false")
    List<Employee> findAllExcept(@Param("excludeId") Long excludeId);

    /**
     * Find all employees except one with pagination
     */
    @Query("SELECT e FROM Employee e WHERE e.id <> :excludeId AND e.deleted = false")
    Page<Employee> findAllExcept(@Param("excludeId") Long excludeId, Pageable pageable);

    // ========== STATISTICS QUERIES ==========

    /**
     * Get employee statistics grouped by category
     * Migrates: getEmployeeStatistic()
     * Returns count of employees per category
     *
     * @return List of Object[] where [0] = Category, [1] = Count
     */
    @Query("SELECT e.category, COUNT(e) FROM Employee e WHERE e.deleted = false GROUP BY e.category")
    List<Object[]> getEmployeeStatisticsByCategory();

    /**
     * Get employee statistics using native SQL for better performance
     * Migrates: getEmployeeStatistic() with native SQL
     */
    @Query(value = "SELECT c.name as categoryName, COUNT(e.id) as count " +
                   "FROM employee e " +
                   "JOIN category c ON e.category_id = c.id " +
                   "WHERE e.deleted = false " +
                   "GROUP BY c.id, c.name " +
                   "ORDER BY count DESC",
           nativeQuery = true)
    List<Object[]> getEmployeeStatisticsNative();

    // ========== SEARCH QUERIES ==========

    /**
     * Search employees by name (first, father, or family name)
     * Case-insensitive partial match
     */
    @Query("SELECT e FROM Employee e WHERE " +
           "(LOWER(e.firstName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(e.fatherName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(e.familyName) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND e.deleted = false")
    List<Employee> searchByName(@Param("keyword") String keyword);

    /**
     * Search employees by name with pagination
     */
    @Query("SELECT e FROM Employee e WHERE " +
           "(LOWER(e.firstName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(e.fatherName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(e.familyName) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND e.deleted = false")
    Page<Employee> searchByName(@Param("keyword") String keyword, Pageable pageable);

    /**
     * Search employees by email or username
     */
    @Query("SELECT e FROM Employee e WHERE " +
           "(LOWER(e.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(e.username) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND e.deleted = false")
    List<Employee> searchByEmailOrUsername(@Param("keyword") String keyword);

    // ========== OPTIMIZED FETCH QUERIES ==========

    /**
     * Find employee with eagerly loaded relationships
     * Uses @EntityGraph to avoid N+1 queries
     * Useful when displaying full employee profile
     */
    @EntityGraph(attributePaths = {"category", "qualifications", "workExperiences"})
    Optional<Employee> findWithRelationshipsById(Long id);

    /**
     * Find employee with eagerly loaded relationships (excluding soft-deleted)
     */
    @EntityGraph(attributePaths = {"category", "qualifications", "workExperiences"})
    @Query("SELECT e FROM Employee e WHERE e.id = :id AND e.deleted = false")
    Optional<Employee> findWithRelationshipsByIdAndDeletedFalse(@Param("id") Long id);

    /**
     * Find all employees with category loaded (for listing pages)
     */
    @EntityGraph(attributePaths = {"category"})
    @Query("SELECT e FROM Employee e WHERE e.deleted = false")
    Page<Employee> findAllWithCategory(Pageable pageable);

    // ========== BULK OPERATIONS ==========

    /**
     * Soft delete employee (set deleted flag to true)
     */
    @Modifying
    @Query("UPDATE Employee e SET e.deleted = true WHERE e.id = :id")
    int softDelete(@Param("id") Long id);

    /**
     * Restore soft-deleted employee
     */
    @Modifying
    @Query("UPDATE Employee e SET e.deleted = false WHERE e.id = :id")
    int restore(@Param("id") Long id);

    /**
     * Update employee password
     */
    @Modifying
    @Query("UPDATE Employee e SET e.password = :password WHERE e.id = :id")
    int updatePassword(@Param("id") Long id, @Param("password") String password);

    // ========== PHONE QUERIES ==========

    /**
     * Find employee by phone number
     */
    Optional<Employee> findByPhoneAndDeletedFalse(String phone);

    /**
     * Check if phone number exists
     */
    boolean existsByPhone(String phone);

    /**
     * Check if phone exists excluding specific employee
     */
    boolean existsByPhoneAndIdNot(String phone, Long id);
}
