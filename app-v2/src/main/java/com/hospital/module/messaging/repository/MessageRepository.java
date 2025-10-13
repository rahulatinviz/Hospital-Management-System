package com.hospital.module.messaging.repository;

import com.hospital.module.messaging.entity.Message;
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
 * Repository for Message entity.
 * Manages internal messaging between employees and patients.
 *
 * Migrates from legacy HospitalService methods:
 * - getAllMessagesSentByEmployee(Integer employeeID)
 * - getAllMessagesForEmployee(Integer employeeID)
 * - getAllUnreadMessagesForEmployee(Integer employeeID)
 * - deleteAllPatientMessages(int patientID)
 * - deleteAllMessageForEmployee(int employeeID)
 * - composeMessage(Message message)
 */
@Repository
public interface MessageRepository extends JpaRepository<Message, Long>,
                                            JpaSpecificationExecutor<Message> {

    // ========== SOFT DELETE SUPPORT ==========
    Optional<Message> findByIdAndDeletedFalse(Long id);
    List<Message> findAllByDeletedFalse();
    Page<Message> findAllByDeletedFalse(Pageable pageable);

    // ========== SENT MESSAGES QUERIES ==========
    /**
     * Find all messages sent by an employee
     * Migrates: getAllMessagesSentByEmployee(Integer employeeID)
     */
    @Query("SELECT m FROM Message m WHERE m.fromEmployee.id = :employeeId " +
           "AND m.deleted = false ORDER BY m.messageDate DESC")
    List<Message> findAllMessagesSentByEmployee(@Param("employeeId") Long employeeId);

    /**
     * Find sent messages with pagination
     */
    @Query("SELECT m FROM Message m WHERE m.fromEmployee.id = :employeeId AND m.deleted = false")
    Page<Message> findAllMessagesSentByEmployee(@Param("employeeId") Long employeeId, Pageable pageable);

    // ========== RECEIVED MESSAGES QUERIES ==========
    /**
     * Find all messages for an employee (received)
     * Migrates: getAllMessagesForEmployee(Integer employeeID)
     */
    @Query("SELECT m FROM Message m WHERE m.toEmployee.id = :employeeId " +
           "AND m.deleted = false ORDER BY m.messageDate DESC")
    List<Message> findAllMessagesForEmployee(@Param("employeeId") Long employeeId);

    /**
     * Find received messages with pagination
     */
    @Query("SELECT m FROM Message m WHERE m.toEmployee.id = :employeeId AND m.deleted = false")
    Page<Message> findAllMessagesForEmployee(@Param("employeeId") Long employeeId, Pageable pageable);

    /**
     * Find all unread messages for an employee
     * Migrates: getAllUnreadMessagesForEmployee(Integer employeeID)
     * messageStatus = false means unread
     */
    @Query("SELECT m FROM Message m WHERE m.toEmployee.id = :employeeId " +
           "AND m.messageStatus = false " +
           "AND m.deleted = false ORDER BY m.messageDate DESC")
    List<Message> findAllUnreadMessagesForEmployee(@Param("employeeId") Long employeeId);

    /**
     * Count unread messages for an employee
     */
    @Query("SELECT COUNT(m) FROM Message m WHERE m.toEmployee.id = :employeeId " +
           "AND m.messageStatus = false AND m.deleted = false")
    long countUnreadMessagesForEmployee(@Param("employeeId") Long employeeId);

    // ========== PATIENT MESSAGES QUERIES ==========
    /**
     * Find all messages related to a patient
     */
    @Query("SELECT m FROM Message m WHERE m.patient.id = :patientId " +
           "AND m.deleted = false ORDER BY m.messageDate DESC")
    List<Message> findAllMessagesForPatient(@Param("patientId") Long patientId);

    /**
     * Delete all messages related to a patient
     * Migrates: deleteAllPatientMessages(int patientID)
     */
    @Modifying
    @Query("UPDATE Message m SET m.deleted = true WHERE m.patient.id = :patientId")
    int deleteAllPatientMessages(@Param("patientId") Long patientId);

    // ========== EMPLOYEE MESSAGES BULK OPERATIONS ==========
    /**
     * Delete all messages for an employee (sent or received)
     * Migrates: deleteAllMessageForEmployee(int employeeID)
     */
    @Modifying
    @Query("UPDATE Message m SET m.deleted = true " +
           "WHERE m.fromEmployee.id = :employeeId OR m.toEmployee.id = :employeeId")
    int deleteAllMessageForEmployee(@Param("employeeId") Long employeeId);

    /**
     * Mark message as read
     */
    @Modifying
    @Query("UPDATE Message m SET m.messageStatus = true WHERE m.id = :id")
    int markAsRead(@Param("id") Long id);

    /**
     * Mark all messages as read for an employee
     */
    @Modifying
    @Query("UPDATE Message m SET m.messageStatus = true " +
           "WHERE m.toEmployee.id = :employeeId AND m.messageStatus = false")
    int markAllAsReadForEmployee(@Param("employeeId") Long employeeId);

    // ========== SEARCH QUERIES ==========
    /**
     * Search messages by subject or body
     */
    @Query("SELECT m FROM Message m WHERE " +
           "(LOWER(m.subject) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(CAST(m.messageBody AS string)) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND m.deleted = false ORDER BY m.messageDate DESC")
    List<Message> searchMessages(@Param("keyword") String keyword);

    /**
     * Search messages for a specific employee
     */
    @Query("SELECT m FROM Message m WHERE " +
           "(m.toEmployee.id = :employeeId OR m.fromEmployee.id = :employeeId) " +
           "AND (LOWER(m.subject) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(CAST(m.messageBody AS string)) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND m.deleted = false ORDER BY m.messageDate DESC")
    List<Message> searchMessagesForEmployee(
        @Param("employeeId") Long employeeId,
        @Param("keyword") String keyword
    );

    // ========== OPTIMIZED FETCH QUERIES ==========
    /**
     * Find message with eagerly loaded relationships
     * Uses @EntityGraph to avoid N+1 queries
     */
    @EntityGraph(attributePaths = {"fromEmployee", "toEmployee", "patient"})
    Optional<Message> findWithRelationshipsById(Long id);

    /**
     * Find messages with relationships loaded (for inbox display)
     */
    @EntityGraph(attributePaths = {"fromEmployee", "toEmployee"})
    @Query("SELECT m FROM Message m WHERE m.toEmployee.id = :employeeId AND m.deleted = false")
    Page<Message> findMessagesWithSenderForEmployee(@Param("employeeId") Long employeeId, Pageable pageable);

    // ========== STATISTICS ==========
    /**
     * Get message statistics for an employee
     */
    @Query(value = "SELECT " +
                   "SUM(CASE WHEN to_employee_id = :employeeId AND message_status = false THEN 1 ELSE 0 END) as unread, " +
                   "SUM(CASE WHEN to_employee_id = :employeeId THEN 1 ELSE 0 END) as received, " +
                   "SUM(CASE WHEN from_employee_id = :employeeId THEN 1 ELSE 0 END) as sent " +
                   "FROM message WHERE deleted = false " +
                   "AND (to_employee_id = :employeeId OR from_employee_id = :employeeId)",
           nativeQuery = true)
    Object[] getMessageStatisticsForEmployee(@Param("employeeId") Long employeeId);
}
