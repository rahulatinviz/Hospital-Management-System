package com.hospital.module.room.specification;

import com.hospital.module.room.entity.Room;
import com.hospital.module.room.entity.RoomType;
import org.springframework.data.jpa.domain.Specification;

/**
 * Specification class for dynamic Room queries using Criteria API.
 */
public class RoomSpecification {

    public static Specification<Room> isNotDeleted() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.isFalse(root.get("deleted"));
    }

    public static Specification<Room> hasAvailableBeds() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.greaterThan(root.get("numberOfAvailableBeds"), 0);
    }

    public static Specification<Room> isFullyOccupied() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.equal(root.get("numberOfAvailableBeds"), 0);
    }

    public static Specification<Room> hasRoomType(RoomType roomType) {
        return (root, query, criteriaBuilder) -> {
            if (roomType == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("roomType"), roomType);
        };
    }

    public static Specification<Room> hasRoomNumber(Integer roomNumber) {
        return (root, query, criteriaBuilder) -> {
            if (roomNumber == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("roomNumber"), roomNumber);
        };
    }

    public static Specification<Room> hasMinimumAvailableBeds(Integer minBeds) {
        return (root, query, criteriaBuilder) -> {
            if (minBeds == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.greaterThanOrEqualTo(root.get("numberOfAvailableBeds"), minBeds);
        };
    }
}
