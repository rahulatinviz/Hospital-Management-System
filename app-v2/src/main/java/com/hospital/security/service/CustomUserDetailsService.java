package com.hospital.security.service;

import com.hospital.module.employee.entity.Employee;
import com.hospital.module.employee.repository.EmployeeRepository;
import com.hospital.security.enums.EmployeeRole;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

/**
 * Custom UserDetailsService Implementation
 * Loads user details from Employee entity for Spring Security authentication
 */
@Service
@Slf4j
public class CustomUserDetailsService implements UserDetailsService {

    private final EmployeeRepository employeeRepository;

    public CustomUserDetailsService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    /**
     * Load user by username or email
     * Checks both username and email fields from Employee entity
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String usernameOrEmail) throws UsernameNotFoundException {
        log.debug("Loading user by username or email: {}", usernameOrEmail);

        // Try to find by email first, then by username
        Employee employee = employeeRepository.findByEmail(usernameOrEmail)
                .or(() -> employeeRepository.findByUsername(usernameOrEmail))
                .orElseThrow(() -> {
                    log.error("User not found with username or email: {}", usernameOrEmail);
                    return new UsernameNotFoundException(
                            "User not found with username or email: " + usernameOrEmail);
                });

        log.debug("Found employee: {} with category: {}",
                employee.getUsername(),
                employee.getCategory().getCategoryName());

        return buildUserDetails(employee);
    }

    /**
     * Load user by employee ID
     */
    @Transactional(readOnly = true)
    public UserDetails loadUserById(Long id) {
        log.debug("Loading user by ID: {}", id);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("User not found with ID: {}", id);
                    return new UsernameNotFoundException("User not found with ID: " + id);
                });

        return buildUserDetails(employee);
    }

    /**
     * Build Spring Security UserDetails from Employee entity
     */
    private UserDetails buildUserDetails(Employee employee) {
        List<GrantedAuthority> authorities = getAuthorities(employee);

        return User.builder()
                .username(employee.getUsername())
                .password(employee.getPassword())
                .authorities(authorities)
                .accountExpired(false)
                .accountLocked(false)
                .credentialsExpired(false)
                .disabled(false)
                .build();
    }

    /**
     * Get authorities/roles for the employee
     * Maps Category to Spring Security GrantedAuthority
     */
    private List<GrantedAuthority> getAuthorities(Employee employee) {
        String categoryName = employee.getCategory().getCategoryName();

        try {
            EmployeeRole role = EmployeeRole.fromCategoryName(categoryName);
            String securityRole = role.getSecurityRole();

            log.debug("Mapped category '{}' to security role '{}'", categoryName, securityRole);

            return Collections.singletonList(new SimpleGrantedAuthority(securityRole));
        } catch (IllegalArgumentException e) {
            log.warn("Unknown category name: {}. Using default user role.", categoryName);
            return Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"));
        }
    }

    /**
     * Get Employee entity by username or email
     */
    @Transactional(readOnly = true)
    public Employee getEmployeeByUsernameOrEmail(String usernameOrEmail) {
        return employeeRepository.findByEmail(usernameOrEmail)
                .or(() -> employeeRepository.findByUsername(usernameOrEmail))
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User not found with username or email: " + usernameOrEmail));
    }
}
