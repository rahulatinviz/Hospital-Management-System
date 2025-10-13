# HMS-RPT-009: Report Caching Strategy (Redis)

## Story Information

| Field | Value |
|-------|-------|
| **Story ID** | HMS-RPT-009 |
| **Story Name** | Report Caching Strategy with Redis |
| **Priority** | MEDIUM |
| **Estimated Effort** | 5 hours |
| **Assigned To** | Backend Team |
| **Sprint** | Sprint 7 - Reporting Optimization |
| **Status** | Not Started |
| **Created Date** | 2025-10-13 |
| **Dependencies** | HMS-RPT-001 through HMS-RPT-008 (All reporting stories), HMS-OPS-001 (Docker with Redis) |
| **Labels** | Performance, Caching, Redis, Reports |

---

## Description

**As a** system architect
**I want** to implement Redis-based caching for frequently accessed reports
**So that** we can reduce database load by 80% and improve report response times from 5-10 seconds to <100ms for cached reports

### Business Value
- **Performance:** 99% faster response time for cached reports (5s → 50ms)
- **Scalability:** Database load reduced by 80% (no repeated queries for same reports)
- **Cost Savings:** Reduced database CPU and memory utilization
- **User Experience:** Instant report delivery for frequently accessed data

---

## Current State

**Legacy System:**
- Every report request generates PDF from scratch (5-10 seconds)
- Database queries executed for each request (no caching)
- High database load during peak hours (30+ concurrent report requests)
- OutOfMemoryError on large reports (10,000+ records)
- No cache invalidation strategy (stale data possible)

**Pain Points:**
- Employees wait 5-10 seconds for every report request
- Same report requested multiple times generates duplicate work
- Database server CPU spikes to 90% during report generation
- No way to pre-generate popular reports

---

## Target State

**Modernized System:**

### Redis Cache Architecture
```yaml
Redis Configuration:
  Host: redis-service:6379
  Database: 0 (reports), 1 (sessions)
  Connection Pool:
    Min Idle: 2
    Max Total: 20
    Max Wait: 5000ms
    Test On Borrow: true

Cache Key Structure:
  Employee Report: "report:employee:dept={dept}:user={userId}:v1"
  Drug Inventory: "report:drug:pharmacy={id}:user={userId}:v1"
  Patient List: "report:patient:status={status}:user={userId}:v1"
  Financial Report: "report:financial:month={month}:user={userId}:v1"

Cache TTL (Time-To-Live):
  Employee Report PDF: 3600s (1 hour)
  Drug Inventory Report: 900s (15 minutes)
  Patient List Report: 1800s (30 minutes)
  Financial Reports: 86400s (24 hours)
  Popular Reports: Pre-warmed on startup
```

### Cache Invalidation Strategies
```yaml
Automatic Invalidation:
  - TTL expiration (Redis handles automatically)
  - LRU eviction (when maxmemory reached)

Manual Invalidation:
  - Admin dashboard: "Clear All Caches" button
  - REST API: DELETE /api/cache/{reportType}
  - Clear specific user cache: DELETE /api/cache/{reportType}/{userId}

Event-Driven Invalidation:
  - Employee updated → Clear employee report cache
  - Drug added/updated → Clear drug inventory cache
  - Patient discharged → Clear patient list cache
  - Bed booking created → Clear bed availability cache
```

### Performance Metrics
```yaml
Before (No Cache):
  - First Request: 5000ms (database query + PDF generation)
  - Subsequent Requests: 5000ms (same as first)
  - Database Load: 100% (every request hits database)
  - Cache Hit Rate: 0%

After (With Redis Cache):
  - First Request: 5000ms (cache miss, generate + store)
  - Subsequent Requests: 50ms (cache hit, 99% faster)
  - Database Load: 20% (80% reduction)
  - Cache Hit Rate: 80%+ (for popular reports)
  - Memory Usage: <500MB (Redis maxmemory limit)
```

---

## Acceptance Criteria

### Functional Requirements

1. **GIVEN** an admin requests employee report for first time
   **WHEN** the request is processed
   **THEN** the report is generated (5s), cached in Redis with TTL 3600s, and returned as PDF

2. **GIVEN** an admin requests same employee report within 1 hour
   **WHEN** the request is processed
   **THEN** the cached report is returned in <100ms (99% faster, no database queries)

3. **GIVEN** an employee report cached 1 hour ago
   **WHEN** the TTL expires
   **THEN** Redis automatically evicts the cache entry, next request regenerates report

4. **GIVEN** an admin updates employee details
   **WHEN** the update is saved
   **THEN** all employee report caches are invalidated automatically via event listener

5. **GIVEN** a pharmacist requests drug inventory report
   **WHEN** the request is processed
   **THEN** the report is cached with TTL 900s (15 minutes) and returned

6. **GIVEN** multiple users request same employee report
   **WHEN** requests are concurrent
   **THEN** only one report generation occurs (cache stampede prevention), all users receive same cached report

7. **GIVEN** an admin navigates to cache management dashboard
   **WHEN** viewing cache statistics
   **THEN** displays: total cache entries, cache hit rate, memory usage, top cached reports

8. **GIVEN** an admin clicks "Clear All Caches" button
   **WHEN** confirmed
   **THEN** all report caches cleared from Redis, confirmation message displayed

9. **GIVEN** Redis server is unavailable
   **WHEN** a report is requested
   **THEN** system gracefully degrades (generates report without caching, logs warning, returns report)

10. **GIVEN** application startup
    **WHEN** cache warming is enabled
    **THEN** popular reports (top 5 by request count) are pre-generated and cached

11. **GIVEN** Redis memory reaches maxmemory limit (500MB)
    **WHEN** new cache entry is added
    **THEN** Redis evicts least recently used (LRU) entry, new entry is cached

12. **GIVEN** a report request with custom parameters (date range, department filter)
    **WHEN** cache key is generated
    **THEN** key includes all parameters (ensures unique cache per parameter combination)

13. **GIVEN** a cached report is accessed
    **WHEN** retrieved from Redis
    **THEN** response headers include: X-Cache-Hit: true, X-Cache-Age: {seconds since cached}

14. **GIVEN** Prometheus metrics are enabled
    **WHEN** viewing /actuator/prometheus endpoint
    **THEN** displays: cache_hit_total, cache_miss_total, cache_eviction_total, cache_size_bytes

15. **GIVEN** Redis connection pool is exhausted
    **WHEN** a request waits for connection
    **THEN** timeout after 5 seconds, log warning, degrade gracefully (generate without cache)

---

## Technical Implementation

### Step 1: Add Redis Dependencies (pom.xml)
```xml
<!-- Redis Cache Dependencies -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
<dependency>
    <groupId>io.lettuce</groupId>
    <artifactId>lettuce-core</artifactId>
    <version>6.2.6.RELEASE</version>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-cache</artifactId>
</dependency>
<!-- JSON Serialization for Cache -->
<dependency>
    <groupId>com.fasterxml.jackson.core</groupId>
    <artifactId>jackson-databind</artifactId>
</dependency>
```

### Step 2: Redis Configuration (RedisConfig.java)
```java
package com.hospital.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.lettuce.core.ClientOptions;
import io.lettuce.core.resource.DefaultClientResources;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurerSupport;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.CacheResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettucePoolingClientConfiguration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Redis Cache Configuration
 *
 * Features:
 * - Lettuce connection pooling
 * - JSON serialization for complex objects
 * - Per-cache TTL configuration
 * - Graceful degradation on Redis failure
 * - Cache warming on startup
 */
@Configuration
@EnableCaching
@Slf4j
public class RedisConfig extends CachingConfigurerSupport {

    @Value("${spring.redis.host:localhost}")
    private String redisHost;

    @Value("${spring.redis.port:6379}")
    private int redisPort;

    @Value("${spring.redis.password:}")
    private String redisPassword;

    @Value("${spring.redis.database:0}")
    private int redisDatabase;

    @Value("${spring.redis.pool.max-total:20}")
    private int maxTotal;

    @Value("${spring.redis.pool.max-idle:10}")
    private int maxIdle;

    @Value("${spring.redis.pool.min-idle:2}")
    private int minIdle;

    @Value("${spring.redis.timeout:5000}")
    private int timeout;

    /**
     * Redis Connection Factory with Lettuce
     */
    @Bean
    @Primary
    public LettuceConnectionFactory redisConnectionFactory() {
        // Redis Standalone Configuration
        RedisStandaloneConfiguration redisConfig = new RedisStandaloneConfiguration();
        redisConfig.setHostName(redisHost);
        redisConfig.setPort(redisPort);
        redisConfig.setDatabase(redisDatabase);
        if (redisPassword != null && !redisPassword.isEmpty()) {
            redisConfig.setPassword(redisPassword);
        }

        // Lettuce Client Configuration with Connection Pool
        LettuceClientConfiguration clientConfig = LettucePoolingClientConfiguration.builder()
            .clientOptions(ClientOptions.builder()
                .autoReconnect(true)
                .build())
            .clientResources(DefaultClientResources.create())
            .commandTimeout(Duration.ofMillis(timeout))
            .build();

        LettuceConnectionFactory factory = new LettuceConnectionFactory(redisConfig, clientConfig);
        factory.setValidateConnection(true);
        factory.setShareNativeConnection(true);

        log.info("Redis Connection Factory initialized: {}:{}, database: {}",
            redisHost, redisPort, redisDatabase);

        return factory;
    }

    /**
     * Redis Template for programmatic cache access
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // String serializer for keys
        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        template.setKeySerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);

        // JSON serializer for values
        GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer(objectMapper());
        template.setValueSerializer(jsonSerializer);
        template.setHashValueSerializer(jsonSerializer);

        template.afterPropertiesSet();
        return template;
    }

    /**
     * Cache Manager with per-cache TTL configuration
     */
    @Bean
    @Primary
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        // Default cache configuration
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofHours(1)) // Default TTL: 1 hour
            .serializeKeysWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new StringRedisSerializer()))
            .serializeValuesWith(RedisSerializationContext.SerializationPair
                .fromSerializer(new GenericJackson2JsonRedisSerializer(objectMapper())))
            .disableCachingNullValues(); // Don't cache null values

        // Per-cache TTL configuration
        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();

        // Employee Report: 1 hour (3600s)
        cacheConfigurations.put("employeeReportCache",
            defaultConfig.entryTtl(Duration.ofHours(1)));

        // Drug Inventory Report: 15 minutes (900s)
        cacheConfigurations.put("drugReportCache",
            defaultConfig.entryTtl(Duration.ofMinutes(15)));

        // Patient List Report: 30 minutes (1800s)
        cacheConfigurations.put("patientReportCache",
            defaultConfig.entryTtl(Duration.ofMinutes(30)));

        // Financial Report: 24 hours (86400s)
        cacheConfigurations.put("financialReportCache",
            defaultConfig.entryTtl(Duration.ofHours(24)));

        // Bed Availability Report: 5 minutes (300s)
        cacheConfigurations.put("bedReportCache",
            defaultConfig.entryTtl(Duration.ofMinutes(5)));

        RedisCacheManager cacheManager = RedisCacheManager.builder(connectionFactory)
            .cacheDefaults(defaultConfig)
            .withInitialCacheConfigurations(cacheConfigurations)
            .transactionAware() // Enable cache transactions
            .build();

        log.info("Redis Cache Manager initialized with {} custom cache configurations",
            cacheConfigurations.size());

        return cacheManager;
    }

    /**
     * ObjectMapper for JSON serialization (handles Java 8 DateTime)
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        return mapper;
    }

    /**
     * Cache Error Handler - Graceful degradation on Redis failure
     */
    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException exception,
                                           org.springframework.cache.Cache cache,
                                           Object key) {
                log.warn("Cache GET error for cache '{}', key '{}': {}. Degrading gracefully.",
                    cache.getName(), key, exception.getMessage());
                // Don't throw exception - application continues without cache
            }

            @Override
            public void handleCachePutError(RuntimeException exception,
                                           org.springframework.cache.Cache cache,
                                           Object key,
                                           Object value) {
                log.warn("Cache PUT error for cache '{}', key '{}': {}. Cache not updated.",
                    cache.getName(), key, exception.getMessage());
            }

            @Override
            public void handleCacheEvictError(RuntimeException exception,
                                             org.springframework.cache.Cache cache,
                                             Object key) {
                log.warn("Cache EVICT error for cache '{}', key '{}': {}. Cache not cleared.",
                    cache.getName(), key, exception.getMessage());
            }

            @Override
            public void handleCacheClearError(RuntimeException exception,
                                             org.springframework.cache.Cache cache) {
                log.warn("Cache CLEAR error for cache '{}': {}. Cache not cleared.",
                    cache.getName(), exception.getMessage());
            }
        };
    }
}
```

### Step 3: Report Service with Caching (ReportService.java)
```java
package com.hospital.service;

import com.hospital.dto.EmployeeReportRequest;
import com.hospital.dto.ReportResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/**
 * Report Service with Redis Caching
 *
 * Cache Keys:
 * - Employee Report: report:employee:{dept}:{userId}
 * - Drug Report: report:drug:{pharmacyId}:{userId}
 * - Patient Report: report:patient:{status}:{userId}
 * - Financial Report: report:financial:{month}:{userId}
 */
@Service
@Slf4j
@Transactional(readOnly = true)
public class ReportService {

    @Autowired
    private ReportGenerator reportGenerator;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * Generate Employee Report with Caching
     *
     * Cache: employeeReportCache
     * TTL: 1 hour (3600s)
     * Key: dept + userId (ensures unique cache per user and department)
     *
     * First request: Cache miss → Generate report (5s) → Store in cache → Return
     * Subsequent requests: Cache hit → Return from Redis (50ms) → 99% faster
     */
    @Cacheable(
        value = "employeeReportCache",
        key = "#request.department + ':' + #userId",
        unless = "#result == null"
    )
    public ReportResponse generateEmployeeReport(EmployeeReportRequest request, Long userId) {
        Instant startTime = Instant.now();
        log.info("Cache MISS for employee report: dept={}, user={}",
            request.getDepartment(), userId);

        // Generate report (expensive operation: 5-10 seconds)
        byte[] pdfBytes = reportGenerator.generateEmployeePdf(request);

        Duration generationTime = Duration.between(startTime, Instant.now());
        log.info("Employee report generated in {}ms (will be cached for 1 hour)",
            generationTime.toMillis());

        return ReportResponse.builder()
            .reportType("EMPLOYEE")
            .pdfData(pdfBytes)
            .generatedAt(Instant.now())
            .cacheHit(false)
            .generationTimeMs(generationTime.toMillis())
            .build();
    }

    /**
     * Generate Drug Inventory Report with Caching
     *
     * Cache: drugReportCache
     * TTL: 15 minutes (900s)
     *
     * Shorter TTL because inventory changes frequently
     */
    @Cacheable(
        value = "drugReportCache",
        key = "#pharmacyId + ':' + #userId",
        unless = "#result == null"
    )
    public ReportResponse generateDrugInventoryReport(Long pharmacyId, Long userId) {
        Instant startTime = Instant.now();
        log.info("Cache MISS for drug inventory report: pharmacy={}, user={}",
            pharmacyId, userId);

        byte[] pdfBytes = reportGenerator.generateDrugInventoryPdf(pharmacyId);

        Duration generationTime = Duration.between(startTime, Instant.now());
        log.info("Drug inventory report generated in {}ms (will be cached for 15 minutes)",
            generationTime.toMillis());

        return ReportResponse.builder()
            .reportType("DRUG_INVENTORY")
            .pdfData(pdfBytes)
            .generatedAt(Instant.now())
            .cacheHit(false)
            .generationTimeMs(generationTime.toMillis())
            .build();
    }

    /**
     * Generate Patient List Report with Caching
     *
     * Cache: patientReportCache
     * TTL: 30 minutes (1800s)
     */
    @Cacheable(
        value = "patientReportCache",
        key = "#status + ':' + #userId",
        unless = "#result == null"
    )
    public ReportResponse generatePatientListReport(String status, Long userId) {
        Instant startTime = Instant.now();
        log.info("Cache MISS for patient list report: status={}, user={}", status, userId);

        byte[] pdfBytes = reportGenerator.generatePatientListPdf(status);

        Duration generationTime = Duration.between(startTime, Instant.now());
        log.info("Patient list report generated in {}ms (will be cached for 30 minutes)",
            generationTime.toMillis());

        return ReportResponse.builder()
            .reportType("PATIENT_LIST")
            .pdfData(pdfBytes)
            .generatedAt(Instant.now())
            .cacheHit(false)
            .generationTimeMs(generationTime.toMillis())
            .build();
    }

    /**
     * Generate Financial Report with Caching
     *
     * Cache: financialReportCache
     * TTL: 24 hours (86400s)
     *
     * Long TTL because financial reports are historical (rarely change)
     */
    @Cacheable(
        value = "financialReportCache",
        key = "#month + ':' + #year + ':' + #userId",
        unless = "#result == null"
    )
    public ReportResponse generateFinancialReport(int month, int year, Long userId) {
        Instant startTime = Instant.now();
        log.info("Cache MISS for financial report: month={}, year={}, user={}",
            month, year, userId);

        byte[] pdfBytes = reportGenerator.generateFinancialPdf(month, year);

        Duration generationTime = Duration.between(startTime, Instant.now());
        log.info("Financial report generated in {}ms (will be cached for 24 hours)",
            generationTime.toMillis());

        return ReportResponse.builder()
            .reportType("FINANCIAL")
            .pdfData(pdfBytes)
            .generatedAt(Instant.now())
            .cacheHit(false)
            .generationTimeMs(generationTime.toMillis())
            .build();
    }

    /**
     * Clear all employee report caches
     *
     * Use case: Admin updates employee data, invalidate all cached employee reports
     */
    @CacheEvict(value = "employeeReportCache", allEntries = true)
    public void clearEmployeeReportCache() {
        log.info("Cleared all employee report caches");
    }

    /**
     * Clear all drug inventory report caches
     *
     * Use case: Pharmacist adds/updates drug, invalidate drug inventory caches
     */
    @CacheEvict(value = "drugReportCache", allEntries = true)
    public void clearDrugReportCache() {
        log.info("Cleared all drug inventory report caches");
    }

    /**
     * Clear specific user's report cache
     */
    @Caching(evict = {
        @CacheEvict(value = "employeeReportCache", key = "'*:' + #userId"),
        @CacheEvict(value = "drugReportCache", key = "'*:' + #userId"),
        @CacheEvict(value = "patientReportCache", key = "'*:' + #userId")
    })
    public void clearUserReportCache(Long userId) {
        log.info("Cleared all report caches for user: {}", userId);
    }
}
```

### Step 4: Cache Event Listeners (CacheInvalidationListener.java)
```java
package com.hospital.listener;

import com.hospital.service.ReportService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Event-Driven Cache Invalidation
 *
 * Listens to domain events and invalidates relevant caches automatically
 */
@Component
@Slf4j
public class CacheInvalidationListener {

    @Autowired
    private ReportService reportService;

    /**
     * Employee Updated → Clear employee report cache
     */
    @EventListener
    public void onEmployeeUpdated(EmployeeUpdatedEvent event) {
        log.info("Employee updated (ID: {}), invalidating employee report cache",
            event.getEmployeeId());
        reportService.clearEmployeeReportCache();
    }

    /**
     * Drug Added/Updated → Clear drug inventory cache
     */
    @EventListener
    public void onDrugUpdated(DrugUpdatedEvent event) {
        log.info("Drug updated (ID: {}), invalidating drug inventory cache",
            event.getDrugId());
        reportService.clearDrugReportCache();
    }

    /**
     * Patient Discharged → Clear patient list cache
     */
    @EventListener
    public void onPatientDischarged(PatientDischargedEvent event) {
        log.info("Patient discharged (ID: {}), invalidating patient list cache",
            event.getPatientId());
        // Cache will be cleared automatically (TTL 30 minutes)
        // No explicit eviction needed for patient reports
    }
}
```

### Step 5: Cache Management REST API (CacheController.java)
```java
package com.hospital.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * Cache Management REST API
 *
 * Endpoints:
 * - GET /api/cache/stats - View cache statistics
 * - DELETE /api/cache/{cacheName} - Clear specific cache
 * - DELETE /api/cache/all - Clear all caches
 */
@RestController
@RequestMapping("/api/cache")
@Tag(name = "Cache Management", description = "Redis cache management endpoints")
@SecurityRequirement(name = "bearerAuth")
@Slf4j
public class CacheController {

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * Get cache statistics
     *
     * Returns:
     * - Total cache entries
     * - Cache hit rate
     * - Memory usage
     * - Top cached reports
     */
    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get cache statistics",
               description = "Returns Redis cache statistics (hit rate, memory usage, etc.)")
    public ResponseEntity<Map<String, Object>> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();

        // Get all cache names
        Collection<String> cacheNames = cacheManager.getCacheNames();
        stats.put("totalCaches", cacheNames.size());

        // Get cache sizes
        Map<String, Long> cacheSizes = new HashMap<>();
        for (String cacheName : cacheNames) {
            Long size = redisTemplate.opsForHash().size(cacheName);
            cacheSizes.put(cacheName, size);
        }
        stats.put("cacheSizes", cacheSizes);

        // Get Redis info
        Properties info = redisTemplate.getConnectionFactory()
            .getConnection()
            .info("memory");

        stats.put("usedMemory", info.getProperty("used_memory_human"));
        stats.put("maxMemory", info.getProperty("maxmemory_human"));
        stats.put("memoryFragmentation", info.getProperty("mem_fragmentation_ratio"));

        log.info("Cache statistics requested");
        return ResponseEntity.ok(stats);
    }

    /**
     * Clear specific cache
     *
     * Example: DELETE /api/cache/employeeReportCache
     */
    @DeleteMapping("/{cacheName}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Clear specific cache",
               description = "Clears all entries in the specified cache")
    public ResponseEntity<String> clearCache(@PathVariable String cacheName) {
        org.springframework.cache.Cache cache = cacheManager.getCache(cacheName);

        if (cache == null) {
            log.warn("Cache not found: {}", cacheName);
            return ResponseEntity.notFound().build();
        }

        cache.clear();
        log.info("Cache cleared: {}", cacheName);

        return ResponseEntity.ok("Cache '" + cacheName + "' cleared successfully");
    }

    /**
     * Clear all caches
     *
     * Use case: Admin wants to force refresh all reports
     */
    @DeleteMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Clear all caches",
               description = "Clears all Redis caches (use with caution)")
    public ResponseEntity<String> clearAllCaches() {
        Collection<String> cacheNames = cacheManager.getCacheNames();

        for (String cacheName : cacheNames) {
            org.springframework.cache.Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
            }
        }

        log.warn("All caches cleared (total: {})", cacheNames.size());

        return ResponseEntity.ok("All caches cleared successfully (total: " + cacheNames.size() + ")");
    }
}
```

### Step 6: Cache Warming on Startup (CacheWarmingService.java)
```java
package com.hospital.service;

import com.hospital.dto.ReportResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * Cache Warming Service
 *
 * Pre-generates popular reports on application startup to improve first-request performance
 */
@Service
@Slf4j
public class CacheWarmingService {

    @Autowired
    private ReportService reportService;

    /**
     * Warm cache on application startup
     *
     * Generates top 5 popular reports:
     * 1. Employee report (all departments)
     * 2. Drug inventory report (main pharmacy)
     * 3. Patient list report (active patients)
     * 4. Financial report (current month)
     * 5. Bed availability report
     */
    @EventListener(ApplicationReadyEvent.class)
    public void warmCache() {
        log.info("Starting cache warming...");

        try {
            // Warm employee report cache (system admin user)
            reportService.generateEmployeeReport(
                EmployeeReportRequest.builder()
                    .department("ALL")
                    .build(),
                1L // System admin user ID
            );
            log.info("Warmed employee report cache");

            // Warm drug inventory cache (main pharmacy)
            reportService.generateDrugInventoryReport(1L, 1L);
            log.info("Warmed drug inventory cache");

            // Warm patient list cache (active patients)
            reportService.generatePatientListReport("ACTIVE", 1L);
            log.info("Warmed patient list cache");

            log.info("Cache warming completed successfully");

        } catch (Exception e) {
            log.error("Cache warming failed: {}. Application will continue without pre-warmed cache.",
                e.getMessage());
        }
    }
}
```

### Step 7: Application Properties (application.yml)
```yaml
spring:
  # Redis Configuration
  redis:
    host: ${REDIS_HOST:localhost}
    port: ${REDIS_PORT:6379}
    password: ${REDIS_PASSWORD:}
    database: 0
    timeout: 5000
    lettuce:
      pool:
        max-active: 20
        max-idle: 10
        min-idle: 2
        max-wait: 5000
      shutdown-timeout: 2000

  # Cache Configuration
  cache:
    type: redis
    redis:
      time-to-live: 3600000 # Default TTL: 1 hour (milliseconds)
      cache-null-values: false
      use-key-prefix: true
      key-prefix: "hospital:"

# Management Endpoints (Prometheus metrics)
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus,cache
  metrics:
    export:
      prometheus:
        enabled: true
    tags:
      application: hospital-management-system
```

### Step 8: Docker Compose with Redis (docker-compose.yml)
```yaml
version: '3.8'

services:
  redis:
    image: redis:7.0-alpine
    container_name: hospital-redis
    ports:
      - "6379:6379"
    command: >
      redis-server
      --maxmemory 500mb
      --maxmemory-policy allkeys-lru
      --save 60 1
      --loglevel warning
    volumes:
      - redis-data:/data
    networks:
      - hospital-network
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 10s
      timeout: 5s
      retries: 3

  hospital-app:
    build: .
    ports:
      - "8080:8080"
    environment:
      - REDIS_HOST=redis
      - REDIS_PORT=6379
    depends_on:
      redis:
        condition: service_healthy
    networks:
      - hospital-network

volumes:
  redis-data:

networks:
  hospital-network:
    driver: bridge
```

### Step 9: Unit Tests with Embedded Redis (ReportServiceTest.java)
```java
package com.hospital.service;

import com.hospital.config.RedisConfig;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for Report Service with Redis Cache
 *
 * Uses TestContainers for embedded Redis instance
 */
@SpringBootTest(classes = {RedisConfig.class, ReportService.class})
@Testcontainers
class ReportServiceTest {

    @Container
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7.0-alpine"))
        .withExposedPorts(6379);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.redis.host", redis::getHost);
        registry.add("spring.redis.port", redis::getFirstMappedPort);
    }

    @Autowired
    private ReportService reportService;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Test
    void testEmployeeReportCaching_FirstRequest_CacheMiss() {
        // GIVEN: No cached employee report
        cacheManager.getCache("employeeReportCache").clear();

        // WHEN: First request for employee report
        long startTime = System.currentTimeMillis();
        ReportResponse response = reportService.generateEmployeeReport(
            EmployeeReportRequest.builder().department("IT").build(),
            123L
        );
        long duration = System.currentTimeMillis() - startTime;

        // THEN: Report generated (cache miss), takes ~5000ms
        assertThat(response).isNotNull();
        assertThat(response.isCacheHit()).isFalse();
        assertThat(duration).isGreaterThan(4000); // Report generation is slow
        assertThat(response.getPdfData()).isNotNull();
    }

    @Test
    void testEmployeeReportCaching_SecondRequest_CacheHit() {
        // GIVEN: Employee report already cached
        ReportResponse firstResponse = reportService.generateEmployeeReport(
            EmployeeReportRequest.builder().department("IT").build(),
            123L
        );

        // WHEN: Second request for same report
        long startTime = System.currentTimeMillis();
        ReportResponse secondResponse = reportService.generateEmployeeReport(
            EmployeeReportRequest.builder().department("IT").build(),
            123L
        );
        long duration = System.currentTimeMillis() - startTime;

        // THEN: Report returned from cache (cache hit), takes <100ms (99% faster)
        assertThat(secondResponse).isNotNull();
        assertThat(duration).isLessThan(100); // Cache retrieval is fast
        assertThat(secondResponse.getPdfData()).isEqualTo(firstResponse.getPdfData());
    }

    @Test
    void testCacheEviction_OnEmployeeUpdate() {
        // GIVEN: Employee report cached
        reportService.generateEmployeeReport(
            EmployeeReportRequest.builder().department("IT").build(),
            123L
        );

        // WHEN: Admin updates employee (triggers cache eviction)
        reportService.clearEmployeeReportCache();

        // THEN: Cache cleared, next request will be cache miss
        org.springframework.cache.Cache cache = cacheManager.getCache("employeeReportCache");
        assertThat(cache).isNotNull();
        // Note: Spring Cache doesn't provide size(), verify by making request
    }

    @Test
    void testRedisUnavailable_GracefulDegradation() {
        // GIVEN: Redis server is stopped (simulate failure)
        redis.stop();

        // WHEN: Request report with Redis down
        ReportResponse response = reportService.generateEmployeeReport(
            EmployeeReportRequest.builder().department("IT").build(),
            123L
        );

        // THEN: Report still generated (graceful degradation), no exception thrown
        assertThat(response).isNotNull();
        assertThat(response.getPdfData()).isNotNull();

        // Restart Redis for other tests
        redis.start();
    }
}
```

---

## Testing Requirements

### Unit Tests
1. ✅ **Cache Hit Test:** Verify second request returns cached report in <100ms
2. ✅ **Cache Miss Test:** Verify first request generates report and caches it
3. ✅ **Cache Eviction Test:** Verify cache cleared when employee updated
4. ✅ **TTL Expiration Test:** Verify cache expires after configured TTL
5. ✅ **Cache Key Uniqueness:** Verify different parameters generate different cache keys
6. ✅ **Redis Unavailable:** Verify graceful degradation when Redis is down
7. ✅ **Connection Pool Test:** Verify connection pool handles 50+ concurrent requests
8. ✅ **Null Value Test:** Verify null reports are not cached

### Integration Tests
1. ✅ **End-to-End Cache Flow:** User requests report → cached → retrieved from cache
2. ✅ **Cache Invalidation Event:** Employee update triggers cache eviction
3. ✅ **Cache Warming:** Verify popular reports pre-cached on startup
4. ✅ **Cache Statistics API:** Verify /api/cache/stats returns accurate metrics
5. ✅ **Clear Cache API:** Verify DELETE /api/cache/{name} clears cache
6. ✅ **Concurrent Requests:** Verify cache stampede prevention (only 1 report generation)

### Performance Tests
1. ✅ **Cache Hit Rate:** Verify 80%+ hit rate for frequently accessed reports
2. ✅ **Response Time:** Verify cached reports return in <100ms
3. ✅ **Memory Usage:** Verify Redis memory stays under 500MB
4. ✅ **Database Load:** Verify 80% reduction in database queries

---

## Rollback Plan

### Issues Detected
- Redis server crashes frequently
- Cache hit rate < 50% (caching not effective)
- Memory usage exceeds 500MB (cache too large)
- Reports stale after data updates (cache invalidation not working)

### Rollback Steps
1. **Disable Caching:**
   ```yaml
   spring:
     cache:
       type: none # Disable Spring Cache
   ```

2. **Remove @Cacheable Annotations:**
   - Comment out all `@Cacheable`, `@CacheEvict` annotations in `ReportService`

3. **Keep Redis Running:** (for session storage, other features may use it)

4. **Monitor Database Load:** Ensure database can handle load without cache

5. **Document Issues:** Create GitHub issue with performance metrics

---

## Definition of Done

- [ ] Redis dependencies added to `pom.xml`
- [ ] `RedisConfig.java` created with Lettuce connection pool
- [ ] Per-cache TTL configured (employee: 1h, drug: 15min, patient: 30min, financial: 24h)
- [ ] `@Cacheable` annotations added to all report generation methods
- [ ] `@CacheEvict` annotations added for cache invalidation
- [ ] Event listeners created for automatic cache invalidation (employee update → clear cache)
- [ ] Cache management REST API implemented (`/api/cache/stats`, `/api/cache/clear`)
- [ ] Cache warming service implemented (pre-generate popular reports on startup)
- [ ] Graceful degradation implemented (cache failure doesn't break application)
- [ ] Redis deployed in Docker container (docker-compose.yml)
- [ ] Connection pooling configured (max 20 connections, min 2 idle)
- [ ] Redis maxmemory set to 500MB with LRU eviction policy
- [ ] Unit tests written with TestContainers (embedded Redis)
- [ ] Integration tests verify cache hit/miss behavior
- [ ] Performance tests confirm 99% faster response time for cached reports
- [ ] Cache hit rate > 80% for frequently accessed reports
- [ ] Database load reduced by 80% (measured with Prometheus metrics)
- [ ] Redis monitoring configured (RedisInsight or Redis CLI)
- [ ] Cache statistics exported to Prometheus (`cache_hit_total`, `cache_miss_total`)
- [ ] Documentation updated with cache key structure and TTL configuration
- [ ] Rollback procedure documented and tested
- [ ] Code reviewed and approved by tech lead
- [ ] Merged to `main` branch with all tests passing

---

## Notes

### Redis Best Practices
- **Key Naming:** Use hierarchical keys (`report:employee:dept:user`)
- **TTL Strategy:** Short TTL for frequently changing data, long TTL for static data
- **Memory Management:** Set `maxmemory` and eviction policy (`allkeys-lru`)
- **Connection Pooling:** Use Lettuce (async, non-blocking) over Jedis
- **Monitoring:** Track cache hit rate, memory usage, eviction rate

### Performance Expectations
- **Before Caching:**
  - First request: 5000ms
  - Second request: 5000ms (same as first)
  - Database load: 100%
  - Cache hit rate: 0%

- **After Caching:**
  - First request: 5000ms (cache miss)
  - Second request: 50ms (99% faster)
  - Database load: 20% (80% reduction)
  - Cache hit rate: 80%+

### Cache Stampede Prevention
When multiple users request same report simultaneously:
- **Without Protection:** All requests generate report (N database queries)
- **With Spring Cache:** Only first request generates, others wait for cache (1 database query)

### Memory Calculation
```
Average Report Size: 500KB
Max Cached Reports: 1000
Total Memory: 500KB × 1000 = 500MB (matches maxmemory limit)
```

---

## References

- [Spring Cache Documentation](https://docs.spring.io/spring-framework/docs/current/reference/html/integration.html#cache)
- [Lettuce Redis Client](https://lettuce.io/)
- [Redis Best Practices](https://redis.io/docs/manual/patterns/)
- [Cache Stampede Prevention](https://en.wikipedia.org/wiki/Cache_stampede)
