package com.hospital.module.patient.mapper;

import com.hospital.module.patient.dto.BloodGroupDTO;
import com.hospital.module.patient.dto.NextOfKinDTO;
import com.hospital.module.patient.dto.PatientDTO;
import com.hospital.module.patient.entity.BloodGroup;
import com.hospital.module.patient.entity.NextOfKin;
import com.hospital.module.patient.entity.Patient;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

/**
 * MapStruct mapper for Patient entity and DTOs
 */
@Mapper(componentModel = "spring")
public interface PatientMapper {

    /**
     * Convert Patient entity to PatientDTO
     */
    @Mapping(target = "bloodGroup", source = "bloodGroup")
    @Mapping(target = "nextOfKin", source = "nextOfKin")
    PatientDTO toDTO(Patient patient);

    /**
     * Convert list of patients to list of DTOs
     */
    List<PatientDTO> toDTOList(List<Patient> patients);

    /**
     * Map BloodGroup entity to DTO
     */
    BloodGroupDTO bloodGroupToDTO(BloodGroup bloodGroup);

    /**
     * Map NextOfKin entity to DTO
     */
    NextOfKinDTO nextOfKinToDTO(NextOfKin nextOfKin);

    /**
     * Map NextOfKinDTO to entity
     */
    NextOfKin nextOfKinToEntity(NextOfKinDTO dto);
}
