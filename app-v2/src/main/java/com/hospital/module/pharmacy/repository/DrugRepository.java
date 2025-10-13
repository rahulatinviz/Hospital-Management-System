package com.hospital.module.pharmacy.repository;

import com.hospital.module.pharmacy.entity.Drug;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Drug entity.
 * Manages pharmacy inventory and drug stock management.
 */
@Repository
public interface DrugRepository extends JpaRepository<Drug, Long>,
                                         JpaSpecificationExecutor<Drug> {

    // ========== SOFT DELETE SUPPORT ==========
    Optional<Drug> findByIdAndDeletedFalse(Long id);
    List<Drug> findAllByDeletedFalse();
    Page<Drug> findAllByDeletedFalse(Pageable pageable);

    // ========== PESSIMISTIC LOCKING FOR CONCURRENCY CONTROL ==========
    /**
     * Find drug by ID with pessimistic write lock for concurrent sales
     * Used in HMS-SVC-013: Drug Sales Processing
     * Prevents race conditions in stock updates
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Drug d WHERE d.id = :id AND d.deleted = false")
    Optional<Drug> findByIdForUpdate(@Param("id") Long id);

    // ========== SEARCH QUERIES ==========
    List<Drug> findByNameContainingIgnoreCaseAndDeletedFalse(String name);
    Page<Drug> findByNameContainingIgnoreCaseAndDeletedFalse(String name, Pageable pageable);
    Optional<Drug> findByNameIgnoreCaseAndDeletedFalse(String name);

    // ========== STOCK MANAGEMENT ==========
    /**
     * Find drugs with low stock (quantity below threshold)
     */
    @Query("SELECT d FROM Drug d WHERE d.quantity <= :threshold AND d.deleted = false ORDER BY d.quantity ASC")
    List<Drug> findLowStockDrugs(@Param("threshold") Integer threshold);

    /**
     * Find drugs that are out of stock
     */
    List<Drug> findByQuantityAndDeletedFalse(Integer quantity);

    /**
     * Find drugs in stock (quantity > 0)
     */
    @Query("SELECT d FROM Drug d WHERE d.quantity > 0 AND d.deleted = false ORDER BY d.name ASC")
    List<Drug> findInStockDrugs();

    /**
     * Find drugs in stock with pagination
     */
    @Query("SELECT d FROM Drug d WHERE d.quantity > 0 AND d.deleted = false")
    Page<Drug> findInStockDrugs(Pageable pageable);

    // ========== EXPIRY DATE QUERIES ==========
    /**
     * Find expired drugs
     */
    @Query("SELECT d FROM Drug d WHERE d.expiryDate < CURRENT_DATE AND d.deleted = false ORDER BY d.expiryDate ASC")
    List<Drug> findExpiredDrugs();

    /**
     * Find drugs expiring soon (within N days)
     */
    @Query("SELECT d FROM Drug d WHERE d.expiryDate BETWEEN CURRENT_DATE AND :expiryDate AND d.deleted = false ORDER BY d.expiryDate ASC")
    List<Drug> findDrugsExpiringSoon(@Param("expiryDate") LocalDate expiryDate);

    /**
     * Find drugs by expiry date range
     */
    List<Drug> findByExpiryDateBetweenAndDeletedFalse(LocalDate startDate, LocalDate endDate);

    /**
     * Find drugs with no expiry date set
     */
    List<Drug> findByExpiryDateIsNullAndDeletedFalse();

    // ========== STATISTICS ==========
    /**
     * Get total value of inventory
     */
    @Query("SELECT SUM(d.cost * d.quantity) FROM Drug d WHERE d.deleted = false")
    Double getTotalInventoryValue();

    /**
     * Count drugs by quantity status
     */
    @Query(value = "SELECT " +
                   "CASE " +
                   "   WHEN quantity = 0 THEN 'Out of Stock' " +
                   "   WHEN quantity <= :lowThreshold THEN 'Low Stock' " +
                   "   ELSE 'In Stock' " +
                   "END as status, " +
                   "COUNT(*) as count " +
                   "FROM drug WHERE deleted = false " +
                   "GROUP BY status",
           nativeQuery = true)
    List<Object[]> getStockStatistics(@Param("lowThreshold") Integer lowThreshold);

    // ========== BULK OPERATIONS ==========
    /**
     * Update drug quantity (add or subtract)
     */
    @Modifying
    @Query("UPDATE Drug d SET d.quantity = d.quantity + :quantityChange WHERE d.id = :id")
    int updateQuantity(@Param("id") Long id, @Param("quantityChange") Integer quantityChange);

    /**
     * Soft delete drug
     */
    @Modifying
    @Query("UPDATE Drug d SET d.deleted = true WHERE d.id = :id")
    int softDelete(@Param("id") Long id);
}
