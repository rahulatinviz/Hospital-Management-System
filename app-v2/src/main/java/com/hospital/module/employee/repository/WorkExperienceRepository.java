package com.hospital.module.employee.repository;

import com.hospital.module.employee.entity.Employee;
import com.hospital.module.employee.entity.WorkExperience;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for WorkExperience entity.
 * Manages employee work experience/employment history.
 */
@Repository
public interface WorkExperienceRepository extends JpaRepository<WorkExperience, Long>,
                                                   JpaSpecificationExecutor<WorkExperience> {

    /**
     * Find all work experiences for a specific employee
     */
    List<WorkExperience> findByEmployeeAndDeletedFalse(Employee employee);

    /**
     * Find all work experiences by employee ID
     */
    List<WorkExperience> findByEmployeeIdAndDeletedFalse(Long employeeId);

    /**
     * Find work experiences by organization name
     */
    List<WorkExperience> findByOrganizationNameContainingIgnoreCaseAndDeletedFalse(String organizationName);

    /**
     * Find work experiences by position/role
     */
    List<WorkExperience> findByPositionContainingIgnoreCaseAndDeletedFalse(String position);

    /**
     * Count work experiences for an employee
     */
    long countByEmployeeAndDeletedFalse(Employee employee);

    /**
     * Count work experiences by employee ID
     */
    long countByEmployeeIdAndDeletedFalse(Long employeeId);

    /**
     * Calculate total years of experience for an employee
     * Uses native SQL to calculate duration in years
     */
    @Query(value = "SELECT SUM(TIMESTAMPDIFF(YEAR, start_date, COALESCE(end_date, CURDATE()))) " +
                   "FROM work_experience " +
                   "WHERE employee_id = :employeeId AND deleted = false",
           nativeQuery = true)
    Double calculateTotalYearsOfExperience(@Param("employeeId") Long employeeId);
}
