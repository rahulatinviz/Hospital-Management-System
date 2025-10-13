package com.hospital.module.clinical.mapper;

import com.hospital.module.clinical.dto.CreateDiseaseRequest;
import com.hospital.module.clinical.dto.DiseaseDTO;
import com.hospital.module.clinical.dto.UpdateDiseaseRequest;
import com.hospital.module.clinical.entity.Disease;
import com.hospital.module.employee.entity.Employee;
import com.hospital.module.patient.entity.Patient;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * MapStruct mapper for Disease entity
 * HMS-SVC-015, HMS-SVC-016: Clinical Service
 */
@Mapper(componentModel = "spring")
public interface DiseaseMapper {

    /**
     * Convert Disease entity to DTO
     */
    @Mapping(source = "patient.id", target = "patientId")
    @Mapping(source = "patient.name", target = "patientName")
    @Mapping(source = "employee.id", target = "employeeId")
    @Mapping(source = "employee.firstName", target = "employeeName")
    @Mapping(source = "employee.category.categoryName", target = "doctorSpecialization")
    @Mapping(source = "createdDate", target = "createdAt")
    @Mapping(source = "lastModifiedDate", target = "updatedAt")
    DiseaseDTO toDTO(Disease entity);

    /**
     * Convert CreateDiseaseRequest to Disease entity
     * Note: Patient and Employee relationships must be set manually
     * Audit fields are automatically managed by JPA
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "patient", ignore = true)
    @Mapping(target = "employee", ignore = true)
    Disease toEntity(CreateDiseaseRequest request);

    /**
     * Update Disease entity from UpdateDiseaseRequest
     * Audit fields are automatically managed by JPA
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "patient", ignore = true)
    @Mapping(target = "employee", ignore = true)
    void updateEntity(@MappingTarget Disease entity, UpdateDiseaseRequest request);

    /**
     * Helper method to set patient reference
     */
    default Disease setPatient(Disease disease, Patient patient) {
        disease.setPatient(patient);
        return disease;
    }

    /**
     * Helper method to set employee reference
     */
    default Disease setEmployee(Disease disease, Employee employee) {
        disease.setEmployee(employee);
        return disease;
    }
}
