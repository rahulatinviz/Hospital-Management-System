package com.hospital.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * JPA configuration class
 * Separated from main application class to allow easy exclusion in tests
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
