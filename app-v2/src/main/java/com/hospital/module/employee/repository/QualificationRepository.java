package com.hospital.module.employee.repository;

import com.hospital.module.employee.entity.Employee;
import com.hospital.module.employee.entity.Qualification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for Qualification entity.
 * Manages employee qualifications/educational credentials.
 */
@Repository
public interface QualificationRepository extends JpaRepository<Qualification, Long>,
                                                  JpaSpecificationExecutor<Qualification> {

    /**
     * Find all qualifications for a specific employee
     */
    List<Qualification> findByEmployeeAndDeletedFalse(Employee employee);

    /**
     * Find all qualifications by employee ID
     */
    List<Qualification> findByEmployeeIdAndDeletedFalse(Long employeeId);

    /**
     * Find qualifications by degree name
     */
    List<Qualification> findByDegreeContainingIgnoreCaseAndDeletedFalse(String degree);

    /**
     * Find qualifications by institute name
     */
    List<Qualification> findByInstituteNameContainingIgnoreCaseAndDeletedFalse(String instituteName);

    /**
     * Count qualifications for an employee
     */
    long countByEmployeeAndDeletedFalse(Employee employee);

    /**
     * Count qualifications by employee ID
     */
    long countByEmployeeIdAndDeletedFalse(Long employeeId);
}
