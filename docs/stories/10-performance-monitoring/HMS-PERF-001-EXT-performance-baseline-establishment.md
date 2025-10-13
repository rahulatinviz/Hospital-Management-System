# HMS-PERF-001-EXT: Performance Baseline Establishment

## Story Information

- **Story ID:** HMS-PERF-001-EXT
- **Title:** Establish Performance Baselines and Service Level Objectives (SLOs) for All API Endpoints
- **Module:** Performance Monitoring - Baseline Metrics
- **Phase:** 10 (Performance Monitoring)
- **Priority:** HIGH
- **Estimated Effort:** 4 hours
- **Dependencies:** HMS-INF-002 (Transaction Management), HMS-SVC-* (All Service Layer Stories)
- **Risk Level:** MEDIUM - Performance Requirements Not Met

## Description

As a performance engineer, I want to establish comprehensive performance baselines for all API endpoints and define Service Level Objectives (SLOs) based on legacy system measurements, so that we can detect performance regressions early in the migration process and ensure the new Spring Boot application meets or exceeds legacy system performance.

## Problem Statement

Without established performance baselines:
- Cannot detect performance regressions during migration
- No objective criteria for "acceptable performance"
- No SLOs to guide optimization efforts
- No alerts for performance degradation
- Cannot compare new system to legacy system
- Stakeholders have no confidence in new system speed

## Performance Categories

### 1. API Response Time Targets

| Endpoint Category | p50 | p95 | p99 | Max Acceptable |
|-------------------|-----|-----|-----|----------------|
| Authentication | < 150ms | < 200ms | < 500ms | 1s |
| Employee List/Search | < 200ms | < 300ms | < 600ms | 1.5s |
| Patient List/Search | < 250ms | < 400ms | < 800ms | 2s |
| Drug Search | < 100ms | < 150ms | < 300ms | 500ms |
| Bed Availability Check | < 150ms | < 200ms | < 400ms | 1s |
| Booking Operations | < 200ms | < 350ms | < 700ms | 2s |
| Report Generation (PDF) | < 5s | < 8s | < 12s | 15s |
| Dashboard Queries | < 300ms | < 500ms | < 1s | 2s |

### 2. Database Query Performance Targets

| Query Type | p95 Target | Max Acceptable |
|------------|------------|----------------|
| Simple SELECT by ID | < 10ms | 25ms |
| Complex JOIN (2-3 tables) | < 50ms | 100ms |
| Aggregate queries (COUNT, SUM) | < 100ms | 250ms |
| Full-text search | < 200ms | 500ms |
| Paginated list queries | < 75ms | 150ms |

### 3. Throughput Targets

| Metric | Target | Min Acceptable |
|--------|--------|----------------|
| Sustained requests/sec | 100 req/s | 50 req/s |
| Peak requests/sec | 200 req/s | 100 req/s |
| Concurrent users | 50+ | 25+ |
| Transaction commit rate | 80/s | 40/s |

### 4. System Resource Targets

| Resource | Target | Max Acceptable |
|----------|--------|----------------|
| JVM Heap Usage | < 70% | 85% |
| Database Connection Pool | < 80% | 90% |
| CPU Usage (sustained) | < 60% | 80% |
| Response time variance | < 20% | 40% |

### 5. Error Rate Targets

| Metric | Target | Max Acceptable |
|--------|--------|----------------|
| HTTP 4xx error rate | < 2% | 5% |
| HTTP 5xx error rate | < 0.1% | 1% |
| Database query errors | < 0.01% | 0.1% |
| Transaction rollback rate | < 1% | 3% |

## Performance-Critical Endpoints

### Identified High-Risk Endpoints (N+1 Query Candidates)

1. **GET /api/employees** - Risk: EAGER fetch of qualifications + work experiences
2. **GET /api/patients** - Risk: EAGER fetch of next_of_kin + blood_group + lab + xray
3. **GET /api/drugs/invoice/{patientId}** - Risk: Iterating over sold drugs + deletions
4. **GET /api/rooms/availability** - Risk: EAGER fetch of room_type + bookings
5. **GET /api/dashboard/stats** - Risk: Multiple aggregate queries without optimization

## Current State (Legacy System Baseline)

### Legacy System Measurements (Estimated)

Based on legacy codebase analysis:

```
Legacy Performance Characteristics:
- Servlet-based request handling (blocking I/O)
- Hibernate 4.3.1 with EAGER fetching by default
- No query optimization
- No caching layer
- No connection pooling configuration visible
- No transaction timeout configuration
- Session-per-request pattern (opens/closes per operation)
```

**Estimated Legacy Performance:**
- Simple operations (get by ID): 50-100ms
- List operations (employees, patients): 500ms - 2s (N+1 queries!)
- Complex queries (dashboard): 1s - 3s
- Report generation: 5s - 15s (Jasper Reports compilation + rendering)

**Legacy Code References:**
- HospitalService: `src/main/java/com/hospital/entities/HospitalService.java` (lines 1-500)
- HibernateDriver: `src/main/java/com/hospital/DbConfig/HibernateDriver.java` (lines 1-100)
- Employee entity (EAGER fetch): `src/main/java/com/hospital/models/Employee.java` (lines 76-82)
  ```java
  @OneToMany(fetch = FetchType.EAGER, targetEntity = WorkExperince.class, cascade = { CascadeType.ALL })
  @JoinColumn(name = "employee_id")
  private List<WorkExperince> workExperinces;

  @OneToMany(fetch = FetchType.EAGER, targetEntity = Qualification.class, cascade = { CascadeType.ALL })
  @JoinColumn(name = "employee_id")
  private List<Qualification> qualifications;
  ```

## Target State (Spring Boot with Performance Monitoring)

### Performance Monitoring Infrastructure

```yaml
# application.yml - Performance Configuration

spring:
  jpa:
    show-sql: false  # Disable in production, enable in test
    properties:
      hibernate:
        format_sql: false
        jdbc:
          batch_size: 20  # Batch inserts/updates
          fetch_size: 50  # JDBC fetch size
        order_inserts: true
        order_updates: true
        query:
          in_clause_parameter_padding: true
        session:
          events:
            log:
              LOG_QUERIES_SLOWER_THAN_MS: 100  # Log slow queries
        generate_statistics: true  # Hibernate statistics for monitoring
        use_sql_comments: true  # Add comments to SQL for tracking

  # Datasource configuration
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000  # 30 seconds
      idle-timeout: 600000  # 10 minutes
      max-lifetime: 1800000  # 30 minutes
      leak-detection-threshold: 60000  # 60 seconds
      register-mbeans: true  # JMX monitoring

# Actuator endpoints for monitoring
management:
  endpoints:
    web:
      exposure:
        include: health,metrics,prometheus,info,env
  metrics:
    tags:
      application: ${spring.application.name}
      environment: ${spring.profiles.active}
    distribution:
      percentiles-histogram:
        http.server.requests: true
      slo:
        http.server.requests: 100ms,200ms,300ms,500ms,1s,2s,5s
    export:
      prometheus:
        enabled: true
        step: 1m  # Scrape interval

# Logging configuration for performance analysis
logging:
  level:
    org.hibernate.SQL: DEBUG  # SQL queries (test only)
    org.hibernate.type.descriptor.sql.BasicBinder: TRACE  # Bind parameters (test only)
    org.hibernate.stat: DEBUG  # Hibernate statistics
    com.zaxxer.hikari: DEBUG  # Connection pool
    com.hospital: INFO
    com.hospital.performance: DEBUG
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg - Duration: %X{duration}ms%n"
```

### Performance Interceptor (Request Duration Tracking)

```java
package com.hospital.performance;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class PerformanceInterceptor implements HandlerInterceptor {

    private final MeterRegistry meterRegistry;
    private static final String START_TIME_ATTRIBUTE = "startTime";
    private static final String REQUEST_PATH_ATTRIBUTE = "requestPath";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        long startTime = System.nanoTime();
        request.setAttribute(START_TIME_ATTRIBUTE, startTime);
        request.setAttribute(REQUEST_PATH_ATTRIBUTE, request.getRequestURI());

        MDC.put("requestId", java.util.UUID.randomUUID().toString());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        Long startTime = (Long) request.getAttribute(START_TIME_ATTRIBUTE);
        String requestPath = (String) request.getAttribute(REQUEST_PATH_ATTRIBUTE);

        if (startTime != null) {
            long endTime = System.nanoTime();
            long durationNanos = endTime - startTime;
            long durationMillis = TimeUnit.NANOSECONDS.toMillis(durationNanos);

            MDC.put("duration", String.valueOf(durationMillis));

            // Log slow requests (> 1 second)
            if (durationMillis > 1000) {
                log.warn("Slow request detected: {} {} - {}ms (status: {})",
                         request.getMethod(), requestPath, durationMillis, response.getStatus());
            }

            // Record metrics in Micrometer
            Timer.builder("http.request.duration")
                .tag("method", request.getMethod())
                .tag("uri", requestPath)
                .tag("status", String.valueOf(response.getStatus()))
                .tag("exception", ex != null ? ex.getClass().getSimpleName() : "none")
                .description("HTTP request duration")
                .register(meterRegistry)
                .record(durationNanos, TimeUnit.NANOSECONDS);

            MDC.clear();
        }
    }
}
```

### Database Query Performance Monitoring

```java
package com.hospital.performance;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Aspect
@Component
@ConditionalOnProperty(name = "performance.monitoring.enabled", havingValue = "true", matchIfMissing = true)
@Slf4j
public class RepositoryPerformanceAspect {

    private static final long SLOW_QUERY_THRESHOLD_MS = 100;

    @Around("execution(* com.hospital.repository..*(..))")
    public Object measureRepositoryPerformance(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        String methodName = joinPoint.getSignature().toShortString();

        try {
            Object result = joinPoint.proceed();
            long duration = System.currentTimeMillis() - startTime;

            // Log slow queries
            if (duration > SLOW_QUERY_THRESHOLD_MS) {
                log.warn("Slow repository query: {} - {}ms", methodName, duration);
            } else {
                log.debug("Repository query: {} - {}ms", methodName, duration);
            }

            return result;
        } catch (Throwable ex) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("Repository query failed: {} - {}ms - {}", methodName, duration, ex.getMessage());
            throw ex;
        }
    }
}
```

### Hibernate Statistics Monitoring

```java
package com.hospital.performance;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class HibernateStatisticsMonitor {

    private final EntityManagerFactory entityManagerFactory;
    private final MeterRegistry meterRegistry;
    private Statistics statistics;

    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        this.statistics = sessionFactory.getStatistics();
        this.statistics.setStatisticsEnabled(true);

        // Register Micrometer gauges for Hibernate statistics
        Gauge.builder("hibernate.queries.executed", statistics, Statistics::getQueryExecutionCount)
            .description("Total number of queries executed")
            .register(meterRegistry);

        Gauge.builder("hibernate.queries.cache.hits", statistics, Statistics::getQueryCacheHitCount)
            .description("Query cache hit count")
            .register(meterRegistry);

        Gauge.builder("hibernate.queries.cache.misses", statistics, Statistics::getQueryCacheMissCount)
            .description("Query cache miss count")
            .register(meterRegistry);

        Gauge.builder("hibernate.second.level.cache.hits", statistics, Statistics::getSecondLevelCacheHitCount)
            .description("Second-level cache hit count")
            .register(meterRegistry);

        Gauge.builder("hibernate.second.level.cache.misses", statistics, Statistics::getSecondLevelCacheMissCount)
            .description("Second-level cache miss count")
            .register(meterRegistry);

        Gauge.builder("hibernate.sessions.opened", statistics, Statistics::getSessionOpenCount)
            .description("Sessions opened")
            .register(meterRegistry);

        Gauge.builder("hibernate.sessions.closed", statistics, Statistics::getSessionCloseCount)
            .description("Sessions closed")
            .register(meterRegistry);

        Gauge.builder("hibernate.transactions", statistics, Statistics::getTransactionCount)
            .description("Transactions started")
            .register(meterRegistry);

        Gauge.builder("hibernate.connections", statistics, Statistics::getConnectCount)
            .description("Database connections obtained")
            .register(meterRegistry);

        log.info("Hibernate statistics monitoring enabled");
    }

    @Scheduled(fixedRate = 60000)  // Every minute
    public void logStatistics() {
        if (statistics.isStatisticsEnabled()) {
            log.info("Hibernate Statistics: Queries={}, QueryCacheHits={}, QueryCacheMisses={}, " +
                     "SecondLevelCacheHits={}, SecondLevelCacheMisses={}, Sessions={}, Transactions={}",
                     statistics.getQueryExecutionCount(),
                     statistics.getQueryCacheHitCount(),
                     statistics.getQueryCacheMissCount(),
                     statistics.getSecondLevelCacheHitCount(),
                     statistics.getSecondLevelCacheMissCount(),
                     statistics.getSessionOpenCount(),
                     statistics.getTransactionCount());
        }
    }

    public void clearStatistics() {
        statistics.clear();
        log.info("Hibernate statistics cleared");
    }
}
```

## Load Testing Setup

### JMeter Test Plan Structure

```xml
<!-- HMS_Load_Test.jmx -->
<jmeterTestPlan version="1.2">
  <hashTree>
    <TestPlan>
      <stringProp name="TestPlan.comments">Hospital Management System - Load Test</stringProp>
      <boolProp name="TestPlan.functional_mode">false</boolProp>
      <boolProp name="TestPlan.serialize_threadgroups">false</boolProp>
    </TestPlan>

    <!-- Thread Groups for different user roles -->
    <ThreadGroup name="Receptionists">
      <intProp name="ThreadGroup.num_threads">10</intProp>
      <intProp name="ThreadGroup.ramp_time">30</intProp>
      <longProp name="ThreadGroup.duration">600</longProp>
    </ThreadGroup>

    <ThreadGroup name="Doctors">
      <intProp name="ThreadGroup.num_threads">15</intProp>
      <intProp name="ThreadGroup.ramp_time">30</intProp>
      <longProp name="ThreadGroup.duration">600</longProp>
    </ThreadGroup>

    <ThreadGroup name="Pharmacists">
      <intProp name="ThreadGroup.num_threads">8</intProp>
      <intProp name="ThreadGroup.ramp_time">30</intProp>
      <longProp name="ThreadGroup.duration">600</longProp>
    </ThreadGroup>

    <!-- HTTP Samplers for different operations -->
    <!-- Authentication -->
    <HTTPSamplerProxy name="Login">
      <stringProp name="HTTPSampler.domain">${__P(target.host,localhost)}</stringProp>
      <stringProp name="HTTPSampler.port">${__P(target.port,8080)}</stringProp>
      <stringProp name="HTTPSampler.path">/api/auth/login</stringProp>
      <stringProp name="HTTPSampler.method">POST</stringProp>
    </HTTPSamplerProxy>

    <!-- Patient Operations -->
    <HTTPSamplerProxy name="List Patients">
      <stringProp name="HTTPSampler.path">/api/patients?page=0&size=20</stringProp>
      <stringProp name="HTTPSampler.method">GET</stringProp>
    </HTTPSamplerProxy>

    <!-- Assertions -->
    <ResponseAssertion name="Response Time < 500ms">
      <collectionProp name="Asserion.test_strings">
        <stringProp name="49586">200</stringProp>
      </collectionProp>
    </ResponseAssertion>

    <DurationAssertion name="Duration Assertion">
      <longProp name="DurationAssertion.duration">500</longProp>
    </DurationAssertion>
  </hashTree>
</jmeterTestPlan>
```

### Gatling Simulation (Alternative)

```scala
package simulations

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scala.concurrent.duration._

class HospitalManagementSimulation extends Simulation {

  val httpProtocol = http
    .baseUrl("http://localhost:8080")
    .acceptHeader("application/json")
    .contentTypeHeader("application/json")

  // Scenario 1: Receptionist workflow
  val receptionistScenario = scenario("Receptionist Workflow")
    .exec(
      http("Login")
        .post("/api/auth/login")
        .body(StringBody("""{"username":"receptionist1","password":"password"}"""))
        .check(status.is(200))
        .check(jsonPath("$.token").saveAs("authToken"))
    )
    .pause(2.seconds)
    .exec(
      http("List Patients")
        .get("/api/patients?page=0&size=20")
        .header("Authorization", "Bearer ${authToken}")
        .check(status.is(200))
        .check(responseTimeInMillis.lt(300))
    )
    .pause(5.seconds)
    .exec(
      http("Check Room Availability")
        .get("/api/rooms/availability")
        .header("Authorization", "Bearer ${authToken}")
        .check(status.is(200))
        .check(responseTimeInMillis.lt(200))
    )
    .pause(3.seconds)
    .exec(
      http("Book Bed")
        .post("/api/bookings")
        .header("Authorization", "Bearer ${authToken}")
        .body(StringBody("""{"roomId":1,"patientId":10,"department":"Emergency"}"""))
        .check(status.is(201))
        .check(responseTimeInMillis.lt(350))
    )

  // Scenario 2: Pharmacist workflow
  val pharmacistScenario = scenario("Pharmacist Workflow")
    .exec(
      http("Login")
        .post("/api/auth/login")
        .body(StringBody("""{"username":"pharmacist1","password":"password"}"""))
        .check(status.is(200))
        .check(jsonPath("$.token").saveAs("authToken"))
    )
    .pause(2.seconds)
    .exec(
      http("Search Drug")
        .get("/api/drugs/search?query=Aspirin")
        .header("Authorization", "Bearer ${authToken}")
        .check(status.is(200))
        .check(responseTimeInMillis.lt(150))
    )
    .pause(3.seconds)
    .exec(
      http("Sell Drug")
        .post("/api/drugs/sell")
        .header("Authorization", "Bearer ${authToken}")
        .body(StringBody("""{"drugId":5,"quantity":2,"patientId":10,"dosagePerDay":"1x daily"}"""))
        .check(status.is(201))
        .check(responseTimeInMillis.lt(200))
    )

  setUp(
    receptionistScenario.inject(rampUsers(10).during(30.seconds)),
    pharmacistScenario.inject(rampUsers(8).during(30.seconds))
  ).protocols(httpProtocol)
   .maxDuration(10.minutes)
   .assertions(
     global.responseTime.percentile3.lt(500),  // p95 < 500ms
     global.responseTime.percentile4.lt(1000), // p99 < 1s
     global.successfulRequests.percent.gt(99)  // > 99% success
   )
}
```

## Acceptance Criteria

### 1. Performance Baselines Documented

**GIVEN** the Spring Boot application is deployed
**WHEN** baseline performance tests are executed
**THEN** performance metrics should be documented for all endpoints
**AND** metrics should include p50, p95, p99, and max response times
**AND** documentation should compare new system to legacy system estimates

### 2. SLOs Defined for All Endpoints

**GIVEN** performance baselines are established
**WHEN** SLOs are defined
**THEN** each API endpoint should have defined SLO targets
**AND** SLOs should include response time, throughput, and error rate
**AND** SLOs should be achievable but challenging

### 3. Prometheus Metrics Exported

**GIVEN** the application is running
**WHEN** Prometheus scrapes metrics
**THEN** `/actuator/prometheus` endpoint should expose:
  - HTTP request duration histograms
  - Hibernate query statistics
  - Database connection pool metrics
  - JVM memory metrics
  - Error rates by endpoint
**AND** metrics should be tagged with endpoint, method, status

### 4. Slow Query Detection Working

**GIVEN** database query monitoring is enabled
**WHEN** a query takes > 100ms
**THEN** a warning log should be generated
**AND** the log should include query details, duration, and parameters
**AND** metric `hibernate.queries.slow.count` should increment

### 5. Request Duration Tracking Accurate

**GIVEN** performance interceptor is active
**WHEN** an HTTP request is processed
**THEN** request duration should be calculated accurately
**AND** duration should be logged in MDC context
**AND** duration should be recorded in Micrometer timer

### 6. Load Test Passes with Acceptable Performance

**GIVEN** JMeter/Gatling load test is executed
**WHEN** 50 concurrent users perform typical operations
**THEN** p95 response time should be < 500ms for most endpoints
**AND** p99 response time should be < 1s for most endpoints
**AND** success rate should be > 99%
**AND** no OutOfMemoryErrors should occur

### 7. Database Connection Pool Monitored

**GIVEN** HikariCP is configured
**WHEN** application is under load
**THEN** connection pool metrics should be available:
  - Active connections
  - Idle connections
  - Connection wait time
  - Connection timeout count
**AND** connection pool utilization should be < 80%

### 8. Hibernate Statistics Collected

**GIVEN** Hibernate statistics are enabled
**WHEN** application processes requests
**THEN** statistics should track:
  - Query execution count
  - Query cache hits/misses
  - Second-level cache hits/misses
  - Session open/close count
**AND** statistics should be logged every minute

### 9. Grafana Dashboard Created

**GIVEN** Prometheus metrics are exported
**WHEN** Grafana dashboard is created
**THEN** dashboard should display:
  - Request rate by endpoint
  - Response time percentiles (p50, p95, p99)
  - Error rate by status code
  - Database query performance
  - JVM memory usage
  - Connection pool utilization
**AND** dashboard should auto-refresh every 30 seconds

### 10. Performance Regression Alerts Configured

**GIVEN** baseline performance is established
**WHEN** performance degrades beyond threshold
**THEN** alerts should fire when:
  - p95 response time > 2x baseline for 5 minutes
  - Error rate > 1% for 5 minutes
  - Database connection pool > 90% for 5 minutes
  - JVM heap usage > 85% for 5 minutes
**AND** alerts should notify DevOps team via Slack/email

### 11. N+1 Query Detection Active

**GIVEN** query logging is enabled
**WHEN** an endpoint executes multiple queries for a single operation
**THEN** N+1 query pattern should be detected
**AND** warning log should be generated
**AND** query count should be tracked in metrics

### 12. Performance Test Reports Generated

**GIVEN** load tests are executed
**WHEN** tests complete
**THEN** HTML reports should be generated with:
  - Response time distribution charts
  - Throughput over time
  - Error rate by endpoint
  - Resource utilization (CPU, memory)
**AND** reports should be archived for comparison

### 13. Baseline vs Legacy Comparison Documented

**GIVEN** baseline performance is measured
**WHEN** compared to legacy system
**THEN** documentation should show:
  - Improvement percentage for each endpoint
  - Regression areas (if any)
  - Root cause analysis for regressions
**AND** stakeholders should approve performance improvements

### 14. Performance Budget Defined

**GIVEN** SLOs are established
**WHEN** new features are added
**THEN** performance budget should specify:
  - Max acceptable response time increase (e.g., +10%)
  - Max acceptable database query increase (e.g., +2 queries)
**AND** CI/CD pipeline should enforce performance budget

### 15. Documentation Complete

**GIVEN** all performance monitoring is implemented
**WHEN** documentation is reviewed
**THEN** documentation should include:
  - Performance baseline table (all endpoints)
  - SLO definitions
  - Load testing procedures
  - Monitoring setup guide
  - Grafana dashboard setup
  - Alert configuration
  - Troubleshooting guide for slow queries

## Business Rules to Preserve

1. **Response Time SLOs:** All endpoints must meet defined SLO targets
2. **Error Rate < 0.1%:** System must maintain 99.9% success rate
3. **No Degradation:** New system must be as fast or faster than legacy
4. **Resource Efficiency:** System must operate within resource limits
5. **Graceful Degradation:** System must return 503 under overload (not crash)
6. **Query Optimization:** No N+1 queries in production code
7. **Connection Pool Management:** Pool utilization must stay < 80%
8. **Memory Management:** JVM heap must stay < 70% under normal load
9. **Monitoring Mandatory:** All production deployments must have monitoring
10. **Performance Testing:** Load tests must pass before production deployment

## Testing Requirements

### Performance Test Suite

```java
@SpringBootTest
@AutoConfigureMetrics  // Enable Micrometer for tests
class PerformanceBaselineTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private MeterRegistry meterRegistry;

    @Test
    void patientListEndpoint_ShouldMeetPerformanceTarget() {
        // Warmup
        for (int i = 0; i < 10; i++) {
            restTemplate.getForEntity("/api/patients?page=0&size=20", String.class);
        }

        // Measure
        List<Long> durations = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            long start = System.currentTimeMillis();
            ResponseEntity<String> response = restTemplate.getForEntity("/api/patients?page=0&size=20", String.class);
            long duration = System.currentTimeMillis() - start;
            durations.add(duration);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        }

        // Calculate percentiles
        Collections.sort(durations);
        long p50 = durations.get(49);
        long p95 = durations.get(94);
        long p99 = durations.get(98);

        log.info("Patient List Performance: p50={}ms, p95={}ms, p99={}ms", p50, p95, p99);

        // Assert SLO compliance
        assertThat(p50).as("p50 response time").isLessThan(250);
        assertThat(p95).as("p95 response time").isLessThan(400);
        assertThat(p99).as("p99 response time").isLessThan(800);
    }

    @Test
    void drugSearchEndpoint_ShouldBeFast() {
        List<Long> durations = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            long start = System.currentTimeMillis();
            ResponseEntity<String> response = restTemplate.getForEntity("/api/drugs/search?query=Aspirin", String.class);
            long duration = System.currentTimeMillis() - start;
            durations.add(duration);
        }

        Collections.sort(durations);
        long p95 = durations.get(94);

        log.info("Drug Search Performance: p95={}ms", p95);

        assertThat(p95).as("p95 response time").isLessThan(150);
    }

    @Test
    void concurrentRequests_ShouldMaintainThroughput() throws InterruptedException {
        int totalRequests = 500;
        int concurrentThreads = 50;

        ExecutorService executor = Executors.newFixedThreadPool(concurrentThreads);
        CountDownLatch latch = new CountDownLatch(totalRequests);
        AtomicInteger successCount = new AtomicInteger(0);

        long startTime = System.currentTimeMillis();

        for (int i = 0; i < totalRequests; i++) {
            executor.submit(() -> {
                try {
                    ResponseEntity<String> response = restTemplate.getForEntity("/api/patients?page=0&size=20", String.class);
                    if (response.getStatusCode() == HttpStatus.OK) {
                        successCount.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(60, TimeUnit.SECONDS);
        executor.shutdown();

        long endTime = System.currentTimeMillis();
        long totalDuration = endTime - startTime;
        double requestsPerSecond = (totalRequests * 1000.0) / totalDuration;

        log.info("Throughput Test: {} requests in {}ms = {} req/s (success rate: {}%)",
                 totalRequests, totalDuration, requestsPerSecond,
                 (successCount.get() * 100.0 / totalRequests));

        assertThat(requestsPerSecond).as("Throughput").isGreaterThan(50.0);  // Min 50 req/s
        assertThat(successCount.get()).as("Success rate").isGreaterThan((int)(totalRequests * 0.99));  // > 99% success
    }

    @Test
    void hibernateStatistics_ShouldBeTracked() {
        // Clear statistics
        EntityManagerFactory emf = entityManagerFactory;
        SessionFactory sessionFactory = emf.unwrap(SessionFactory.class);
        Statistics stats = sessionFactory.getStatistics();
        stats.clear();

        // Execute operation
        restTemplate.getForEntity("/api/employees?page=0&size=20", String.class);

        // Check statistics
        long queryCount = stats.getQueryExecutionCount();
        long secondLevelCacheHits = stats.getSecondLevelCacheHitCount();

        log.info("Hibernate Statistics: queries={}, cacheHits={}", queryCount, secondLevelCacheHits);

        // Verify no excessive queries (N+1 check)
        assertThat(queryCount).as("Query count for employee list").isLessThan(5);  // Should be 1-2 queries max
    }
}
```

### Test Coverage Target
- Performance tests: 100% of critical endpoints
- Load tests: All user role workflows
- Stress tests: Validate graceful degradation

## Rollback Plan

### Scenario 1: Performance Targets Not Met

**If baselines do not meet SLO targets:**

1. Identify slowest endpoints from test results
2. Profile with JProfiler or YourKit
3. Optimize slow queries (add indexes, use @EntityGraph)
4. Re-run performance tests
5. If still not meeting targets, escalate to architecture review

### Scenario 2: Monitoring Overhead Too High

**If monitoring causes performance degradation:**

1. Disable detailed query logging in production
2. Reduce Hibernate statistics collection frequency
3. Sample metrics instead of recording all requests
4. Use conditional monitoring (enable for specific users)

### Scenario 3: Load Tests Fail

**If load tests show unacceptable performance:**

1. Analyze test results to identify bottlenecks
2. Check for N+1 queries, missing indexes, or connection pool exhaustion
3. Optimize identified issues
4. Re-run load tests
5. If issues persist, delay production deployment

## Definition of Done

- [ ] Performance SLOs defined for all endpoint categories
- [ ] Performance monitoring infrastructure configured (Prometheus, Micrometer)
- [ ] Performance interceptor implemented and active
- [ ] Repository performance aspect implemented
- [ ] Hibernate statistics monitoring enabled
- [ ] Database connection pool monitoring configured
- [ ] Slow query detection active (> 100ms threshold)
- [ ] JMeter load test plan created
- [ ] Gatling simulation created (optional)
- [ ] Baseline performance tests executed and passing
- [ ] Grafana dashboard created with key metrics
- [ ] Performance alerts configured (Prometheus Alertmanager)
- [ ] Performance test suite added to CI/CD pipeline
- [ ] Baseline vs legacy comparison documented
- [ ] Performance budget defined for future features
- [ ] Performance monitoring documentation complete
- [ ] Code reviewed and approved
- [ ] Stakeholder demo completed (show Grafana dashboard)
- [ ] Load test results reviewed and approved
- [ ] Production monitoring validated
