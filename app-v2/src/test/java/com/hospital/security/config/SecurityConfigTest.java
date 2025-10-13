package com.hospital.security.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.module.employee.entity.Category;
import com.hospital.module.employee.entity.Employee;
import com.hospital.module.employee.repository.CategoryRepository;
import com.hospital.module.employee.repository.EmployeeRepository;
import com.hospital.security.dto.LoginRequest;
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

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Security Configuration Tests")
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Employee testEmployee;
    private static final String TEST_PASSWORD = "password123";

    @BeforeEach
    void setUp() {
        // Clean up
        employeeRepository.deleteAll();
        categoryRepository.deleteAll();

        // Create test category
        Category testCategory = Category.builder()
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
    @DisplayName("Should allow access to public endpoints without authentication")
    void shouldAllowAccessToPublicEndpoints() throws Exception {
        // Test health endpoint
        mockMvc.perform(get("/actuator/health"))
            .andExpect(status().isOk());

        // Test login endpoint
        LoginRequest loginRequest = LoginRequest.builder()
            .username("john.doe@hospital.com")
            .password(TEST_PASSWORD)
            .build();

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should deny access to protected endpoints without authentication")
    void shouldDenyAccessToProtectedEndpointsWithoutAuth() throws Exception {
        // Protected endpoint without authentication should return 403 Forbidden (Spring Security default)
        mockMvc.perform(get("/api/v1/employees"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should allow access to protected endpoints with valid JWT token")
    void shouldAllowAccessToProtectedEndpointsWithValidToken() throws Exception {
        // Create Admin category and employee for this test
        Category adminCategory = Category.builder()
            .categoryName("Admin")
            .build();
        adminCategory = categoryRepository.save(adminCategory);

        Employee adminEmployee = Employee.builder()
            .firstName("Admin")
            .fatherName("Super")
            .familyName("User")
            .username("admin.user")
            .email("admin@hospital.com")
            .password(passwordEncoder.encode(TEST_PASSWORD))
            .address("Admin Office")
            .gender("Male")
            .phone("+9876543210")
            .dateOfBirth(LocalDate.of(1980, 1, 1))
            .joinDate(LocalDateTime.now())
            .category(adminCategory)
            .build();
        employeeRepository.save(adminEmployee);

        // Login with admin credentials to get JWT token
        LoginRequest loginRequest = LoginRequest.builder()
            .username("admin@hospital.com")
            .password(TEST_PASSWORD)
            .build();

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isOk())
            .andReturn();

        String loginResponse = loginResult.getResponse().getContentAsString();
        String accessToken = objectMapper.readTree(loginResponse).get("accessToken").asText();

        // Access protected endpoint with valid admin token - should work
        mockMvc.perform(get("/api/v1/employees")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should deny access with invalid JWT token")
    void shouldDenyAccessWithInvalidToken() throws Exception {
        mockMvc.perform(get("/api/v1/employees")
                .header("Authorization", "Bearer invalid.token.here"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should deny access with malformed Authorization header")
    void shouldDenyAccessWithMalformedHeader() throws Exception {
        // Missing "Bearer " prefix - should return 403 Forbidden (no valid auth)
        mockMvc.perform(get("/api/v1/employees")
                .header("Authorization", "invalidtoken"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should handle OPTIONS requests for CORS preflight")
    void shouldHandleOptionsRequests() throws Exception {
        mockMvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options("/api/v1/employees")
                    .header("Origin", "http://localhost:3000")
                    .header("Access-Control-Request-Method", "GET")
            )
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should apply CORS configuration")
    void shouldApplyCorsConfiguration() throws Exception {
        LoginRequest loginRequest = LoginRequest.builder()
            .username("john.doe@hospital.com")
            .password(TEST_PASSWORD)
            .build();

        mockMvc.perform(post("/api/auth/login")
                .header("Origin", "http://localhost:3000")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isOk())
            .andExpect(result ->
                result.getResponse().containsHeader("Access-Control-Allow-Origin"));
    }
}
