package com.hospital.security.jwt;

import com.hospital.security.exception.InvalidTokenException;
import com.hospital.security.exception.TokenExpiredException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JWT Token Provider Tests")
class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;

    private static final String TEST_SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private static final long TEST_EXPIRATION = 900000L; // 15 minutes
    private static final long TEST_REFRESH_EXPIRATION = 604800000L; // 7 days

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtSecret", TEST_SECRET);
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpirationMs", TEST_EXPIRATION);
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtRefreshExpirationMs", TEST_REFRESH_EXPIRATION);
        jwtTokenProvider.init();
    }

    @Test
    @DisplayName("Should generate access token from Authentication")
    void shouldGenerateAccessTokenFromAuthentication() {
        // Given
        List<SimpleGrantedAuthority> authorities = Arrays.asList(
            new SimpleGrantedAuthority("ROLE_DOCTOR")
        );
        UserDetails userDetails = User.builder()
            .username("john.doe")
            .password("password")
            .authorities(authorities)
            .build();
        Authentication authentication = new UsernamePasswordAuthenticationToken(
            userDetails, null, authorities
        );

        // When
        String token = jwtTokenProvider.generateAccessToken(authentication);

        // Then
        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();
        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
        assertThat(jwtTokenProvider.getUsernameFromToken(token)).isEqualTo("john.doe");
    }

    @Test
    @DisplayName("Should generate access token from username and roles")
    void shouldGenerateAccessTokenFromUsernameAndRoles() {
        // Given
        String username = "jane.smith";
        List<String> roles = Arrays.asList("ROLE_ADMIN", "ROLE_DOCTOR");

        // When
        String token = jwtTokenProvider.generateAccessToken(username, roles);

        // Then
        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();
        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
        assertThat(jwtTokenProvider.getUsernameFromToken(token)).isEqualTo(username);
        assertThat(jwtTokenProvider.getRolesFromToken(token)).containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_DOCTOR");
    }

    @Test
    @DisplayName("Should generate refresh token")
    void shouldGenerateRefreshToken() {
        // Given
        String username = "john.doe";

        // When
        String refreshToken = jwtTokenProvider.generateRefreshToken(username);

        // Then
        assertThat(refreshToken).isNotNull();
        assertThat(refreshToken).isNotEmpty();
        assertThat(jwtTokenProvider.validateToken(refreshToken)).isTrue();
        assertThat(jwtTokenProvider.getUsernameFromToken(refreshToken)).isEqualTo(username);
    }

    @Test
    @DisplayName("Should extract username from token")
    void shouldExtractUsernameFromToken() {
        // Given
        String username = "test.user";
        String token = jwtTokenProvider.generateAccessToken(username, List.of("ROLE_USER"));

        // When
        String extractedUsername = jwtTokenProvider.getUsernameFromToken(token);

        // Then
        assertThat(extractedUsername).isEqualTo(username);
    }

    @Test
    @DisplayName("Should extract roles from token")
    void shouldExtractRolesFromToken() {
        // Given
        List<String> roles = Arrays.asList("ROLE_ADMIN", "ROLE_USER");
        String token = jwtTokenProvider.generateAccessToken("user", roles);

        // When
        List<String> extractedRoles = jwtTokenProvider.getRolesFromToken(token);

        // Then
        assertThat(extractedRoles).containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_USER");
    }

    @Test
    @DisplayName("Should extract expiration date from token")
    void shouldExtractExpirationDateFromToken() {
        // Given
        String token = jwtTokenProvider.generateAccessToken("user", List.of("ROLE_USER"));

        // When
        Date expirationDate = jwtTokenProvider.getExpirationFromToken(token);

        // Then
        assertThat(expirationDate).isNotNull();
        assertThat(expirationDate).isAfter(new Date());
    }

    @Test
    @DisplayName("Should validate valid token")
    void shouldValidateValidToken() {
        // Given
        String token = jwtTokenProvider.generateAccessToken("user", List.of("ROLE_USER"));

        // When
        boolean isValid = jwtTokenProvider.validateToken(token);

        // Then
        assertThat(isValid).isTrue();
    }

    @Test
    @DisplayName("Should throw exception for malformed token")
    void shouldThrowExceptionForMalformedToken() {
        // Given
        String malformedToken = "invalid.token.here";

        // When & Then
        assertThatThrownBy(() -> jwtTokenProvider.validateToken(malformedToken))
            .isInstanceOf(InvalidTokenException.class)
            .hasMessageContaining("Invalid JWT token");
    }

    @Test
    @DisplayName("Should throw exception for empty token")
    void shouldThrowExceptionForEmptyToken() {
        // Given
        String emptyToken = "";

        // When & Then
        assertThatThrownBy(() -> jwtTokenProvider.validateToken(emptyToken))
            .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    @DisplayName("Should check if token is not expired")
    void shouldCheckIfTokenIsNotExpired() {
        // Given
        String token = jwtTokenProvider.generateAccessToken("user", List.of("ROLE_USER"));

        // When
        boolean isExpired = jwtTokenProvider.isTokenExpired(token);

        // Then
        assertThat(isExpired).isFalse();
    }

    @Test
    @DisplayName("Should get remaining validity time")
    void shouldGetRemainingValidityTime() {
        // Given
        String token = jwtTokenProvider.generateAccessToken("user", List.of("ROLE_USER"));

        // When
        long remainingTime = jwtTokenProvider.getRemainingValidityTime(token);

        // Then
        assertThat(remainingTime).isPositive();
        assertThat(remainingTime).isLessThanOrEqualTo(TEST_EXPIRATION);
    }

    @Test
    @DisplayName("Should get access token expiration time")
    void shouldGetAccessTokenExpirationTime() {
        // When
        long expirationTime = jwtTokenProvider.getAccessTokenExpirationMs();

        // Then
        assertThat(expirationTime).isEqualTo(TEST_EXPIRATION);
    }

    @Test
    @DisplayName("Should get refresh token expiration time")
    void shouldGetRefreshTokenExpirationTime() {
        // When
        long expirationTime = jwtTokenProvider.getRefreshTokenExpirationMs();

        // Then
        assertThat(expirationTime).isEqualTo(TEST_REFRESH_EXPIRATION);
    }
}
