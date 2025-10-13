package com.hospital.module.employee.specification;

import com.hospital.module.employee.entity.Category;
import com.hospital.module.employee.entity.Employee;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Specification class for dynamic Employee queries using Criteria API.
 * Provides reusable, type-safe query conditions that can be combined.
 *
 * Usage example:
 * <pre>
 * Specification<Employee> spec = EmployeeSpecification.isNotDeleted()
 *     .and(EmployeeSpecification.hasCategory(category))
 *     .and(EmployeeSpecification.searchByKeyword("john"));
 * List<Employee> employees = employeeRepository.findAll(spec);
 * </pre>
 */
public class EmployeeSpecification {

    /**
     * Base specification to exclude soft-deleted records
     * Should be combined with all other specifications
     */
    public static Specification<Employee> isNotDeleted() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.isFalse(root.get("deleted"));
    }

    /**
     * Specification to include soft-deleted records
     * Use when you need to query deleted employees
     */
    public static Specification<Employee> includingDeleted() {
        return (root, query, criteriaBuilder) ->
            criteriaBuilder.conjunction(); // Always true
    }

    /**
     * Filter by category
     */
    public static Specification<Employee> hasCategory(Category category) {
        return (root, query, criteriaBuilder) -> {
            if (category == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("category"), category);
        };
    }

    /**
     * Filter by category ID
     */
    public static Specification<Employee> hasCategoryId(Long categoryId) {
        return (root, query, criteriaBuilder) -> {
            if (categoryId == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("category").get("id"), categoryId);
        };
    }

    /**
     * Filter by gender
     */
    public static Specification<Employee> hasGender(String gender) {
        return (root, query, criteriaBuilder) -> {
            if (gender == null || gender.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.equal(root.get("gender"), gender);
        };
    }

    /**
     * Search by keyword in name fields (firstName, fatherName, familyName)
     * Case-insensitive partial match
     */
    public static Specification<Employee> searchByName(String keyword) {
        return (root, query, criteriaBuilder) -> {
            if (keyword == null || keyword.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }

            String pattern = "%" + keyword.toLowerCase() + "%";
            return criteriaBuilder.or(
                criteriaBuilder.like(criteriaBuilder.lower(root.get("firstName")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("fatherName")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("familyName")), pattern)
            );
        };
    }

    /**
     * Search by email or username
     * Case-insensitive partial match
     */
    public static Specification<Employee> searchByEmailOrUsername(String keyword) {
        return (root, query, criteriaBuilder) -> {
            if (keyword == null || keyword.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }

            String pattern = "%" + keyword.toLowerCase() + "%";
            return criteriaBuilder.or(
                criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("username")), pattern)
            );
        };
    }

    /**
     * Search by phone number
     */
    public static Specification<Employee> searchByPhone(String phone) {
        return (root, query, criteriaBuilder) -> {
            if (phone == null || phone.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }

            String pattern = "%" + phone + "%";
            return criteriaBuilder.like(root.get("phone"), pattern);
        };
    }

    /**
     * Search across all searchable fields (name, email, username, phone)
     * Use for global search functionality
     */
    public static Specification<Employee> globalSearch(String keyword) {
        return (root, query, criteriaBuilder) -> {
            if (keyword == null || keyword.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }

            String pattern = "%" + keyword.toLowerCase() + "%";
            return criteriaBuilder.or(
                criteriaBuilder.like(criteriaBuilder.lower(root.get("firstName")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("fatherName")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("familyName")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("username")), pattern),
                criteriaBuilder.like(root.get("phone"), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("address")), pattern)
            );
        };
    }

    /**
     * Filter by join date range
     */
    public static Specification<Employee> joinedBetween(LocalDate startDate, LocalDate endDate) {
        return (root, query, criteriaBuilder) -> {
            if (startDate == null && endDate == null) {
                return criteriaBuilder.conjunction();
            }

            if (startDate != null && endDate != null) {
                return criteriaBuilder.between(
                    root.get("joinDate"),
                    startDate.atStartOfDay(),
                    endDate.atTime(23, 59, 59)
                );
            } else if (startDate != null) {
                return criteriaBuilder.greaterThanOrEqualTo(
                    root.get("joinDate"),
                    startDate.atStartOfDay()
                );
            } else {
                return criteriaBuilder.lessThanOrEqualTo(
                    root.get("joinDate"),
                    endDate.atTime(23, 59, 59)
                );
            }
        };
    }

    /**
     * Filter by date of birth range
     */
    public static Specification<Employee> bornBetween(LocalDate startDate, LocalDate endDate) {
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

    /**
     * Filter employees by age range (calculated from date of birth)
     */
    public static Specification<Employee> ageRange(Integer minAge, Integer maxAge) {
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

    /**
     * Filter employees who have qualifications
     */
    public static Specification<Employee> hasQualifications() {
        return (root, query, criteriaBuilder) -> {
            Join<Object, Object> qualifications = root.join("qualifications");
            return criteriaBuilder.and(
                criteriaBuilder.isFalse(qualifications.get("deleted")),
                criteriaBuilder.isNotNull(qualifications.get("id"))
            );
        };
    }

    /**
     * Filter employees who have work experience
     */
    public static Specification<Employee> hasWorkExperience() {
        return (root, query, criteriaBuilder) -> {
            Join<Object, Object> experiences = root.join("workExperiences");
            return criteriaBuilder.and(
                criteriaBuilder.isFalse(experiences.get("deleted")),
                criteriaBuilder.isNotNull(experiences.get("id"))
            );
        };
    }

    /**
     * Exclude specific employee by ID
     * Useful for "select all except current user" scenarios
     */
    public static Specification<Employee> excludeId(Long id) {
        return (root, query, criteriaBuilder) -> {
            if (id == null) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.notEqual(root.get("id"), id);
        };
    }

    /**
     * Filter by multiple IDs
     */
    public static Specification<Employee> hasIdIn(List<Long> ids) {
        return (root, query, criteriaBuilder) -> {
            if (ids == null || ids.isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            return root.get("id").in(ids);
        };
    }

    /**
     * Complex filter combining multiple conditions
     * Example: Search active employees in specific category with keyword
     */
    public static Specification<Employee> advancedFilter(
        Category category,
        String keyword,
        LocalDate joinStartDate,
        LocalDate joinEndDate,
        String gender
    ) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Always exclude soft-deleted
            predicates.add(criteriaBuilder.isFalse(root.get("deleted")));

            // Filter by category
            if (category != null) {
                predicates.add(criteriaBuilder.equal(root.get("category"), category));
            }

            // Search by keyword
            if (keyword != null && !keyword.trim().isEmpty()) {
                String pattern = "%" + keyword.toLowerCase() + "%";
                Predicate keywordPredicate = criteriaBuilder.or(
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("firstName")), pattern),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("familyName")), pattern),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), pattern)
                );
                predicates.add(keywordPredicate);
            }

            // Filter by join date range
            if (joinStartDate != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                    root.get("joinDate"),
                    joinStartDate.atStartOfDay()
                ));
            }
            if (joinEndDate != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(
                    root.get("joinDate"),
                    joinEndDate.atTime(23, 59, 59)
                ));
            }

            // Filter by gender
            if (gender != null && !gender.trim().isEmpty()) {
                predicates.add(criteriaBuilder.equal(root.get("gender"), gender));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
