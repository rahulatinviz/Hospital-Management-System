package com.hospital.module.employee.controller;

import com.hospital.module.employee.dto.CreateEmployeeRequest;
import com.hospital.module.employee.dto.EmployeeDTO;
import com.hospital.module.employee.dto.EmployeeSearchCriteria;
import com.hospital.module.employee.dto.UpdateEmployeeRequest;
import com.hospital.module.employee.service.EmployeeManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

/**
 * REST Controller for Employee Management
 * Implements HMS-CTL-001: Employee Controller REST API
 *
 * Provides endpoints for:
 * - Creating employees (doctors, nurses, pharmacists, etc.)
 * - Updating employee information
 * - Retrieving employee details
 * - Searching employees with filters
 * - Deleting employees (soft delete)
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
@Validated
@Tag(name = "Employee Management", description = "APIs for managing hospital employees including doctors, nurses, pharmacists, and administrative staff")
@SecurityRequirement(name = "Bearer Authentication")
public class EmployeeController {

    private final EmployeeManagementService employeeManagementService;

    /**
     * Get all employees with pagination
     *
     * @param page Page number (0-indexed)
     * @param size Page size
     * @param sortBy Sort field
     * @param sortDir Sort direction (ASC/DESC)
     * @return Paginated list of employees
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "List all employees", description = "Retrieve a paginated list of all non-deleted employees")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved employees"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - Invalid or missing authentication"),
            @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions")
    })
    public ResponseEntity<Page<EmployeeDTO>> getAllEmployees(
            @Parameter(description = "Page number (0-indexed)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of items per page") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field") @RequestParam(defaultValue = "id") String sortBy,
            @Parameter(description = "Sort direction") @RequestParam(defaultValue = "ASC") String sortDir) {

        log.debug("GET /api/v1/employees - page: {}, size: {}", page, size);

        Sort.Direction direction = "DESC".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<EmployeeDTO> employees = employeeManagementService.getAllEmployees(pageable);

        return ResponseEntity.ok(employees);
    }

    /**
     * Get employee by ID
     *
     * @param id Employee ID
     * @return Employee details
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'DOCTOR', 'NURSE')")
    @Operation(summary = "Get employee by ID", description = "Retrieve detailed information about a specific employee")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Employee found"),
            @ApiResponse(responseCode = "404", description = "Employee not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<EmployeeDTO> getEmployeeById(
            @Parameter(description = "Employee ID") @PathVariable Long id) {

        log.debug("GET /api/v1/employees/{}", id);

        EmployeeDTO employee = employeeManagementService.getEmployeeById(id);

        return ResponseEntity.ok(employee);
    }

    /**
     * Create new employee
     *
     * @param request Employee creation request
     * @param user Authenticated user
     * @return Created employee
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create new employee", description = "Register a new employee in the system")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Employee created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "409", description = "Employee with same email/username already exists"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<EmployeeDTO> createEmployee(
            @Parameter(description = "Employee creation request") @Valid @RequestBody CreateEmployeeRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/employees - Creating employee with email: {}", request.getEmail());

        EmployeeDTO createdEmployee = employeeManagementService.createEmployee(request, user.getUsername());

        URI location = URI.create("/api/v1/employees/" + createdEmployee.getId());
        return ResponseEntity.created(location).body(createdEmployee);
    }

    /**
     * Update existing employee
     *
     * @param id Employee ID
     * @param request Employee update request
     * @param user Authenticated user
     * @return Updated employee
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update employee", description = "Update existing employee information")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Employee updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "404", description = "Employee not found"),
            @ApiResponse(responseCode = "409", description = "Email/username conflict"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<EmployeeDTO> updateEmployee(
            @Parameter(description = "Employee ID") @PathVariable Long id,
            @Parameter(description = "Employee update request") @Valid @RequestBody UpdateEmployeeRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("PUT /api/v1/employees/{} - Updating employee", id);

        // Ensure ID in path matches ID in request body
        request.setId(id);

        EmployeeDTO updatedEmployee = employeeManagementService.updateEmployee(request, user.getUsername());

        return ResponseEntity.ok(updatedEmployee);
    }

    /**
     * Delete employee (soft delete)
     *
     * @param id Employee ID
     * @param user Authenticated user
     * @return No content
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete employee", description = "Soft delete an employee (sets deleted flag)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Employee deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Employee not found"),
            @ApiResponse(responseCode = "400", description = "Employee already deleted"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<Void> deleteEmployee(
            @Parameter(description = "Employee ID") @PathVariable Long id,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("DELETE /api/v1/employees/{}", id);

        employeeManagementService.deleteEmployee(id, user.getUsername());

        return ResponseEntity.noContent().build();
    }

    /**
     * Search employees with filters
     *
     * @param keyword Search keyword (name, email, username)
     * @param categoryId Category ID filter
     * @param gender Gender filter
     * @param employeeType Employee type filter
     * @param page Page number
     * @param size Page size
     * @param sortBy Sort field
     * @param sortDir Sort direction
     * @return Paginated search results
     */
    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Search employees", description = "Search employees with multiple filter criteria")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Search completed successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<Page<EmployeeDTO>> searchEmployees(
            @Parameter(description = "Search keyword") @RequestParam(required = false) String keyword,
            @Parameter(description = "Category ID") @RequestParam(required = false) Long categoryId,
            @Parameter(description = "Gender") @RequestParam(required = false) String gender,
            @Parameter(description = "Employee type") @RequestParam(required = false) String employeeType,
            @Parameter(description = "Page number") @RequestParam(defaultValue = "0") Integer page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "20") Integer size,
            @Parameter(description = "Sort field") @RequestParam(defaultValue = "id") String sortBy,
            @Parameter(description = "Sort direction") @RequestParam(defaultValue = "ASC") String sortDir) {

        log.debug("GET /api/v1/employees/search - keyword: {}, categoryId: {}", keyword, categoryId);

        EmployeeSearchCriteria criteria = EmployeeSearchCriteria.builder()
                .keyword(keyword)
                .categoryId(categoryId)
                .gender(gender)
                .employeeType(employeeType)
                .page(page)
                .size(size)
                .sortBy(sortBy)
                .sortDirection(sortDir)
                .build();

        Page<EmployeeDTO> results = employeeManagementService.searchEmployees(criteria);

        return ResponseEntity.ok(results);
    }
}
