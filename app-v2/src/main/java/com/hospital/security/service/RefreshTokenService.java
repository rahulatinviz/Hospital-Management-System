package com.hospital.security.service;

import com.hospital.security.entity.RefreshToken;
import com.hospital.security.exception.RefreshTokenException;
import com.hospital.security.jwt.JwtTokenProvider;
import com.hospital.security.repository.RefreshTokenRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * RefreshToken Service
 * Manages refresh token lifecycle - creation, validation, rotation, and cleanup
 */
@Service
@Slf4j
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtTokenProvider jwtTokenProvider;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            JwtTokenProvider jwtTokenProvider) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    /**
     * Create a new refresh token for an employee
     * Deletes any existing refresh token for the employee (single device/session per user)
     */
    @Transactional
    public RefreshToken createRefreshToken(Long employeeId, String username) {
        log.debug("Creating refresh token for employee ID: {}", employeeId);

        // Delete existing refresh tokens for this employee (enforce single session)
        refreshTokenRepository.deleteByEmployeeId(employeeId);

        // Generate new token using UUID for uniqueness
        String token = UUID.randomUUID().toString();

        // Calculate expiry date
        Instant expiryDate = Instant.now()
                .plusMillis(jwtTokenProvider.getRefreshTokenExpirationMs());

        RefreshToken refreshToken = RefreshToken.builder()
                .token(token)
                .employeeId(employeeId)
                .expiryDate(expiryDate)
                .createdAt(Instant.now())
                .build();

        refreshToken = refreshTokenRepository.save(refreshToken);

        log.info("Created refresh token for employee ID: {}, expires at: {}",
                employeeId, expiryDate);

        return refreshToken;
    }

    /**
     * Find refresh token by token string
     */
    @Transactional(readOnly = true)
    public Optional<RefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByToken(token);
    }

    /**
     * Verify refresh token and return it if valid
     * Throws exception if token is expired or not found
     */
    @Transactional(readOnly = true)
    public RefreshToken verifyRefreshToken(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> {
                    log.error("Refresh token not found: {}", token);
                    return new RefreshTokenException("Refresh token not found");
                });

        if (refreshToken.isExpired()) {
            log.error("Refresh token expired: {}", token);
            // Delete expired token
            refreshTokenRepository.delete(refreshToken);
            throw new RefreshTokenException("Refresh token has expired");
        }

        log.debug("Refresh token verified successfully for employee ID: {}",
                refreshToken.getEmployeeId());

        return refreshToken;
    }

    /**
     * Delete refresh token (used during logout)
     */
    @Transactional
    public void deleteRefreshToken(String token) {
        log.debug("Deleting refresh token: {}", token);

        refreshTokenRepository.findByToken(token)
                .ifPresent(refreshToken -> {
                    refreshTokenRepository.delete(refreshToken);
                    log.info("Deleted refresh token for employee ID: {}",
                            refreshToken.getEmployeeId());
                });
    }

    /**
     * Delete all refresh tokens for an employee
     */
    @Transactional
    public void deleteAllRefreshTokensForEmployee(Long employeeId) {
        log.debug("Deleting all refresh tokens for employee ID: {}", employeeId);
        refreshTokenRepository.deleteByEmployeeId(employeeId);
        log.info("Deleted all refresh tokens for employee ID: {}", employeeId);
    }

    /**
     * Rotate refresh token - delete old and create new
     * Implements refresh token rotation for enhanced security
     */
    @Transactional
    public RefreshToken rotateRefreshToken(RefreshToken oldToken, String username) {
        log.debug("Rotating refresh token for employee ID: {}", oldToken.getEmployeeId());

        // Delete old token
        refreshTokenRepository.delete(oldToken);

        // Create new token
        return createRefreshToken(oldToken.getEmployeeId(), username);
    }

    /**
     * Check if refresh token exists and is valid
     */
    @Transactional(readOnly = true)
    public boolean isRefreshTokenValid(String token) {
        try {
            verifyRefreshToken(token);
            return true;
        } catch (RefreshTokenException e) {
            return false;
        }
    }

    /**
     * Scheduled task to clean up expired refresh tokens
     * Runs daily at 2 AM
     */
    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void cleanupExpiredTokens() {
        log.info("Starting cleanup of expired refresh tokens");

        int deletedCount = refreshTokenRepository.deleteByExpiryDateBefore(Instant.now());

        log.info("Cleaned up {} expired refresh tokens", deletedCount);
    }

    /**
     * Get remaining validity time for refresh token in milliseconds
     */
    @Transactional(readOnly = true)
    public long getRemainingValidityTime(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new RefreshTokenException("Refresh token not found"));

        if (refreshToken.isExpired()) {
            return 0;
        }

        return refreshToken.getExpiryDate().toEpochMilli() - Instant.now().toEpochMilli();
    }
}
