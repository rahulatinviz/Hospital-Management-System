package com.hospital.module.employee.repository;

import com.hospital.module.employee.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Category entity.
 * Manages employee categories (Doctor, Nurse, Pharmacist, etc.)
 */
@Repository
public interface CategoryRepository extends JpaRepository<Category, Long>,
                                             JpaSpecificationExecutor<Category> {

    // ========== SOFT DELETE SUPPORT ==========

    /**
     * Find category by ID excluding soft-deleted records
     */
    Optional<Category> findByIdAndDeletedFalse(Long id);

    /**
     * Find all categories excluding soft-deleted records
     */
    List<Category> findAllByDeletedFalse();

    /**
     * Find all categories with pagination excluding soft-deleted records
     */
    Page<Category> findAllByDeletedFalse(Pageable pageable);

    // ========== BASIC QUERIES ==========

    /**
     * Find category by name (case-insensitive) excluding soft-deleted
     */
    Optional<Category> findByCategoryNameIgnoreCaseAndDeletedFalse(String categoryName);

    /**
     * Check if category name exists
     */
    boolean existsByCategoryNameIgnoreCase(String categoryName);

    /**
     * Check if category name exists excluding specific category ID
     */
    boolean existsByCategoryNameIgnoreCaseAndIdNot(String categoryName, Long id);

    // ========== SEARCH QUERIES ==========

    /**
     * Search categories by name (partial match)
     */
    @Query("SELECT c FROM Category c WHERE " +
           "LOWER(c.categoryName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "AND c.deleted = false")
    List<Category> searchByName(@Param("keyword") String keyword);


    // ========== STATISTICS ==========

    /**
     * Count employees in each category
     */
    @Query("SELECT c, COUNT(e) FROM Category c " +
           "LEFT JOIN Employee e ON e.category = c AND e.deleted = false " +
           "WHERE c.deleted = false " +
           "GROUP BY c")
    List<Object[]> getCategoryStatistics();
}
