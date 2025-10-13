package com.hospital.security.enums;

/**
 * Employee Role Enum
 * Represents the various roles/categories in the hospital management system.
 * Maps to the Category entity's categoryName field.
 */
public enum EmployeeRole {
    ADMIN("Admin"),
    DOCTOR("Doctor"),
    NURSE("Nurse"),
    PHARMACIST("Pharmacist"),
    RECEPTIONIST("Receptionist"),
    ACCOUNTANT("Accountant"),
    LAB_TECHNICIAN("Lab Technician"),
    XRAY_TECHNICIAN("Xray Technician");

    private final String categoryName;

    EmployeeRole(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    /**
     * Get Spring Security role name (with ROLE_ prefix)
     */
    public String getSecurityRole() {
        return "ROLE_" + this.name();
    }

    /**
     * Convert category name to EmployeeRole
     */
    public static EmployeeRole fromCategoryName(String categoryName) {
        for (EmployeeRole role : values()) {
            if (role.categoryName.equalsIgnoreCase(categoryName)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown category name: " + categoryName);
    }

    /**
     * Check if the given category name is valid
     */
    public static boolean isValidCategoryName(String categoryName) {
        try {
            fromCategoryName(categoryName);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
