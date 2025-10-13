package com.hospital.module.pharmacy.specification;

import com.hospital.module.pharmacy.entity.Drug;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Specification class for dynamic Drug queries using Criteria API.
 */
public class DrugSpecification {

    public static Specification<Drug> isNotDeleted() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.isFalse(root.get("deleted"));
    }

    public static Specification<Drug> searchByName(String keyword) {
        return (root, query, criteriaBuilder) -> {
            if (keyword == null || keyword.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            String pattern = "%" + keyword.toLowerCase() + "%";
            return criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern);
        };
    }

    public static Specification<Drug> hasLowStock(Integer threshold) {
        return (root, query, criteriaBuilder) -> {
            if (threshold == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.lessThanOrEqualTo(root.get("quantity"), threshold);
        };
    }

    public static Specification<Drug> hasStock() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.greaterThan(root.get("quantity"), 0);
    }

    public static Specification<Drug> isExpired() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.lessThan(root.get("expiryDate"), LocalDate.now());
    }

    public static Specification<Drug> expiresWithinDays(int days) {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.between(
                root.get("expiryDate"),
                LocalDate.now(),
                LocalDate.now().plusDays(days)
            );
    }

    public static Specification<Drug> costBetween(BigDecimal minCost, BigDecimal maxCost) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (minCost != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("cost"), minCost));
            }
            if (maxCost != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("cost"), maxCost));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
