package com.hospital.module.pharmacy.mapper;

import com.hospital.module.pharmacy.dto.CreateDrugRequest;
import com.hospital.module.pharmacy.dto.DrugDTO;
import com.hospital.module.pharmacy.dto.DrugSaleDTO;
import com.hospital.module.pharmacy.dto.SelledDrugDTO;
import com.hospital.module.pharmacy.dto.StockAlertDTO;
import com.hospital.module.pharmacy.dto.UpdateDrugRequest;
import com.hospital.module.pharmacy.entity.Drug;
import com.hospital.module.pharmacy.entity.SelledDrug;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * MapStruct mapper for Drug and SelledDrug entities
 * Used in HMS-SVC-011 through HMS-SVC-014
 */
@Mapper(componentModel = "spring")
public interface DrugMapper {

    // ========== DRUG MAPPINGS ==========

    /**
     * Convert Drug entity to DrugDTO
     */
    @Mapping(target = "addedByEmployeeId", source = "addedBy.id")
    @Mapping(target = "addedByEmployeeName", expression = "java(getEmployeeName(drug))")
    @Mapping(target = "isExpired", expression = "java(isExpired(drug.getExpiryDate()))")
    @Mapping(target = "isLowStock", expression = "java(isLowStock(drug.getQuantity()))")
    @Mapping(target = "isOutOfStock", expression = "java(isOutOfStock(drug.getQuantity()))")
    DrugDTO toDTO(Drug drug);

    /**
     * Convert CreateDrugRequest to Drug entity
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "addedBy", ignore = true) // Set manually in service
    Drug toEntity(CreateDrugRequest request);

    /**
     * Update Drug entity from UpdateDrugRequest
     */
    @Mapping(target = "addedBy", ignore = true) // Don't change original creator
    void updateEntityFromDTO(UpdateDrugRequest request, @org.mapstruct.MappingTarget Drug drug);

    // ========== SELLED DRUG MAPPINGS ==========

    /**
     * Convert SelledDrug entity to DrugSaleDTO
     */
    @Mapping(target = "drugId", source = "drug.id")
    @Mapping(target = "drugName", source = "drug.name")
    @Mapping(target = "drugCost", source = "drug.cost")
    @Mapping(target = "pharmacistId", source = "pharmacist.id")
    @Mapping(target = "pharmacistName", expression = "java(getPharmacistName(selledDrug))")
    @Mapping(target = "patientId", source = "patient.id")
    @Mapping(target = "patientName", expression = "java(getPatientName(selledDrug))")
    @Mapping(target = "totalCost", expression = "java(calculateTotalCost(selledDrug))")
    DrugSaleDTO toSaleDTO(SelledDrug selledDrug);

    /**
     * Convert SelledDrug entity to SelledDrugDTO (detailed)
     */
    @Mapping(target = "drugId", source = "drug.id")
    @Mapping(target = "drugName", source = "drug.name")
    @Mapping(target = "unitCost", source = "drug.cost")
    @Mapping(target = "pharmacistId", source = "pharmacist.id")
    @Mapping(target = "pharmacistFirstName", source = "pharmacist.firstName")
    @Mapping(target = "pharmacistFamilyName", source = "pharmacist.familyName")
    @Mapping(target = "pharmacistEmail", source = "pharmacist.email")
    @Mapping(target = "patientId", source = "patient.id")
    @Mapping(target = "patientFirstName", source = "patient.name")
    @Mapping(target = "patientFamilyName", source = "patient.familyName")
    @Mapping(target = "patientNationalId", ignore = true) // Patient doesn't have nationalId in this version
    @Mapping(target = "totalAmount", expression = "java(calculateTotalCost(selledDrug))")
    SelledDrugDTO toDetailedDTO(SelledDrug selledDrug);

    /**
     * Convert Drug entity to StockAlertDTO
     */
    @Mapping(target = "drugId", source = "id")
    @Mapping(target = "drugName", source = "name")
    @Mapping(target = "currentQuantity", source = "quantity")
    @Mapping(target = "threshold", ignore = true) // Set in service
    @Mapping(target = "alertLevel", ignore = true) // Calculated in service
    @Mapping(target = "isExpired", expression = "java(isExpired(drug.getExpiryDate()))")
    @Mapping(target = "alertMessage", ignore = true) // Generated in service
    @Mapping(target = "recommendedOrderQuantity", ignore = true) // Calculated in service
    StockAlertDTO toStockAlertDTO(Drug drug);

    // ========== HELPER METHODS ==========

    /**
     * Get employee full name
     */
    @Named("getEmployeeName")
    default String getEmployeeName(Drug drug) {
        if (drug.getAddedBy() == null) {
            return null;
        }
        return drug.getAddedBy().getFirstName() + " " + drug.getAddedBy().getFamilyName();
    }

    /**
     * Get pharmacist full name
     */
    @Named("getPharmacistName")
    default String getPharmacistName(SelledDrug selledDrug) {
        if (selledDrug.getPharmacist() == null) {
            return null;
        }
        return selledDrug.getPharmacist().getFirstName() + " " + selledDrug.getPharmacist().getFamilyName();
    }

    /**
     * Get patient full name
     */
    @Named("getPatientName")
    default String getPatientName(SelledDrug selledDrug) {
        if (selledDrug.getPatient() == null) {
            return null;
        }
        return selledDrug.getPatient().getName() + " " + selledDrug.getPatient().getFamilyName();
    }

    /**
     * Calculate total cost (quantity * unit cost)
     */
    @Named("calculateTotalCost")
    default BigDecimal calculateTotalCost(SelledDrug selledDrug) {
        if (selledDrug.getDrug() == null || selledDrug.getQuantity() == null) {
            return BigDecimal.ZERO;
        }
        return selledDrug.getDrug().getCost().multiply(BigDecimal.valueOf(selledDrug.getQuantity()));
    }

    /**
     * Check if drug is expired
     */
    @Named("isExpired")
    default Boolean isExpired(LocalDate expiryDate) {
        if (expiryDate == null) {
            return false;
        }
        return expiryDate.isBefore(LocalDate.now());
    }

    /**
     * Check if drug is low stock (< 10 units)
     */
    @Named("isLowStock")
    default Boolean isLowStock(Integer quantity) {
        return quantity != null && quantity > 0 && quantity < 10;
    }

    /**
     * Check if drug is out of stock
     */
    @Named("isOutOfStock")
    default Boolean isOutOfStock(Integer quantity) {
        return quantity != null && quantity == 0;
    }
}
