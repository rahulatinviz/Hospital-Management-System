package com.hospital.common.config;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Custom health indicator for database connection pool monitoring
 *
 * Provides detailed health information about the HikariCP connection pool
 * including active connections, idle connections, and waiting threads.
 *
 * Available at /actuator/health endpoint
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@Component
public class DatabaseHealthIndicator implements HealthIndicator {

    private static final Logger log = LoggerFactory.getLogger(DatabaseHealthIndicator.class);
    private final DataSource dataSource;

    public DatabaseHealthIndicator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Performs health check on the database connection pool
     *
     * @return Health status with connection pool details
     */
    @Override
    public Health health() {
        try {
            // Test database connectivity
            try (Connection connection = dataSource.getConnection()) {
                if (connection.isValid(5)) {
                    return buildHealthWithPoolStats(Health.up());
                } else {
                    log.warn("Database connection is not valid");
                    return Health.down()
                            .withDetail("error", "Connection validation failed")
                            .build();
                }
            }
        } catch (SQLException e) {
            log.error("Database health check failed", e);
            return Health.down()
                    .withDetail("error", e.getMessage())
                    .withException(e)
                    .build();
        }
    }

    /**
     * Builds health status with HikariCP pool statistics
     *
     * @param builder Health builder
     * @return Health status with pool details
     */
    private Health buildHealthWithPoolStats(Health.Builder builder) {
        if (dataSource instanceof HikariDataSource hikariDataSource) {
            HikariPoolMXBean poolMXBean = hikariDataSource.getHikariPoolMXBean();

            if (poolMXBean != null) {
                builder.withDetail("database", "MySQL")
                        .withDetail("pool.active", poolMXBean.getActiveConnections())
                        .withDetail("pool.idle", poolMXBean.getIdleConnections())
                        .withDetail("pool.total", poolMXBean.getTotalConnections())
                        .withDetail("pool.waiting", poolMXBean.getThreadsAwaitingConnection())
                        .withDetail("pool.max", hikariDataSource.getMaximumPoolSize())
                        .withDetail("pool.min", hikariDataSource.getMinimumIdle());

                // Check if pool is near capacity
                int activeConnections = poolMXBean.getActiveConnections();
                int maxPoolSize = hikariDataSource.getMaximumPoolSize();
                double utilization = (double) activeConnections / maxPoolSize;

                if (utilization > 0.8) {
                    log.warn("Connection pool utilization is high: {}%", utilization * 100);
                    builder.withDetail("warning", "Pool utilization above 80%");
                }
            }
        }

        return builder.build();
    }
}
