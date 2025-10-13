package com.hospital.module.employee.mapper;

import com.hospital.module.employee.dto.CategoryDTO;
import com.hospital.module.employee.dto.EmployeeDTO;
import com.hospital.module.employee.dto.QualificationDTO;
import com.hospital.module.employee.dto.WorkExperienceDTO;
import com.hospital.module.employee.entity.Category;
import com.hospital.module.employee.entity.Employee;
import com.hospital.module.employee.entity.Qualification;
import com.hospital.module.employee.entity.WorkExperience;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * MapStruct mapper for Employee entity and DTOs
 */
@Mapper(componentModel = "spring")
public interface EmployeeMapper {

    /**
     * Convert Employee entity to EmployeeDTO
     * Automatically derives employee type from concrete class
     */
    @Mapping(target = "employeeType", expression = "java(getEmployeeType(employee))")
    @Mapping(target = "dateOfBirth", source = "dateOfBirth")
    EmployeeDTO toDTO(Employee employee);

    /**
     * Convert list of employees to list of DTOs
     */
    List<EmployeeDTO> toDTOList(List<Employee> employees);

    /**
     * Map Qualification entity to DTO
     */
    QualificationDTO qualificationToDTO(Qualification qualification);

    /**
     * Map WorkExperience entity to DTO
     */
    WorkExperienceDTO workExperienceToDTO(WorkExperience workExperience);

    /**
     * Map Category entity to DTO
     */
    CategoryDTO categoryToDTO(Category category);

    /**
     * Helper method to derive employee type from class name
     */
    default String getEmployeeType(Employee employee) {
        if (employee == null) {
            return null;
        }
        String className = employee.getClass().getSimpleName();
        // Handle base Employee class (Admin)
        return "Employee".equals(className) ? "Admin" : className;
    }
}
