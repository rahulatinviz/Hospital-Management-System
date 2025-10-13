package com.hospital.module.room.repository;

import com.hospital.module.room.entity.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for RoomType entity.
 */
@Repository
public interface RoomTypeRepository extends JpaRepository<RoomType, Long>,
                                             JpaSpecificationExecutor<RoomType> {

    Optional<RoomType> findByIdAndDeletedFalse(Long id);
    List<RoomType> findAllByDeletedFalse();
    Optional<RoomType> findByTypeOfRoomIgnoreCaseAndDeletedFalse(String typeOfRoom);
    boolean existsByTypeOfRoomIgnoreCase(String typeOfRoom);
}
