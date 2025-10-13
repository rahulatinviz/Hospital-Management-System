package com.hospital.module.messaging.mapper;

import com.hospital.module.messaging.dto.ComposeMessageRequest;
import com.hospital.module.messaging.dto.MessageDTO;
import com.hospital.module.messaging.entity.Message;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for Message entity
 * HMS-SVC-024, HMS-SVC-025: Messaging Service
 */
@Mapper(componentModel = "spring")
public interface MessageMapper {

    /**
     * Convert Message entity to DTO
     */
    @Mapping(source = "fromEmployee.id", target = "fromEmployeeId")
    @Mapping(source = "fromEmployee.firstName", target = "fromEmployeeName")
    @Mapping(source = "toEmployee.id", target = "toEmployeeId")
    @Mapping(source = "toEmployee.firstName", target = "toEmployeeName")
    @Mapping(source = "patient.id", target = "toPatientId")
    @Mapping(source = "patient.name", target = "toPatientName")
    @Mapping(source = "createdDate", target = "createdAt")
    @Mapping(target = "recipientType", expression = "java(determineRecipientType(entity))")
    MessageDTO toDTO(Message entity);

    /**
     * Convert ComposeMessageRequest to Message entity
     * Note: Sender and recipient relationships must be set manually
     * Audit fields are automatically managed by JPA
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "messageDate", ignore = true)
    @Mapping(target = "messageStatus", ignore = true)
    @Mapping(target = "fromEmployee", ignore = true)
    @Mapping(target = "toEmployee", ignore = true)
    @Mapping(target = "patient", ignore = true)
    Message toEntity(ComposeMessageRequest request);

    /**
     * Determine recipient type based on message
     */
    default String determineRecipientType(Message entity) {
        if (entity.getToEmployee() != null) {
            return "EMPLOYEE";
        } else if (entity.getPatient() != null) {
            return "PATIENT";
        }
        return "UNKNOWN";
    }
}
