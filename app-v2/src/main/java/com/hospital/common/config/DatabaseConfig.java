package com.hospital.common.config;

import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * Database configuration class for HikariCP connection pooling
 *
 * Configures the connection pool with optimal settings for the hospital management system:
 * - Maximum pool size: 10 connections
 * - Minimum idle connections: 5
 * - Connection timeout: 30 seconds
 * - Leak detection threshold: 60 seconds
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@Configuration
public class DatabaseConfig {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConfig.class);

    /**
     * Creates the DataSourceProperties bean from application.properties
     *
     * @return DataSourceProperties with URL, username, and password
     */
    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource")
    public DataSourceProperties dataSourceProperties() {
        return new DataSourceProperties();
    }

    /**
     * Creates the DataSource bean using HikariCP with Spring Boot auto-configuration
     *
     * This method reads configuration from both:
     * - spring.datasource.* (URL, username, password)
     * - spring.datasource.hikari.* (HikariCP-specific settings)
     *
     * @param properties the datasource properties
     * @return configured HikariDataSource
     */
    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource.hikari")
    public DataSource dataSource(DataSourceProperties properties) {
        log.info("Creating HikariCP DataSource");

        HikariDataSource dataSource = properties.initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();

        log.info("HikariCP DataSource created successfully with URL: {}",
                properties.getUrl());
        log.info("HikariCP pool configuration - Max: {}, Min Idle: {}",
                dataSource.getMaximumPoolSize(), dataSource.getMinimumIdle());

        return dataSource;
    }
}
