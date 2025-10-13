package com.hospital.module.clinical.specification;

import com.hospital.module.clinical.entity.Disease;
import com.hospital.module.employee.entity.Employee;
import com.hospital.module.patient.entity.Patient;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Specification class for dynamic Disease queries using Criteria API.
 */
public class DiseaseSpecification {

    public static Specification<Disease> isNotDeleted() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.isFalse(root.get("deleted"));
    }

    public static Specification<Disease> hasPatient(Patient patient) {
        return (root, query, criteriaBuilder) -> {
            if (patient == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("patient"), patient);
        };
    }

    public static Specification<Disease> hasEmployee(Employee employee) {
        return (root, query, criteriaBuilder) -> {
            if (employee == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("employee"), employee);
        };
    }

    public static Specification<Disease> searchByDiseaseName(String keyword) {
        return (root, query, criteriaBuilder) -> {
            if (keyword == null || keyword.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            String pattern = "%" + keyword.toLowerCase() + "%";
            return criteriaBuilder.like(criteriaBuilder.lower(root.get("diseaseName")), pattern);
        };
    }

    public static Specification<Disease> diseaseDateBetween(LocalDate startDate, LocalDate endDate) {
        return (root, query, criteriaBuilder) -> {
            if (startDate == null && endDate == null) {
                return criteriaBuilder.conjunction();
            }

            List<Predicate> predicates = new ArrayList<>();
            if (startDate != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("diseaseDate"), startDate));
            }
            if (endDate != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("diseaseDate"), endDate));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<Disease> recentDiagnoses(int days) {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.greaterThanOrEqualTo(
                root.get("diseaseDate"),
                LocalDate.now().minusDays(days)
            );
    }
}
