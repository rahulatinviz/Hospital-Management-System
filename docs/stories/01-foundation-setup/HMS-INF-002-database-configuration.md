# HMS-INF-002: Database Configuration and Connection Pooling

## Story Information

- **Story ID:** HMS-INF-002
- **Title:** Configure Database with HikariCP Connection Pooling
- **Module:** Infrastructure
- **Phase:** 1 (Foundation & Setup)
- **Priority:** Critical
- **Estimated Effort:** 3 hours
- **Dependencies:** HMS-INF-001

## Description

As a developer, I want to configure database connection pooling with HikariCP and Spring Boot optimized settings, so that the application has efficient database connection management compared to the legacy session-per-operation anti-pattern.

## Current State

- Hibernate sessions opened/closed per database operation
- No connection pooling configuration
- Manual session management in HibernateDriver class
- Potential connection leaks and performance issues
- hibernate.cfg.xml configuration

## Target State

- HikariCP connection pooling (default in Spring Boot)
- Optimized connection pool settings for hospital workload
- Spring-managed transactions
- Connection leak detection enabled
- Health checks for database connectivity

## Acceptance Criteria

1. **GIVEN** the application.properties file
   **WHEN** I configure HikariCP settings
   **THEN** connection pool should have:
   - Maximum pool size: 10 connections
   - Minimum idle connections: 5
   - Connection timeout: 30 seconds
   - Leak detection threshold: 60 seconds

2. **GIVEN** the database configuration
   **WHEN** application starts
   **THEN** connection pool should initialize successfully

3. **GIVEN** a database health check endpoint
   **WHEN** I call /actuator/health
   **THEN** it should show database status as "UP"

4. **GIVEN** multiple concurrent requests
   **WHEN** they access the database
   **THEN** connections should be reused from the pool

5. **GIVEN** a connection leak scenario
   **WHEN** connection is held longer than 60 seconds
   **THEN** warning should be logged with stack trace

## Technical Implementation

### Enhanced application.properties
```properties
# Database Configuration
spring.datasource.url=jdbc:mysql://localhost:3306/hospital_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=12345678
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# HikariCP Connection Pool
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.connection-timeout=30000
spring.datasource.hikari.idle-timeout=600000
spring.datasource.hikari.max-lifetime=1800000
spring.datasource.hikari.leak-detection-threshold=60000
spring.datasource.hikari.pool-name=HospitalHikariPool

# JPA Configuration
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect
spring.jpa.open-in-view=false
spring.jpa.properties.hibernate.jdbc.batch_size=20
spring.jpa.properties.hibernate.order_inserts=true
spring.jpa.properties.hibernate.order_updates=true

# Transaction Management
spring.transaction.default-timeout=30

# Actuator for Health Checks
management.endpoints.web.exposure.include=health,info
management.endpoint.health.show-details=always
```

### Database Configuration Class
```java
package com.hospital.common.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

@Slf4j
@Configuration
public class DatabaseConfig {

    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource.hikari")
    public HikariConfig hikariConfig() {
        HikariConfig config = new HikariConfig();
        log.info("Initializing HikariCP configuration");
        return config;
    }

    @Bean
    public DataSource dataSource(HikariConfig hikariConfig) {
        log.info("Creating HikariCP DataSource with pool size: {}",
                 hikariConfig.getMaximumPoolSize());
        return new HikariDataSource(hikariConfig);
    }
}
```

### Database Health Indicator
```java
package com.hospital.common.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseHealthIndicator implements HealthIndicator {

    private final DataSource dataSource;

    @Override
    public Health health() {
        try (Connection connection = dataSource.getConnection()) {
            if (connection.isValid(5)) {
                return Health.up()
                        .withDetail("database", "MySQL")
                        .withDetail("status", "Connection successful")
                        .build();
            } else {
                return Health.down()
                        .withDetail("database", "MySQL")
                        .withDetail("error", "Connection validation failed")
                        .build();
            }
        } catch (Exception e) {
            log.error("Database health check failed", e);
            return Health.down()
                    .withDetail("database", "MySQL")
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}
```

## Business Rules to Preserve

- Database connection must use existing hospital_db database
- Connection credentials remain the same (root/12345678)
- All existing tables must remain accessible
- No data loss during configuration change

## Testing Requirements

### Integration Tests

1. **Connection Pool Initialization Test**
   ```java
   @SpringBootTest
   class ConnectionPoolTest {

       @Autowired
       private DataSource dataSource;

       @Test
       void shouldInitializeHikariCP() {
           assertThat(dataSource).isInstanceOf(HikariDataSource.class);
           HikariDataSource hikariDataSource = (HikariDataSource) dataSource;
           assertThat(hikariDataSource.getMaximumPoolSize()).isEqualTo(10);
           assertThat(hikariDataSource.getMinimumIdle()).isEqualTo(5);
       }
   }
   ```

2. **Concurrent Connection Test**
   ```java
   @SpringBootTest
   class ConcurrentConnectionTest {

       @Autowired
       private DataSource dataSource;

       @Test
       void shouldHandleConcurrentConnections() throws Exception {
           List<Future<Boolean>> futures = new ArrayList<>();
           ExecutorService executor = Executors.newFixedThreadPool(15);

           for (int i = 0; i < 15; i++) {
               Future<Boolean> future = executor.submit(() -> {
                   try (Connection conn = dataSource.getConnection()) {
                       return conn.isValid(5);
                   }
               });
               futures.add(future);
           }

           for (Future<Boolean> future : futures) {
               assertThat(future.get()).isTrue();
           }

           executor.shutdown();
       }
   }
   ```

3. **Database Health Check Test**
   ```java
   @SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
   @AutoConfigureMockMvc
   class DatabaseHealthTest {

       @Autowired
       private MockMvc mockMvc;

       @Test
       void shouldReturnHealthyDatabaseStatus() throws Exception {
           mockMvc.perform(get("/actuator/health"))
                  .andExpect(status().isOk())
                  .andExpect(jsonPath("$.status").value("UP"))
                  .andExpect(jsonPath("$.components.db.status").value("UP"));
       }
   }
   ```

### Test Coverage Target
- 100% coverage for configuration classes

## Rollback Plan

1. If HikariCP configuration causes issues:
   - Remove custom HikariConfig bean
   - Use Spring Boot auto-configuration defaults
   - Increase timeout values if connection errors occur

2. If connection pool exhaustion occurs:
   - Increase maximum-pool-size to 20
   - Decrease connection-timeout to 20 seconds
   - Add more aggressive leak detection

3. Emergency rollback:
   - Revert to original Hibernate configuration
   - Use hibernate.cfg.xml with basic connection settings

## Definition of Done

- [ ] HikariCP configured with optimized settings
- [ ] Database health indicator implemented
- [ ] Spring Actuator health endpoint enabled
- [ ] Connection pool initialization test passes
- [ ] Concurrent connection test passes (15 concurrent connections)
- [ ] Health endpoint returns UP status
- [ ] Connection leak detection verified with logs
- [ ] Performance test shows improved connection reuse vs. legacy
- [ ] Documentation updated with connection pool metrics
- [ ] Code reviewed and approved
