package com.hospital.module.employee.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.common.config.SecurityConfig;
import com.hospital.module.employee.dto.CreateEmployeeRequest;
import com.hospital.module.employee.dto.EmployeeDTO;
import com.hospital.module.employee.dto.UpdateEmployeeRequest;
import com.hospital.module.employee.service.EmployeeManagementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for EmployeeController
 * Implements HMS-CTL-015: Controller Integration Tests
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@WebMvcTest(EmployeeController.class)
@Import(SecurityConfig.class)
@DisplayName("Employee Controller Tests")
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmployeeManagementService employeeManagementService;

    private EmployeeDTO testEmployee;
    private CreateEmployeeRequest createRequest;

    @BeforeEach
    void setUp() {
        testEmployee = EmployeeDTO.builder()
                .id(1L)
                .firstName("John")
                .fatherName("Michael")
                .familyName("Doe")
                .username("johndoe")
                .email("john.doe@hospital.com")
                .phone("1234567890")
                .gender("Male")
                .dateOfBirth(LocalDate.of(1985, 5, 15))
                .address("123 Medical Street")
                .employeeType("Doctor")
                .build();

        createRequest = CreateEmployeeRequest.builder()
                .firstName("John")
                .fatherName("Michael")
                .familyName("Doe")
                .username("johndoe")
                .email("john.doe@hospital.com")
                .password("SecurePass123!")
                .phone("1234567890")
                .gender("Male")
                .dateOfBirth(LocalDate.of(1985, 5, 15))
                .address("123 Medical Street")
                .categoryId(1L)
                .employeeType("Doctor")
                .build();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Should create employee when valid data provided")
    void createEmployee_WithValidData_ShouldReturn201() throws Exception {
        // Given
        when(employeeManagementService.createEmployee(any(CreateEmployeeRequest.class), anyString()))
                .thenReturn(testEmployee);

        // When & Then
        mockMvc.perform(post("/api/v1/employees")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("john.doe@hospital.com"))
                .andExpect(jsonPath("$.firstName").value("John"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Should return all employees with pagination")
    void getAllEmployees_ShouldReturn200WithPagedData() throws Exception {
        // Given
        Page<EmployeeDTO> page = new PageImpl<>(
                Collections.singletonList(testEmployee),
                PageRequest.of(0, 20),
                1
        );
        when(employeeManagementService.getAllEmployees(any())).thenReturn(page);

        // When & Then
        mockMvc.perform(get("/api/v1/employees")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Should return employee by ID")
    void getEmployeeById_WhenExists_ShouldReturn200() throws Exception {
        // Given
        when(employeeManagementService.getEmployeeById(1L)).thenReturn(testEmployee);

        // When & Then
        mockMvc.perform(get("/api/v1/employees/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("john.doe@hospital.com"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Should update employee when valid data provided")
    void updateEmployee_WithValidData_ShouldReturn200() throws Exception {
        // Given
        UpdateEmployeeRequest updateRequest = UpdateEmployeeRequest.builder()
                .id(1L)
                .firstName("John")
                .fatherName("Michael")
                .familyName("Doe")
                .username("johndoe")
                .email("john.doe@hospital.com")
                .phone("1234567890")
                .gender("Male")
                .dateOfBirth(LocalDate.of(1985, 5, 15))
                .address("123 Medical Street")
                .categoryId(1L)
                .build();

        when(employeeManagementService.updateEmployee(any(UpdateEmployeeRequest.class), anyString()))
                .thenReturn(testEmployee);

        // When & Then
        mockMvc.perform(put("/api/v1/employees/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Should delete employee")
    void deleteEmployee_ShouldReturn204() throws Exception {
        // When & Then
        mockMvc.perform(delete("/api/v1/employees/1")
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "RECEPTIONIST")
    @DisplayName("Should search employees with criteria")
    void searchEmployees_WithCriteria_ShouldReturn200() throws Exception {
        // Given
        Page<EmployeeDTO> page = new PageImpl<>(
                Collections.singletonList(testEmployee),
                PageRequest.of(0, 20),
                1
        );
        when(employeeManagementService.searchEmployees(any())).thenReturn(page);

        // When & Then
        mockMvc.perform(get("/api/v1/employees/search")
                        .param("keyword", "John")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].firstName").value("John"));
    }

    @Test
    @DisplayName("Should return 403 when not authenticated")
    void getAllEmployees_WithoutAuthentication_ShouldReturn403() throws Exception {
        // When & Then
        // Note: With Spring Security test profile, unauthenticated requests return 403 Forbidden
        mockMvc.perform(get("/api/v1/employees"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PATIENT")
    @DisplayName("Should return 403 when insufficient permissions")
    void createEmployee_WithInsufficientPermissions_ShouldReturn403() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/v1/employees")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Should return 400 when validation fails")
    void createEmployee_WithInvalidData_ShouldReturn400() throws Exception {
        // Given - Invalid request (missing required fields)
        CreateEmployeeRequest invalidRequest = CreateEmployeeRequest.builder()
                .firstName("John") // Missing other required fields
                .build();

        // When & Then
        mockMvc.perform(post("/api/v1/employees")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }
}
