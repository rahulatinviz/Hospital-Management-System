package com.hospital.module.messaging.specification;

import com.hospital.module.messaging.entity.Message;
import com.hospital.module.employee.entity.Employee;
import com.hospital.module.patient.entity.Patient;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Specification class for dynamic Message queries using Criteria API.
 */
public class MessageSpecification {

    public static Specification<Message> isNotDeleted() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.isFalse(root.get("deleted"));
    }

    public static Specification<Message> isUnread() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.isFalse(root.get("messageStatus"));
    }

    public static Specification<Message> isRead() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.isTrue(root.get("messageStatus"));
    }

    public static Specification<Message> sentBy(Employee employee) {
        return (root, query, criteriaBuilder) -> {
            if (employee == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("fromEmployee"), employee);
        };
    }

    public static Specification<Message> receivedBy(Employee employee) {
        return (root, query, criteriaBuilder) -> {
            if (employee == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("toEmployee"), employee);
        };
    }

    public static Specification<Message> relatedToPatient(Patient patient) {
        return (root, query, criteriaBuilder) -> {
            if (patient == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("patient"), patient);
        };
    }

    public static Specification<Message> searchByKeyword(String keyword) {
        return (root, query, criteriaBuilder) -> {
            if (keyword == null || keyword.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            String pattern = "%" + keyword.toLowerCase() + "%";
            return criteriaBuilder.or(
                criteriaBuilder.like(criteriaBuilder.lower(root.get("subject")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("messageBody")), pattern)
            );
        };
    }

    public static Specification<Message> messageDateBetween(LocalDateTime startDate, LocalDateTime endDate) {
        return (root, query, criteriaBuilder) -> {
            if (startDate == null && endDate == null) {
                return criteriaBuilder.conjunction();
            }

            List<Predicate> predicates = new ArrayList<>();
            if (startDate != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("messageDate"), startDate));
            }
            if (endDate != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("messageDate"), endDate));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<Message> recentMessages(int days) {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.greaterThanOrEqualTo(
                root.get("messageDate"),
                LocalDateTime.now().minusDays(days)
            );
    }
}
