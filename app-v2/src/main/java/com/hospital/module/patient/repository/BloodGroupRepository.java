package com.hospital.module.patient.repository;

import com.hospital.module.patient.entity.BloodGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for BloodGroup entity.
 */
@Repository
public interface BloodGroupRepository extends JpaRepository<BloodGroup, Long>,
                                               JpaSpecificationExecutor<BloodGroup> {

    Optional<BloodGroup> findByIdAndDeletedFalse(Long id);

    List<BloodGroup> findAllByDeletedFalse();

    Optional<BloodGroup> findByBloodGroupNameIgnoreCaseAndDeletedFalse(String bloodGroupName);

    boolean existsByBloodGroupNameIgnoreCase(String bloodGroupName);
}
