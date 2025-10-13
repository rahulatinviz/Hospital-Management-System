# HMS-PERF-002-EXT: N+1 Query Detection & Resolution

## Story Information

- **Story ID:** HMS-PERF-002-EXT
- **Title:** Identify and Resolve N+1 Query Performance Issues Across All Entity Relationships
- **Module:** Performance Monitoring - Query Optimization
- **Phase:** 10 (Performance Monitoring)
- **Priority:** HIGH
- **Estimated Effort:** 6 hours
- **Dependencies:** HMS-REP-001+ (All Repository Layers), HMS-PERF-001-EXT (Performance Baseline)
- **Risk Level:** HIGH - Major Performance Bottleneck

## Description

As a performance engineer, I want to identify all N+1 query issues inherited from the legacy system's eager fetching strategy and resolve them using @EntityGraph, JOIN FETCH, and DTO projections, so that list operations complete in < 500ms instead of 2-5 seconds and database load is reduced by 80-90%.

## Problem Statement

### What is an N+1 Query Problem?

**Scenario:** Fetching a list of 20 employees with their qualifications.

**BAD (N+1 queries):**
```
Query 1: SELECT * FROM Employee LIMIT 20;           -- Fetch 20 employees
Query 2: SELECT * FROM Qualification WHERE employee_id = 1;  -- Employee 1's qualifications
Query 3: SELECT * FROM Qualification WHERE employee_id = 2;  -- Employee 2's qualifications
...
Query 21: SELECT * FROM Qualification WHERE employee_id = 20; -- Employee 20's qualifications

Total: 21 queries (1 + N where N = 20)
```

**GOOD (2 queries with JOIN FETCH or @EntityGraph):**
```
Query 1: SELECT e.*, q.* FROM Employee e LEFT JOIN Qualification q ON e.id = q.employee_id LIMIT 20;
Query 2: SELECT e.*, w.* FROM Employee e LEFT JOIN WorkExperince w ON e.id = w.employee_id WHERE e.id IN (1,2,...,20);

Total: 2 queries (or 1 query if using single @EntityGraph)
```

**Impact:** 21 queries → 2 queries = **90% reduction in database calls!**

### Legacy System N+1 Query Issues Identified

#### Critical Issue 1: Employee Eager Fetching

```java
// Employee.java (lines 76-82) - EAGER FETCHING CAUSES N+1
@Entity
@Table(name = "Employee")
public class Employee {

    @OneToMany(fetch = FetchType.EAGER, targetEntity = WorkExperince.class, cascade = { CascadeType.ALL })
    @JoinColumn(name = "employee_id")
    private List<WorkExperince> workExperinces;  // N+1 QUERY #1

    @OneToMany(fetch = FetchType.EAGER, targetEntity = Qualification.class, cascade = { CascadeType.ALL })
    @JoinColumn(name = "employee_id")
    private List<Qualification> qualifications;  // N+1 QUERY #2
}
```

**Impact:** Fetching 100 employees results in:
- 1 query for employees
- 100 queries for work experiences
- 100 queries for qualifications
- **Total: 201 queries!**

#### Critical Issue 2: Patient Eager Fetching

```java
// Patient.java (lines 42-48) - EAGER FETCHING
@Entity
@Table(name = "Patients")
public class Patient {

    @OneToOne(fetch = FetchType.EAGER, targetEntity = BloodGroup.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "bloodGroup_id")
    private BloodGroup bloodGroup;  // N+1 QUERY #1

    @OneToOne(fetch = FetchType.EAGER, targetEntity = NextOfKin.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "nextOfKin_id")
    private NextOfKin nextOfKin;  // N+1 QUERY #2
}
```

**Impact:** Fetching 50 patients results in:
- 1 query for patients
- 50 queries for blood groups
- 50 queries for next of kin
- **Total: 101 queries!**

#### Critical Issue 3: Invoice Generation N+1

```java
// PharmatiestListener.java (lines 325-360) - ITERATING OVER COLLECTION
private Object[] initializeBeanArray(SelledDrug selledDrug) {
    List<SelledDrug> allSelledDrugForEmployee = pharmatiestDAO
        .getAllSelledDrugForPatient(selledDrug.getPatient().getPatientId());  // Query 1

    for (int i = 0; i < allSelledDrugForEmployee.size(); i++) {
        PatientDrugInvoice p = new PatientDrugInvoice();

        p.setAddress(allSelledDrugForEmployee.get(i).getPatient().getAddress());  // Lazy load: Query 2+i
        p.setBloodGroupName(allSelledDrugForEmployee.get(i).getPatient().getBloodGroup().getBloodGroupName());  // Lazy load: Query 2+N+i
        p.setDrugName(allSelledDrugForEmployee.get(i).getDrug().getName());  // Lazy load: Query 2+2N+i

        // ... more lazy loads ...
    }
}
```

**Impact:** Generating invoice for patient with 10 sold drugs:
- 1 query for sold drugs
- 10 queries for patients
- 10 queries for blood groups
- 10 queries for drugs
- **Total: 31 queries!**

**Legacy Code References:**
- Employee eager fetch: `src/main/java/com/hospital/models/Employee.java` (lines 76-82)
- Patient eager fetch: `src/main/java/com/hospital/models/Patient.java` (lines 42-48)
- Invoice generation N+1: `src/main/java/com/hospital/actions/PharmatiestListener.java` (lines 325-360)

## Target State (Optimized Queries)

### Solution 1: Change Eager to Lazy (Default)

```java
package com.hospital.domain;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "employee")
@Data
public class Employee extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "family_name", nullable = false)
    private String familyName;

    // LAZY BY DEFAULT (JPA spec: @OneToMany/@ManyToMany default to LAZY)
    @OneToMany(fetch = FetchType.LAZY, mappedBy = "employee", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WorkExperience> workExperiences = new ArrayList<>();

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "employee", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Qualification> qualifications = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)  // @ManyToOne default is EAGER, force LAZY
    @JoinColumn(name = "category_id")
    private Category category;
}
```

### Solution 2: @EntityGraph for Specific Queries

```java
package com.hospital.repository;

import com.hospital.domain.Employee;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    /**
     * Fetch employees with qualifications in single query using @EntityGraph.
     *
     * Uses LEFT JOIN to eagerly fetch qualifications collection.
     * Avoids N+1 query problem.
     *
     * Example: Fetching 100 employees with qualifications
     * WITHOUT @EntityGraph: 1 + 100 = 101 queries
     * WITH @EntityGraph: 1 query
     */
    @EntityGraph(attributePaths = {"qualifications"})
    Page<Employee> findAllWithQualifications(Pageable pageable);

    /**
     * Fetch employees with work experiences in single query.
     */
    @EntityGraph(attributePaths = {"workExperiences"})
    Page<Employee> findAllWithWorkExperiences(Pageable pageable);

    /**
     * Fetch employees with ALL associations (qualifications + work experiences + category).
     *
     * WARNING: This can cause cartesian product if employee has multiple qualifications
     * AND multiple work experiences. Use with caution or split into multiple queries.
     */
    @EntityGraph(attributePaths = {"qualifications", "workExperiences", "category"})
    Page<Employee> findAllWithAllAssociations(Pageable pageable);

    /**
     * Alternative: Use @Query with JOIN FETCH for more control.
     *
     * JOIN FETCH explicitly fetches associations in single query.
     * More verbose but gives more control over JOIN type.
     */
    @Query("SELECT DISTINCT e FROM Employee e " +
           "LEFT JOIN FETCH e.qualifications " +
           "WHERE e.deleted = false")
    List<Employee> findAllWithQualificationsUsingJoinFetch();

    /**
     * Find by ID with all associations (for detail view).
     */
    @EntityGraph(attributePaths = {"qualifications", "workExperiences", "category"})
    Optional<Employee> findByIdWithAssociations(Long id);
}
```

### Solution 3: DTO Projections for Read-Only List Views

```java
package com.hospital.dto;

import lombok.Data;

/**
 * Lightweight DTO for employee list view.
 *
 * Does NOT include qualifications or work experiences (reduces query size).
 * Use @EntityGraph or detail endpoint if associations are needed.
 *
 * Benefits:
 * - Smaller query result set (fewer columns)
 * - No lazy loading issues (no proxies)
 * - Better performance for list views
 */
@Data
public class EmployeeListDTO {
    private Long id;
    private String firstName;
    private String familyName;
    private String email;
    private String phone;
    private String type;  // Admin, Doctor, Nurse, etc.
    private String categoryName;  // From category.name

    // Constructor for JPQL projection
    public EmployeeListDTO(Long id, String firstName, String familyName,
                          String email, String phone, String type, String categoryName) {
        this.id = id;
        this.firstName = firstName;
        this.familyName = familyName;
        this.email = email;
        this.phone = phone;
        this.type = type;
        this.categoryName = categoryName;
    }
}
```

```java
package com.hospital.repository;

import com.hospital.dto.EmployeeListDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    /**
     * DTO projection for employee list (no associations fetched).
     *
     * Selects only needed columns, no lazy loading.
     * Fastest option for list views where associations are not needed.
     *
     * Example: Fetching 100 employees
     * WITHOUT DTO: 1 query (100 rows × 20 columns) = 2000 cells
     * WITH DTO: 1 query (100 rows × 7 columns) = 700 cells (65% reduction!)
     */
    @Query("SELECT NEW com.hospital.dto.EmployeeListDTO(" +
           "e.id, e.firstName, e.familyName, e.email, e.phone, e.type, c.name) " +
           "FROM Employee e " +
           "LEFT JOIN e.category c " +
           "WHERE e.deleted = false")
    Page<EmployeeListDTO> findAllAsDTO(Pageable pageable);
}
```

### Solution 4: Batch Fetching for Unavoidable Collections

```java
package com.hospital.domain;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "employee")
@Data
public class Employee extends BaseEntity {

    // ... other fields ...

    /**
     * Batch fetching: Hibernate fetches multiple collections in single query.
     *
     * Example: Fetching 100 employees' qualifications
     * WITHOUT @BatchSize: 100 queries (N+1)
     * WITH @BatchSize(25): 4 queries (100/25 = 4 batches)
     *
     * Useful when @EntityGraph cannot be used (e.g., polymorphic queries).
     */
    @OneToMany(fetch = FetchType.LAZY, mappedBy = "employee")
    @BatchSize(size = 25)
    private List<Qualification> qualifications = new ArrayList<>();

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "employee")
    @BatchSize(size = 25)
    private List<WorkExperience> workExperiences = new ArrayList<>();
}
```

### Solution 5: p6spy for Query Analysis

```yaml
# application.yml - Enable p6spy for query counting

spring:
  datasource:
    driver-class-name: com.p6spy.engine.spy.P6SpyDriver
    url: jdbc:p6spy:mysql://localhost:3306/hospital_db

# spy.properties - p6spy configuration
modulelist=com.p6spy.engine.spy.P6SpyFactory,com.p6spy.engine.logging.P6LogFactory
logMessageFormat=com.p6spy.engine.spy.appender.MultiLineFormat
appender=com.p6spy.engine.spy.appender.Slf4JLogger
logfile=spy.log
dateformat=yyyy-MM-dd HH:mm:ss.SSS
excludecategories=info,debug,result,resultset,batch
filter=true
```

```java
package com.hospital.performance;

import com.p6spy.engine.spy.appender.MessageFormattingStrategy;
import lombok.extern.slf4j.Slf4j;

/**
 * Custom p6spy message formatter with query count tracking.
 */
@Slf4j
public class QueryCountingMessageFormatter implements MessageFormattingStrategy {

    private static final ThreadLocal<Integer> queryCount = ThreadLocal.withInitial(() -> 0);

    @Override
    public String formatMessage(int connectionId, String now, long elapsed,
                                String category, String prepared, String sql, String url) {
        queryCount.set(queryCount.get() + 1);

        // Log slow queries (> 100ms)
        if (elapsed > 100) {
            log.warn("Slow query detected: {}ms - {}", elapsed, sql);
        }

        return String.format("[Query #%d] Time: %dms | SQL: %s", queryCount.get(), elapsed, sql);
    }

    public static void resetQueryCount() {
        queryCount.set(0);
    }

    public static int getQueryCount() {
        return queryCount.get();
    }
}
```

## Identified N+1 Query Scenarios

### 1. Employee List with Qualifications

**Endpoint:** `GET /api/employees?page=0&size=20`

**Problem:** Employee entity has `@OneToMany(fetch = EAGER)` on qualifications

**Before:**
- 1 query: SELECT employees (20 rows)
- 20 queries: SELECT qualifications WHERE employee_id = ?
- **Total: 21 queries**

**Solution:**
```java
@EntityGraph(attributePaths = {"qualifications", "category"})
Page<Employee> findAllWithQualifications(Pageable pageable);
```

**After:**
- 1 query: SELECT e.*, q.*, c.* FROM Employee e LEFT JOIN Qualification q LEFT JOIN Category c
- **Total: 1 query (95% reduction!)**

### 2. Employee List with Work Experiences

**Endpoint:** `GET /api/employees?page=0&size=20`

**Problem:** Employee entity has `@OneToMany(fetch = EAGER)` on workExperiences

**Before:**
- 1 query: SELECT employees (20 rows)
- 20 queries: SELECT workExperiences WHERE employee_id = ?
- **Total: 21 queries**

**Solution:**
```java
@EntityGraph(attributePaths = {"workExperiences"})
Page<Employee> findAllWithWorkExperiences(Pageable pageable);
```

**After:**
- 1 query: SELECT e.*, w.* FROM Employee e LEFT JOIN WorkExperience w
- **Total: 1 query (95% reduction!)**

### 3. Patient List with Medical Records

**Endpoint:** `GET /api/patients?page=0&size=20`

**Problem:** Patient entity has `@OneToOne(fetch = EAGER)` on bloodGroup and nextOfKin

**Before:**
- 1 query: SELECT patients (20 rows)
- 20 queries: SELECT bloodGroup WHERE id = ?
- 20 queries: SELECT nextOfKin WHERE id = ?
- **Total: 41 queries**

**Solution:**
```java
@EntityGraph(attributePaths = {"bloodGroup", "nextOfKin"})
Page<Patient> findAllWithMedicalRecords(Pageable pageable);
```

**After:**
- 1 query: SELECT p.*, b.*, n.* FROM Patient p LEFT JOIN BloodGroup b LEFT JOIN NextOfKin n
- **Total: 1 query (98% reduction!)**

### 4. Drug Invoice Generation

**Endpoint:** `POST /api/invoices/generate/{patientId}`

**Problem:** Iterating over sold drugs and accessing drug.name, patient.address, etc.

**Before:**
- 1 query: SELECT soldDrugs WHERE patient_id = ?
- N queries: SELECT drug WHERE id = ?
- N queries: SELECT patient WHERE id = ?
- **Total: 1 + 2N queries**

**Solution:**
```java
@Query("SELECT sd FROM SoldDrug sd " +
       "JOIN FETCH sd.drug " +
       "JOIN FETCH sd.patient " +
       "JOIN FETCH sd.patient.bloodGroup " +
       "WHERE sd.patient.id = :patientId AND sd.invoiced = false")
List<SoldDrug> findByPatientIdWithAssociations(@Param("patientId") Long patientId);
```

**After:**
- 1 query: SELECT sd.*, d.*, p.*, b.* FROM SoldDrug sd JOIN Drug d JOIN Patient p JOIN BloodGroup b
- **Total: 1 query (94% reduction for 10 sold drugs!)**

### 5. Room Availability with Bookings

**Endpoint:** `GET /api/rooms/availability`

**Problem:** Fetching rooms and checking booking count for each

**Before:**
- 1 query: SELECT rooms
- N queries: SELECT COUNT(*) FROM BookBed WHERE room_id = ?
- **Total: 1 + N queries**

**Solution:**
```java
@Query("SELECT r, COUNT(b) FROM Room r " +
       "LEFT JOIN BookBed b ON b.room.id = r.id AND b.deleted = false " +
       "GROUP BY r.id")
List<Object[]> findAllWithBookingCounts();
```

**After:**
- 1 query: Single query with GROUP BY
- **Total: 1 query (95% reduction!)**

## Acceptance Criteria

### 1. Employee List Query Count Reduced

**GIVEN** the employee list endpoint is called
**WHEN** 20 employees are fetched with qualifications
**THEN** the total query count should be <= 2
**AND** p6spy log should show JOIN FETCH in SQL
**AND** response time should be < 200ms

### 2. Patient List Query Count Reduced

**GIVEN** the patient list endpoint is called
**WHEN** 20 patients are fetched with blood group and next of kin
**THEN** the total query count should be <= 1
**AND** @EntityGraph should be used
**AND** response time should be < 250ms

### 3. Invoice Generation Query Count Reduced

**GIVEN** invoice is generated for patient with 10 sold drugs
**WHEN** the invoice endpoint is called
**THEN** the total query count should be <= 1
**AND** JOIN FETCH should fetch all associations in single query
**AND** response time should be < 1s

### 4. Room Availability Query Count Reduced

**GIVEN** room availability is checked
**WHEN** 10 rooms are fetched
**THEN** the total query count should be = 1
**AND** GROUP BY should be used to aggregate booking counts
**AND** response time should be < 150ms

### 5. Query Count Logged for All Tests

**GIVEN** p6spy is configured
**WHEN** any integration test runs
**THEN** query count should be logged for each test method
**AND** tests with > 10 queries should fail
**AND** query count should be visible in test output

### 6. DTO Projections Used for List Views

**GIVEN** employee list endpoint is called
**WHEN** full entities are not needed
**THEN** DTO projection should be used
**AND** query should select only needed columns
**AND** no lazy loading proxies should exist in response

### 7. @EntityGraph Documented

**GIVEN** repository methods use @EntityGraph
**WHEN** developer reviews code
**THEN** JavaDoc should explain what associations are fetched
**AND** JavaDoc should explain performance impact
**AND** examples should be provided

### 8. Batch Size Configured

**GIVEN** batch fetching is used
**WHEN** collections are loaded
**THEN** @BatchSize annotation should be present
**AND** batch size should be 25 (reasonable default)
**AND** batch queries should be visible in p6spy logs

### 9. Cartesian Product Avoided

**GIVEN** @EntityGraph fetches multiple collections
**WHEN** employee has 5 qualifications and 3 work experiences
**THEN** result set should not have 15 rows (cartesian product)
**AND** query should use separate queries or subselect fetch
**AND** performance should not degrade

### 10. Lazy Loading Exceptions Prevented

**GIVEN** entity has lazy associations
**WHEN** associations are accessed outside transaction
**THEN** LazyInitializationException should NOT occur
**AND** @Transactional or @EntityGraph should be used
**AND** error message should be helpful if exception occurs

### 11. Performance Improvement Measured

**GIVEN** N+1 queries are fixed
**WHEN** performance tests are run
**THEN** query count should be reduced by 80-95%
**AND** response time should be reduced by 50-80%
**AND** database load should be significantly reduced

### 12. Slow Query Alerts Reduced

**GIVEN** slow query threshold is 100ms
**WHEN** N+1 queries are fixed
**THEN** slow query alert count should decrease by 90%
**AND** most queries should complete in < 50ms

### 13. Documentation Complete

**GIVEN** N+1 query fixes are implemented
**WHEN** documentation is reviewed
**THEN** documentation should include:
  - Before/after query counts for each scenario
  - @EntityGraph usage guide
  - JOIN FETCH vs @EntityGraph comparison
  - DTO projection usage guide
  - Batch fetching guide
  - Cartesian product warning

### 14. CI/CD Query Count Validation

**GIVEN** integration tests are run in CI/CD
**WHEN** tests execute
**THEN** pipeline should fail if query count > threshold
**AND** threshold should be configurable per test
**AND** failure message should show actual vs expected query count

### 15. Grafana Dashboard Shows Improvement

**GIVEN** Grafana dashboard tracks query metrics
**WHEN** N+1 fixes are deployed
**THEN** dashboard should show:
  - Reduced query count per request
  - Improved response times
  - Reduced database load
**AND** before/after comparison should be visible

## Business Rules to Preserve

1. **Data Completeness:** All associations must be fetched when needed
2. **No Lazy Loading Exceptions:** @Transactional or @EntityGraph must be used
3. **Performance Target:** List endpoints must complete in < 500ms
4. **Query Count Limit:** List endpoints should execute <= 5 queries
5. **Database Load:** Reduce database query count by 80%
6. **Response Time:** Improve list endpoint response time by 50%
7. **Memory Efficiency:** DTO projections should be used for list views
8. **Cartesian Product Avoidance:** Multiple @OneToMany collections should be handled carefully
9. **Backward Compatibility:** API responses should remain unchanged
10. **Monitoring:** Query count should be tracked in metrics

## Technical Implementation

### Step 1: Change All @OneToMany to LAZY (30 minutes)

- Update Employee entity: `@OneToMany(fetch = FetchType.LAZY)`
- Update Patient entity: `@OneToOne(fetch = FetchType.LAZY)` (only where needed)
- Update all other entities with eager fetching
- Run tests to identify LazyInitializationExceptions
- Fix exceptions with @Transactional or @EntityGraph

### Step 2: Add @EntityGraph to Repository Methods (1.5 hours)

- Add `findAllWithQualifications` to EmployeeRepository
- Add `findAllWithWorkExperiences` to EmployeeRepository
- Add `findAllWithMedicalRecords` to PatientRepository
- Add `findByPatientIdWithAssociations` to SoldDrugRepository
- Add JavaDoc documentation for each @EntityGraph method

### Step 3: Add DTO Projections for List Views (1 hour)

- Create EmployeeListDTO
- Create PatientListDTO
- Create DrugListDTO
- Add `findAllAsDTO` methods to repositories
- Update service layer to use DTOs for list endpoints

### Step 4: Add JOIN FETCH Queries (1 hour)

- Add JOIN FETCH for invoice generation
- Add JOIN FETCH for room availability with bookings
- Add JOIN FETCH for dashboard aggregate queries

### Step 5: Configure p6spy for Query Counting (30 minutes)

- Add p6spy dependency to pom.xml
- Configure spy.properties
- Create QueryCountingMessageFormatter
- Add query count assertions to integration tests

### Step 6: Add Query Count Tests (1 hour)

- Create QueryCountTest base class
- Add test for employee list (assert <= 2 queries)
- Add test for patient list (assert <= 1 query)
- Add test for invoice generation (assert <= 1 query)
- Add test for room availability (assert = 1 query)

### Step 7: Update Service Layer (30 minutes)

- Update EmployeeService to use @EntityGraph methods
- Update PatientService to use @EntityGraph methods
- Update PharmacyService to use JOIN FETCH for invoice
- Add @Transactional where needed

### Step 8: Performance Validation (30 minutes)

- Run performance tests before fixes (record baseline)
- Run performance tests after fixes (record improvement)
- Document query count reduction (e.g., 201 → 1 = 99.5%)
- Document response time improvement (e.g., 2s → 200ms = 90%)

## Testing Requirements

### Query Count Tests

```java
@SpringBootTest
@Transactional
class QueryCountTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void setUp() {
        QueryCountingMessageFormatter.resetQueryCount();
    }

    @Test
    void employeeListWithQualifications_ShouldExecuteOneQuery() {
        // Arrange: Clear persistence context
        entityManager.clear();

        // Act: Fetch employees with qualifications
        QueryCountingMessageFormatter.resetQueryCount();
        Page<Employee> employees = employeeRepository.findAllWithQualifications(
            PageRequest.of(0, 20)
        );

        // Force lazy loading (if any)
        employees.forEach(emp -> emp.getQualifications().size());

        int queryCount = QueryCountingMessageFormatter.getQueryCount();

        // Assert: Should be 1 query (or 2 max with separate qualifications query)
        assertThat(queryCount).as("Query count for employee list with qualifications")
                              .isLessThanOrEqualTo(2);
    }

    @Test
    void employeeListWithDTO_ShouldExecuteOneQueryWithFewerColumns() {
        // Arrange
        entityManager.clear();

        // Act
        QueryCountingMessageFormatter.resetQueryCount();
        Page<EmployeeListDTO> employees = employeeRepository.findAllAsDTO(
            PageRequest.of(0, 20)
        );

        int queryCount = QueryCountingMessageFormatter.getQueryCount();

        // Assert: Should be exactly 1 query
        assertThat(queryCount).as("Query count for employee DTO list").isEqualTo(1);

        // Assert: No lazy proxies in DTO
        employees.forEach(dto -> {
            assertThat(dto.getId()).isNotNull();
            assertThat(dto.getFirstName()).isNotNull();
            // All fields should be eagerly loaded (no proxies)
        });
    }

    @Test
    void patientListWithAssociations_ShouldExecuteOneQuery() {
        // Arrange
        entityManager.clear();

        // Act
        QueryCountingMessageFormatter.resetQueryCount();
        Page<Patient> patients = patientRepository.findAllWithMedicalRecords(
            PageRequest.of(0, 20)
        );

        // Force lazy loading
        patients.forEach(patient -> {
            patient.getBloodGroup().getBloodGroupName();
            patient.getNextOfKin().getFullName();
        });

        int queryCount = QueryCountingMessageFormatter.getQueryCount();

        // Assert: Should be 1 query (all associations fetched via @EntityGraph)
        assertThat(queryCount).as("Query count for patient list with associations").isEqualTo(1);
    }

    @Test
    void invoiceGeneration_ShouldExecuteOneQuery() {
        // Arrange
        Long patientId = 1L;
        entityManager.clear();

        // Act
        QueryCountingMessageFormatter.resetQueryCount();
        List<SoldDrug> soldDrugs = soldDrugRepository.findByPatientIdWithAssociations(patientId);

        // Access associations (force lazy loading if any)
        soldDrugs.forEach(sd -> {
            sd.getDrug().getName();
            sd.getPatient().getName();
            sd.getPatient().getBloodGroup().getBloodGroupName();
        });

        int queryCount = QueryCountingMessageFormatter.getQueryCount();

        // Assert: Should be 1 query (JOIN FETCH)
        assertThat(queryCount).as("Query count for invoice generation").isEqualTo(1);
    }

    @Test
    void roomAvailabilityWithBookings_ShouldExecuteOneQuery() {
        // Arrange
        entityManager.clear();

        // Act
        QueryCountingMessageFormatter.resetQueryCount();
        List<Object[]> roomsWithCounts = roomRepository.findAllWithBookingCounts();

        int queryCount = QueryCountingMessageFormatter.getQueryCount();

        // Assert: Should be 1 query (GROUP BY)
        assertThat(queryCount).as("Query count for room availability").isEqualTo(1);
    }
}
```

### Performance Comparison Tests

```java
@SpringBootTest
class PerformanceComparisonTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Test
    void comparePerformance_EntityGraphVsEagerFetch() {
        // Test 1: Without @EntityGraph (simulating eager fetch)
        long start1 = System.currentTimeMillis();
        List<Employee> employeesEager = employeeRepository.findAll(PageRequest.of(0, 100)).getContent();
        employeesEager.forEach(e -> {
            e.getQualifications().size();  // Force lazy load
            e.getWorkExperiences().size();  // Force lazy load
        });
        long duration1 = System.currentTimeMillis() - start1;

        // Test 2: With @EntityGraph
        long start2 = System.currentTimeMillis();
        List<Employee> employeesOptimized = employeeRepository.findAllWithAllAssociations(
            PageRequest.of(0, 100)
        ).getContent();
        employeesOptimized.forEach(e -> {
            e.getQualifications().size();
            e.getWorkExperiences().size();
        });
        long duration2 = System.currentTimeMillis() - start2;

        log.info("Performance Comparison:");
        log.info("  Without @EntityGraph: {}ms", duration1);
        log.info("  With @EntityGraph: {}ms", duration2);
        log.info("  Improvement: {}%", ((duration1 - duration2) * 100.0 / duration1));

        // Assert: @EntityGraph should be at least 50% faster
        assertThat(duration2).as("@EntityGraph should be faster").isLessThan(duration1 * 0.5);
    }
}
```

### Test Coverage Target
- Unit tests: 100% of @EntityGraph methods
- Integration tests: 100% of query count validation
- Performance tests: Before/after comparison for all optimized endpoints

## Rollback Plan

### Scenario 1: Cartesian Product Issues

**If @EntityGraph causes cartesian products:**

1. Identify affected queries (multiple @OneToMany collections)
2. Split into separate @EntityGraph queries:
   - `findAllWithQualifications` (separate method)
   - `findAllWithWorkExperiences` (separate method)
3. Or use @BatchSize as fallback:
   ```java
   @OneToMany(fetch = FetchType.LAZY)
   @BatchSize(size = 25)
   private List<Qualification> qualifications;
   ```

### Scenario 2: LazyInitializationException

**If lazy loading exceptions occur:**

1. Identify where exception occurs (outside @Transactional boundary)
2. Add @Transactional to service method
3. Or use @EntityGraph to eagerly fetch needed associations
4. Or use DTO projection to avoid lazy proxies

### Scenario 3: Performance Regression

**If @EntityGraph causes performance issues:**

1. Analyze query execution plan (EXPLAIN)
2. Check for missing indexes on foreign keys
3. Consider using DTO projection instead
4. Profile with JProfiler to identify bottleneck

## Definition of Done

- [ ] All @OneToMany relationships changed to LAZY
- [ ] @EntityGraph added to all repository list methods
- [ ] DTO projections created for list views
- [ ] JOIN FETCH queries added for invoice generation
- [ ] p6spy configured for query counting
- [ ] QueryCountingMessageFormatter implemented
- [ ] Query count tests written and passing (5 tests)
- [ ] Performance comparison tests written and passing (1 test)
- [ ] Employee list query count reduced to <= 2
- [ ] Patient list query count reduced to <= 1
- [ ] Invoice generation query count reduced to = 1
- [ ] Room availability query count reduced to = 1
- [ ] Response times improved by 50-80%
- [ ] @EntityGraph usage documented
- [ ] JOIN FETCH vs @EntityGraph comparison documented
- [ ] DTO projection usage guide documented
- [ ] Cartesian product warning documented
- [ ] Code reviewed and approved
- [ ] Stakeholder demo completed (show query reduction)
- [ ] Grafana dashboard updated with query metrics
- [ ] CI/CD query count validation enabled
