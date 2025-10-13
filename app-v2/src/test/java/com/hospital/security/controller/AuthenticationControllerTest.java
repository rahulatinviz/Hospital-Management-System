package com.hospital.security.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.module.employee.entity.Category;
import com.hospital.module.employee.entity.Employee;
import com.hospital.module.employee.repository.CategoryRepository;
import com.hospital.module.employee.repository.EmployeeRepository;
import com.hospital.security.dto.LoginRequest;
import com.hospital.security.dto.LogoutRequest;
import com.hospital.security.dto.RefreshTokenRequest;
import com.hospital.security.entity.RefreshToken;
import com.hospital.security.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Authentication Controller Integration Tests")
class AuthenticationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Employee testEmployee;
    private Category testCategory;
    private static final String TEST_PASSWORD = "password123";

    @BeforeEach
    void setUp() {
        // Clean up
        refreshTokenRepository.deleteAll();
        employeeRepository.deleteAll();
        categoryRepository.deleteAll();

        // Create test category
        testCategory = Category.builder()
            .categoryName("Doctor")
            .build();
        testCategory = categoryRepository.save(testCategory);

        // Create test employee
        testEmployee = Employee.builder()
            .firstName("John")
            .fatherName("Robert")
            .familyName("Doe")
            .username("john.doe")
            .email("john.doe@hospital.com")
            .password(passwordEncoder.encode(TEST_PASSWORD))
            .address("123 Main St")
            .gender("Male")
            .phone("+1234567890")
            .dateOfBirth(LocalDate.of(1985, 1, 1))
            .joinDate(LocalDateTime.now())
            .category(testCategory)
            .build();
        testEmployee = employeeRepository.save(testEmployee);
    }

    @Test
    @DisplayName("Should login successfully with valid credentials")
    void shouldLoginSuccessfullyWithValidCredentials() throws Exception {
        // Given
        LoginRequest loginRequest = LoginRequest.builder()
            .username("john.doe@hospital.com")
            .password(TEST_PASSWORD)
            .build();

        // When & Then
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.refreshToken").isNotEmpty())
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andExpect(jsonPath("$.username").value("john.doe"))
            .andExpect(jsonPath("$.email").value("john.doe@hospital.com"))
            .andExpect(jsonPath("$.employeeId").value(testEmployee.getId()))
            .andExpect(jsonPath("$.roles").isArray())
            .andExpect(jsonPath("$.expiresIn").isNumber());
    }

    @Test
    @DisplayName("Should login successfully with username")
    void shouldLoginSuccessfullyWithUsername() throws Exception {
        // Given
        LoginRequest loginRequest = LoginRequest.builder()
            .username("john.doe")
            .password(TEST_PASSWORD)
            .build();

        // When & Then
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.refreshToken").isNotEmpty());
    }

    @Test
    @DisplayName("Should return 401 with invalid credentials")
    void shouldReturn401WithInvalidCredentials() throws Exception {
        // Given
        LoginRequest loginRequest = LoginRequest.builder()
            .username("john.doe@hospital.com")
            .password("wrongpassword")
            .build();

        // When & Then
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Invalid username/email or password"));
    }

    @Test
    @DisplayName("Should return 401 with non-existent user")
    void shouldReturn401WithNonExistentUser() throws Exception {
        // Given
        LoginRequest loginRequest = LoginRequest.builder()
            .username("nonexistent@hospital.com")
            .password(TEST_PASSWORD)
            .build();

        // When & Then
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should return 400 with empty username")
    void shouldReturn400WithEmptyUsername() throws Exception {
        // Given
        LoginRequest loginRequest = LoginRequest.builder()
            .username("")
            .password(TEST_PASSWORD)
            .build();

        // When & Then
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 400 with empty password")
    void shouldReturn400WithEmptyPassword() throws Exception {
        // Given
        LoginRequest loginRequest = LoginRequest.builder()
            .username("john.doe@hospital.com")
            .password("")
            .build();

        // When & Then
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should refresh token successfully with valid refresh token")
    void shouldRefreshTokenSuccessfully() throws Exception {
        // Given - Login first to get refresh token
        LoginRequest loginRequest = LoginRequest.builder()
            .username("john.doe@hospital.com")
            .password(TEST_PASSWORD)
            .build();

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andReturn();

        String loginResponse = loginResult.getResponse().getContentAsString();
        String refreshToken = objectMapper.readTree(loginResponse).get("refreshToken").asText();

        RefreshTokenRequest refreshTokenRequest = RefreshTokenRequest.builder()
            .refreshToken(refreshToken)
            .build();

        // When & Then
        mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshTokenRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.refreshToken").isNotEmpty())
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andExpect(jsonPath("$.expiresIn").isNumber());
    }

    @Test
    @DisplayName("Should return 401 with invalid refresh token")
    void shouldReturn401WithInvalidRefreshToken() throws Exception {
        // Given
        RefreshTokenRequest refreshTokenRequest = RefreshTokenRequest.builder()
            .refreshToken("invalid-refresh-token")
            .build();

        // When & Then
        mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshTokenRequest)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Refresh token not found"));
    }

    @Test
    @DisplayName("Should return 401 with expired refresh token")
    void shouldReturn401WithExpiredRefreshToken() throws Exception {
        // Given - Create expired refresh token
        RefreshToken expiredToken = RefreshToken.builder()
            .token("expired-token")
            .employeeId(testEmployee.getId())
            .expiryDate(Instant.now().minusSeconds(3600)) // Expired 1 hour ago
            .createdAt(Instant.now().minusSeconds(7200))
            .build();
        refreshTokenRepository.save(expiredToken);

        RefreshTokenRequest refreshTokenRequest = RefreshTokenRequest.builder()
            .refreshToken("expired-token")
            .build();

        // When & Then
        mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshTokenRequest)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Refresh token has expired"));
    }

    @Test
    @DisplayName("Should logout successfully")
    void shouldLogoutSuccessfully() throws Exception {
        // Given - Login first to get refresh token
        LoginRequest loginRequest = LoginRequest.builder()
            .username("john.doe@hospital.com")
            .password(TEST_PASSWORD)
            .build();

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andReturn();

        String loginResponse = loginResult.getResponse().getContentAsString();
        String refreshToken = objectMapper.readTree(loginResponse).get("refreshToken").asText();

        LogoutRequest logoutRequest = LogoutRequest.builder()
            .refreshToken(refreshToken)
            .build();

        // When & Then
        mockMvc.perform(post("/api/auth/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(logoutRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("Logout successful"))
            .andExpect(jsonPath("$.success").value(true));

        // Verify refresh token is deleted
        assertThat(refreshTokenRepository.findByToken(refreshToken)).isEmpty();
    }

    @Test
    @DisplayName("Should handle logout with non-existent token gracefully")
    void shouldHandleLogoutWithNonExistentToken() throws Exception {
        // Given
        LogoutRequest logoutRequest = LogoutRequest.builder()
            .refreshToken("non-existent-token")
            .build();

        // When & Then - Should still return success
        mockMvc.perform(post("/api/auth/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(logoutRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("Logout successful"))
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("Should create only one refresh token per user")
    void shouldCreateOnlyOneRefreshTokenPerUser() throws Exception {
        // Given
        LoginRequest loginRequest = LoginRequest.builder()
            .username("john.doe@hospital.com")
            .password(TEST_PASSWORD)
            .build();

        // When - Login twice
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isOk());

        // Then - Should have only one refresh token
        long tokenCount = refreshTokenRepository.findAll().stream()
            .filter(token -> token.getEmployeeId().equals(testEmployee.getId()))
            .count();

        assertThat(tokenCount).isEqualTo(1);
    }
}
