# HMS-INF-004: Centralized Logging Configuration

## Story Information

- **Story ID:** HMS-INF-004
- **Title:** Configure Centralized Logging with SLF4J and Logback
- **Module:** Infrastructure
- **Phase:** 1 (Foundation & Setup)
- **Priority:** Medium
- **Estimated Effort:** 3 hours
- **Dependencies:** HMS-INF-001

## Description

As a developer, I want to configure centralized logging with proper log levels and formatting, so that we can trace application behavior, debug issues, and maintain audit trails, replacing the legacy System.out.println() and printStackTrace() calls.

## Current State

- Logging via System.out.println()
- Stack traces printed to console with printStackTrace()
- No log levels (everything is INFO level)
- No log file rotation
- No correlation IDs for tracing requests

## Target State

- SLF4J with Logback for structured logging
- Different log levels (TRACE, DEBUG, INFO, WARN, ERROR)
- Log files with daily rotation
- Request correlation IDs for tracing
- Separate log files for audit trail
- JSON log format option for log aggregation

## Acceptance Criteria

1. **GIVEN** the application starts
   **WHEN** I check the logs directory
   **THEN** rolling log files should be created (application.log, application-{date}.log)

2. **GIVEN** an HTTP request is processed
   **WHEN** I view the logs
   **THEN** each log entry should include correlation ID

3. **GIVEN** different log levels are configured
   **WHEN** code logs at various levels
   **THEN** only logs at configured level and above should appear

4. **GIVEN** sensitive operations (login, password change)
   **WHEN** these occur
   **THEN** they should be logged to separate audit.log file

5. **GIVEN** log files exceed size limit
   **WHEN** size reaches 100MB or day changes
   **THEN** logs should automatically rotate

## Technical Implementation

### Logback Configuration (logback-spring.xml)
```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <include resource="org/springframework/boot/logging/logback/defaults.xml"/>

    <property name="LOG_PATH" value="logs"/>
    <property name="LOG_FILE" value="${LOG_PATH}/application.log"/>
    <property name="AUDIT_FILE" value="${LOG_PATH}/audit.log"/>

    <!-- Console Appender -->
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] [%X{correlationId}] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>

    <!-- Rolling File Appender -->
    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>${LOG_FILE}</file>
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] [%X{correlationId}] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
        <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
            <fileNamePattern>${LOG_PATH}/application-%d{yyyy-MM-dd}.log</fileNamePattern>
            <maxHistory>30</maxHistory>
            <totalSizeCap>3GB</totalSizeCap>
        </rollingPolicy>
        <triggeringPolicy class="ch.qos.logback.core.rolling.SizeBasedTriggeringPolicy">
            <maxFileSize>100MB</maxFileSize>
        </triggeringPolicy>
    </appender>

    <!-- Audit Log Appender -->
    <appender name="AUDIT" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>${AUDIT_FILE}</file>
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%X{correlationId}] [%X{username}] %msg%n</pattern>
        </encoder>
        <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
            <fileNamePattern>${LOG_PATH}/audit-%d{yyyy-MM-dd}.log</fileNamePattern>
            <maxHistory>90</maxHistory>
        </rollingPolicy>
    </appender>

    <!-- Audit Logger -->
    <logger name="com.hospital.audit" level="INFO" additivity="false">
        <appender-ref ref="AUDIT"/>
    </logger>

    <!-- Application Loggers -->
    <logger name="com.hospital" level="DEBUG"/>
    <logger name="org.springframework" level="INFO"/>
    <logger name="org.hibernate" level="INFO"/>
    <logger name="org.hibernate.SQL" level="DEBUG"/>
    <logger name="org.hibernate.type.descriptor.sql.BasicBinder" level="TRACE"/>

    <!-- Root Logger -->
    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
        <appender-ref ref="FILE"/>
    </root>
</configuration>
```

### Correlation ID Filter
```java
package com.hospital.common.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class CorrelationIdFilter extends OncePerRequestFilter {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String CORRELATION_ID_MDC_KEY = "correlationId";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String correlationId = request.getHeader(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isEmpty()) {
            correlationId = UUID.randomUUID().toString();
        }

        MDC.put(CORRELATION_ID_MDC_KEY, correlationId);
        response.addHeader(CORRELATION_ID_HEADER, correlationId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(CORRELATION_ID_MDC_KEY);
        }
    }
}
```

### Audit Logger Service
```java
package com.hospital.common.audit;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AuditLogger {

    private static final Logger AUDIT_LOG = LoggerFactory.getLogger("com.hospital.audit");

    public void logEmployeeCreated(Long employeeId, String createdBy) {
        MDC.put("username", createdBy);
        AUDIT_LOG.info("EMPLOYEE_CREATED - ID: {}, CreatedBy: {}", employeeId, createdBy);
        MDC.remove("username");
    }

    public void logEmployeeUpdated(Long employeeId, String updatedBy) {
        MDC.put("username", updatedBy);
        AUDIT_LOG.info("EMPLOYEE_UPDATED - ID: {}, UpdatedBy: {}", employeeId, updatedBy);
        MDC.remove("username");
    }

    public void logEmployeeDeleted(Long employeeId, String deletedBy) {
        MDC.put("username", deletedBy);
        AUDIT_LOG.info("EMPLOYEE_DELETED - ID: {}, DeletedBy: {}", employeeId, deletedBy);
        MDC.remove("username");
    }

    public void logPasswordChanged(String username, String changedBy) {
        MDC.put("username", changedBy);
        AUDIT_LOG.info("PASSWORD_CHANGED - Username: {}, ChangedBy: {}", username, changedBy);
        MDC.remove("username");
    }

    public void logLoginAttempt(String username, boolean success) {
        MDC.put("username", username);
        AUDIT_LOG.info("LOGIN_ATTEMPT - Username: {}, Success: {}", username, success);
        MDC.remove("username");
    }

    public void logDrugSold(Long drugId, Long patientId, int quantity, String soldBy) {
        MDC.put("username", soldBy);
        AUDIT_LOG.info("DRUG_SOLD - DrugID: {}, PatientID: {}, Quantity: {}, SoldBy: {}",
                      drugId, patientId, quantity, soldBy);
        MDC.remove("username");
    }
}
```

### Usage Example in Service
```java
package com.hospital.module.employee.service;

import com.hospital.common.audit.AuditLogger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final AuditLogger auditLogger;

    public EmployeeDTO createEmployee(CreateEmployeeRequest request, String createdBy) {
        log.debug("Creating employee with email: {}", request.getEmail());

        // Business logic...
        Employee employee = employeeRepository.save(newEmployee);

        log.info("Employee created successfully with ID: {}", employee.getId());
        auditLogger.logEmployeeCreated(employee.getId(), createdBy);

        return mapper.toDTO(employee);
    }
}
```

## Business Rules to Preserve

- All critical operations must be logged for audit trail
- Password changes must be logged (but NOT the actual password)
- Employee and patient creation/updates/deletes must be audited
- Drug sales must be logged with quantity and patient information

## Testing Requirements

### Unit Tests

1. **Correlation ID Filter Test**
   ```java
   @SpringBootTest
   @AutoConfigureMockMvc
   class CorrelationIdFilterTest {

       @Autowired
       private MockMvc mockMvc;

       @Test
       void shouldAddCorrelationIdToResponse() throws Exception {
           mockMvc.perform(get("/api/health"))
                  .andExpect(header().exists("X-Correlation-ID"));
       }

       @Test
       void shouldUseProvidedCorrelationId() throws Exception {
           String correlationId = "test-correlation-id";

           mockMvc.perform(get("/api/health")
                  .header("X-Correlation-ID", correlationId))
                  .andExpect(header().string("X-Correlation-ID", correlationId));
       }
   }
   ```

2. **Audit Logger Test**
   ```java
   @ExtendWith(MockitoExtension.class)
   class AuditLoggerTest {

       @InjectMocks
       private AuditLogger auditLogger;

       @Test
       void shouldLogEmployeeCreated() {
           // Verify audit log entry is created
           auditLogger.logEmployeeCreated(1L, "admin");
           // Check logs directory for audit.log entry
       }
   }
   ```

### Integration Tests

1. **Log File Creation Test**
   ```java
   @SpringBootTest
   class LoggingConfigurationTest {

       @Test
       void shouldCreateLogFiles() {
           Path logPath = Paths.get("logs", "application.log");
           assertThat(Files.exists(logPath)).isTrue();
       }

       @Test
       void shouldCreateAuditLogFile() {
           Path auditPath = Paths.get("logs", "audit.log");
           assertThat(Files.exists(auditPath)).isTrue();
       }
   }
   ```

### Test Coverage Target
- 90% coverage for logging utilities

## Rollback Plan

1. If logging configuration causes issues:
   - Remove logback-spring.xml
   - Use Spring Boot default logging configuration
   - Adjust log levels via application.properties

2. If correlation ID filter causes performance issues:
   - Remove filter registration
   - Continue without correlation IDs temporarily

## Definition of Done

- [ ] logback-spring.xml created with rolling file appenders
- [ ] Correlation ID filter implemented and registered
- [ ] Audit logger service created
- [ ] Log files created in logs/ directory
- [ ] Correlation ID appears in all log entries
- [ ] Audit trail logs sensitive operations
- [ ] All System.out.println() replaced with proper logging
- [ ] Unit tests pass
- [ ] Integration tests verify log file creation
- [ ] Documentation updated with logging guidelines
- [ ] Code reviewed and approved
