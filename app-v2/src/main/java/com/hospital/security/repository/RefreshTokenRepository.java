package com.hospital.security.repository;

import com.hospital.security.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Repository for RefreshToken entity
 */
@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    /**
     * Find refresh token by token string
     */
    Optional<RefreshToken> findByToken(String token);

    /**
     * Find refresh token by employee ID
     */
    Optional<RefreshToken> findByEmployeeId(Long employeeId);

    /**
     * Delete all refresh tokens for a specific employee
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM RefreshToken rt WHERE rt.employeeId = :employeeId")
    void deleteByEmployeeId(@Param("employeeId") Long employeeId);

    /**
     * Delete expired tokens (for cleanup tasks)
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM RefreshToken rt WHERE rt.expiryDate < :now")
    int deleteByExpiryDateBefore(@Param("now") Instant now);

    /**
     * Check if token exists for employee
     */
    boolean existsByEmployeeId(Long employeeId);

    /**
     * Check if token exists and is not expired
     */
    @Query("SELECT COUNT(rt) > 0 FROM RefreshToken rt WHERE rt.token = :token AND rt.expiryDate > :now")
    boolean existsByTokenAndNotExpired(@Param("token") String token, @Param("now") Instant now);
}
