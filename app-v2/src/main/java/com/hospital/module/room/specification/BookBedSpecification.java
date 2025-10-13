package com.hospital.module.room.specification;

import com.hospital.module.room.entity.BookBed;
import com.hospital.module.room.entity.Room;
import com.hospital.module.patient.entity.Patient;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Specification class for dynamic BookBed queries using Criteria API.
 */
public class BookBedSpecification {

    public static Specification<BookBed> isNotDeleted() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.isFalse(root.get("deleted"));
    }

    public static Specification<BookBed> isActive() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.isTrue(root.get("status"));
    }

    public static Specification<BookBed> hasPatient(Patient patient) {
        return (root, query, criteriaBuilder) -> {
            if (patient == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("patient"), patient);
        };
    }

    public static Specification<BookBed> hasRoom(Room room) {
        return (root, query, criteriaBuilder) -> {
            if (room == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("room"), room);
        };
    }

    public static Specification<BookBed> hasDepartment(String department) {
        return (root, query, criteriaBuilder) -> {
            if (department == null || department.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("department"), department);
        };
    }

    public static Specification<BookBed> datePlacedBetween(LocalDateTime startDate, LocalDateTime endDate) {
        return (root, query, criteriaBuilder) -> {
            if (startDate == null && endDate == null) {
                return criteriaBuilder.conjunction();
            }

            List<Predicate> predicates = new ArrayList<>();
            if (startDate != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("datePlaced"), startDate));
            }
            if (endDate != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("datePlaced"), endDate));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
