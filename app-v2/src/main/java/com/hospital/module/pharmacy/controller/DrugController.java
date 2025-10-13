package com.hospital.module.pharmacy.controller;

import com.hospital.module.pharmacy.dto.*;
import com.hospital.module.pharmacy.service.PharmacyService;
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
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * REST Controller for Drug/Pharmacy Management
 * Implements HMS-CTL-003: Drug Controller REST API
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/drugs")
@RequiredArgsConstructor
@Validated
@Tag(name = "Pharmacy Management", description = "APIs for managing drug inventory, sales, and stock alerts")
@SecurityRequirement(name = "Bearer Authentication")
public class DrugController {

    private final PharmacyService pharmacyService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    @Operation(summary = "List all drugs", description = "Retrieve a paginated list of all drugs in inventory")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully retrieved drugs"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<Page<DrugDTO>> getAllDrugs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "ASC") String sortDir) {

        log.debug("GET /api/v1/drugs - page: {}, size: {}", page, size);

        Sort.Direction direction = "DESC".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<DrugDTO> drugs = pharmacyService.getAllDrugs(pageable);

        return ResponseEntity.ok(drugs);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST', 'DOCTOR')")
    @Operation(summary = "Get drug by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Drug found"),
            @ApiResponse(responseCode = "404", description = "Drug not found")
    })
    public ResponseEntity<DrugDTO> getDrugById(@PathVariable Long id) {
        log.debug("GET /api/v1/drugs/{}", id);
        DrugDTO drug = pharmacyService.getDrugById(id);
        return ResponseEntity.ok(drug);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    @Operation(summary = "Add new drug to inventory")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Drug added successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input data"),
            @ApiResponse(responseCode = "409", description = "Drug with same name already exists")
    })
    public ResponseEntity<DrugDTO> createDrug(
            @Valid @RequestBody CreateDrugRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/drugs - Adding drug: {}", request.getName());

        DrugDTO createdDrug = pharmacyService.createDrug(request, user.getUsername());

        URI location = URI.create("/api/v1/drugs/" + createdDrug.getId());
        return ResponseEntity.created(location).body(createdDrug);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    @Operation(summary = "Update drug information")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Drug updated successfully"),
            @ApiResponse(responseCode = "404", description = "Drug not found")
    })
    public ResponseEntity<DrugDTO> updateDrug(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDrugRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("PUT /api/v1/drugs/{}", id);
        request.setId(id);

        DrugDTO updatedDrug = pharmacyService.updateDrug(request, user.getUsername());

        return ResponseEntity.ok(updatedDrug);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete drug")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Drug deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Drug not found")
    })
    public ResponseEntity<Void> deleteDrug(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("DELETE /api/v1/drugs/{}", id);

        pharmacyService.deleteDrug(id, user.getUsername());

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/sales")
    @PreAuthorize("hasAnyRole('PHARMACIST', 'ADMIN')")
    @Operation(summary = "Process drug sale", description = "Record a drug sale transaction")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Sale processed successfully"),
            @ApiResponse(responseCode = "400", description = "Insufficient stock"),
            @ApiResponse(responseCode = "404", description = "Drug or patient not found")
    })
    public ResponseEntity<DrugSaleDTO> processDrugSale(
            @Valid @RequestBody DrugSaleRequest request,
            @AuthenticationPrincipal UserDetails user) {

        log.debug("POST /api/v1/drugs/sales - Processing sale for patient: {}", request.getPatientId());

        DrugSaleDTO sale = pharmacyService.sellDrug(request, user.getUsername());

        URI location = URI.create("/api/v1/drugs/sales/" + sale.getId());
        return ResponseEntity.created(location).body(sale);
    }

    @GetMapping("/stock-alerts")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    @Operation(summary = "Get low stock alerts", description = "Retrieve drugs that are low on stock")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved stock alerts")
    public ResponseEntity<List<StockAlertDTO>> getStockAlerts() {
        log.debug("GET /api/v1/drugs/stock-alerts");

        List<StockAlertDTO> alerts = pharmacyService.getLowStockAlerts();

        return ResponseEntity.ok(alerts);
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST', 'DOCTOR')")
    @Operation(summary = "Search drugs by name or description")
    @ApiResponse(responseCode = "200", description = "Search completed successfully")
    public ResponseEntity<Page<DrugDTO>> searchDrugs(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        log.debug("GET /api/v1/drugs/search - keyword: {}", keyword);

        Pageable pageable = PageRequest.of(page, size);
        Page<DrugDTO> results = pharmacyService.searchDrugs(keyword, pageable);

        return ResponseEntity.ok(results);
    }
}
