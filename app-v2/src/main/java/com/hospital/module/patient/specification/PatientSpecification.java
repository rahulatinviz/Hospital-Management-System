package com.hospital.module.patient.specification;

import com.hospital.module.patient.entity.BloodGroup;
import com.hospital.module.patient.entity.Patient;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Specification class for dynamic Patient queries using Criteria API.
 */
public class PatientSpecification {

    public static Specification<Patient> isNotDeleted() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.isFalse(root.get("deleted"));
    }

    public static Specification<Patient> hasBloodGroup(BloodGroup bloodGroup) {
        return (root, query, criteriaBuilder) -> {
            if (bloodGroup == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("bloodGroup"), bloodGroup);
        };
    }

    public static Specification<Patient> hasGender(String gender) {
        return (root, query, criteriaBuilder) -> {
            if (gender == null || gender.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("gender"), gender);
        };
    }

    public static Specification<Patient> searchByName(String keyword) {
        return (root, query, criteriaBuilder) -> {
            if (keyword == null || keyword.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }

            String pattern = "%" + keyword.toLowerCase() + "%";
            return criteriaBuilder.or(
                criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("fatherName")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("familyName")), pattern)
            );
        };
    }

    public static Specification<Patient> searchByEmailOrPhone(String keyword) {
        return (root, query, criteriaBuilder) -> {
            if (keyword == null || keyword.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }

            String pattern = "%" + keyword.toLowerCase() + "%";
            return criteriaBuilder.or(
                criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), pattern),
                criteriaBuilder.like(root.get("phone"), pattern)
            );
        };
    }

    public static Specification<Patient> globalSearch(String keyword) {
        return (root, query, criteriaBuilder) -> {
            if (keyword == null || keyword.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }

            String pattern = "%" + keyword.toLowerCase() + "%";
            return criteriaBuilder.or(
                criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("fatherName")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("familyName")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), pattern),
                criteriaBuilder.like(root.get("phone"), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("address")), pattern)
            );
        };
    }

    public static Specification<Patient> joiningDateBetween(LocalDateTime startDate, LocalDateTime endDate) {
        return (root, query, criteriaBuilder) -> {
            if (startDate == null && endDate == null) {
                return criteriaBuilder.conjunction();
            }

            if (startDate != null && endDate != null) {
                return criteriaBuilder.between(root.get("joiningDate"), startDate, endDate);
            } else if (startDate != null) {
                return criteriaBuilder.greaterThanOrEqualTo(root.get("joiningDate"), startDate);
            } else {
                return criteriaBuilder.lessThanOrEqualTo(root.get("joiningDate"), endDate);
            }
        };
    }

    public static Specification<Patient> dateOfBirthBetween(LocalDate startDate, LocalDate endDate) {
        return (root, query, criteriaBuilder) -> {
            if (startDate == null && endDate == null) {
                return criteriaBuilder.conjunction();
            }

            if (startDate != null && endDate != null) {
                return criteriaBuilder.between(root.get("dateOfBirth"), startDate, endDate);
            } else if (startDate != null) {
                return criteriaBuilder.greaterThanOrEqualTo(root.get("dateOfBirth"), startDate);
            } else {
                return criteriaBuilder.lessThanOrEqualTo(root.get("dateOfBirth"), endDate);
            }
        };
    }

    public static Specification<Patient> ageRange(Integer minAge, Integer maxAge) {
        return (root, query, criteriaBuilder) -> {
            if (minAge == null && maxAge == null) {
                return criteriaBuilder.conjunction();
            }

            LocalDate today = LocalDate.now();
            List<Predicate> predicates = new ArrayList<>();

            if (maxAge != null) {
                LocalDate minDob = today.minusYears(maxAge + 1).plusDays(1);
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("dateOfBirth"), minDob));
            }

            if (minAge != null) {
                LocalDate maxDob = today.minusYears(minAge);
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("dateOfBirth"), maxDob));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<Patient> advancedFilter(
        BloodGroup bloodGroup,
        String keyword,
        LocalDateTime joinStartDate,
        LocalDateTime joinEndDate,
        String gender
    ) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(criteriaBuilder.isFalse(root.get("deleted")));

            if (bloodGroup != null) {
                predicates.add(criteriaBuilder.equal(root.get("bloodGroup"), bloodGroup));
            }

            if (keyword != null && !keyword.trim().isEmpty()) {
                String pattern = "%" + keyword.toLowerCase() + "%";
                Predicate keywordPredicate = criteriaBuilder.or(
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("familyName")), pattern),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), pattern)
                );
                predicates.add(keywordPredicate);
            }

            if (joinStartDate != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("joiningDate"), joinStartDate));
            }
            if (joinEndDate != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("joiningDate"), joinEndDate));
            }

            if (gender != null && !gender.trim().isEmpty()) {
                predicates.add(criteriaBuilder.equal(root.get("gender"), gender));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
