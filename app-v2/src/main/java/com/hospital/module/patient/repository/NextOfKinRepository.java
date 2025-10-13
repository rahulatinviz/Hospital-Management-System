package com.hospital.module.patient.repository;

import com.hospital.module.patient.entity.NextOfKin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for NextOfKin entity.
 */
@Repository
public interface NextOfKinRepository extends JpaRepository<NextOfKin, Long>,
                                              JpaSpecificationExecutor<NextOfKin> {

    Optional<NextOfKin> findByIdAndDeletedFalse(Long id);

    List<NextOfKin> findAllByDeletedFalse();

    List<NextOfKin> findByPhoneAndDeletedFalse(String phone);

    List<NextOfKin> findByFullNameContainingIgnoreCaseAndDeletedFalse(String fullName);
}
