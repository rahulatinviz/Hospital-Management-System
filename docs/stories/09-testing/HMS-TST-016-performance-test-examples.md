# HMS-TST-016: Performance Test Examples (Gatling)

## Story Information

| Field | Value |
|-------|-------|
| **Story ID** | HMS-TST-016 |
| **Story Name** | Performance Test Examples with Gatling |
| **Priority** | MEDIUM |
| **Estimated Effort** | 6 hours |
| **Assigned To** | Performance/QA Team |
| **Sprint** | Sprint 9 - Testing & Quality Assurance |
| **Status** | Not Started |
| **Created Date** | 2025-10-13 |
| **Dependencies** | HMS-TST-012 (Performance Testing Setup), HMS-PERF-001-EXT (Performance Baselines) |
| **Labels** | Testing, Performance, Load Testing, Gatling |

---

## Description

**As a** performance engineer
**I want** comprehensive performance test examples for key API endpoints
**So that** we can ensure the system meets performance targets (p95 < 200ms, 100 req/s throughput) and detect regressions before production

### Business Value
- **Scalability:** Verify system handles 100+ concurrent users
- **Performance:** Ensure API response times meet SLA (p95 < 200ms)
- **Reliability:** Identify breaking points before they impact users
- **Cost Optimization:** Right-size infrastructure based on actual load characteristics

---

## Current State

**Legacy System:**
- No performance testing (only manual testing)
- Unknown system capacity (how many users can it handle?)
- Performance issues discovered in production (slow queries during peak hours)
- No performance baselines (no way to detect regressions)
- No load testing before releases

**Pain Points:**
- **Production Incidents:** System crashes during peak hours (200+ users)
- **Slow Queries:** Patient search takes 15+ seconds during peak
- **Resource Waste:** Over-provisioned servers (running at 10% CPU)
- **No Metrics:** Don't know if new release made performance worse

---

## Target State

**Modernized System:**

### Performance Test Types
```yaml
1. Load Test (Sustained Load):
   Duration: 10 minutes
   Users: 100 concurrent
   Ramp-up: 0 → 100 over 2 minutes
   Goal: Verify system handles expected load
   Acceptance: p95 < 200ms, error rate < 0.1%

2. Stress Test (Breaking Point):
   Duration: 5 minutes
   Users: 0 → 500 (ramp-up over 5 minutes)
   Goal: Find maximum capacity before failure
   Acceptance: Identify breaking point (CPU 100%, response time >5s)

3. Spike Test (Traffic Burst):
   Duration: 3 minutes
   Users: 10 → 200 in 10 seconds → 10
   Goal: Verify system handles sudden traffic spikes
   Acceptance: System recovers gracefully (no crashes)

4. Soak Test (Memory Leaks):
   Duration: 2 hours
   Users: 50 concurrent (sustained)
   Goal: Detect memory leaks, resource exhaustion
   Acceptance: Memory usage stable (no upward trend)

5. Scalability Test (HPA Verification):
   Duration: 15 minutes
   Users: 0 → 300 (triggers HPA)
   Goal: Verify Kubernetes HPA scales pods correctly
   Acceptance: Pods scale 2 → 5 → 10, response time stable
```

### Endpoints Under Test
```yaml
Authentication:
  - POST /api/auth/login
  - POST /api/auth/logout
  - Target: p95 < 100ms, 200 req/s

Employee Management:
  - GET /api/employees (with pagination)
  - POST /api/employees
  - PUT /api/employees/{id}
  - DELETE /api/employees/{id}
  - Target: p95 < 200ms, 100 req/s

Patient Management:
  - GET /api/patients (with search)
  - POST /api/patients
  - GET /api/patients/{id}/medical-history
  - Target: p95 < 300ms (complex queries), 80 req/s

Pharmacy:
  - GET /api/drugs
  - POST /api/pharmacy/sales
  - GET /api/pharmacy/inventory
  - Target: p95 < 150ms, 120 req/s

Reporting (Expensive):
  - POST /api/reports/employees (PDF generation)
  - POST /api/reports/financial
  - Target: p95 < 5000ms, 10 req/s (async jobs)
```

### Performance Baselines (From HMS-PERF-001-EXT)
```yaml
API Endpoints:
  - Login: p50=50ms, p95=100ms, p99=200ms
  - List Employees: p50=80ms, p95=150ms, p99=300ms
  - Create Patient: p50=100ms, p95=200ms, p99=400ms
  - Search Drugs: p50=60ms, p95=120ms, p99=250ms

Database:
  - Query Time: p95 < 50ms
  - Connection Pool: < 80% utilization
  - Transaction Rate: 200 TPS

JVM:
  - Heap Usage: < 70% (8GB max)
  - GC Pause: < 100ms (p99)
  - CPU Usage: < 80%

Kubernetes:
  - Pod Count: 2 (idle) → 10 (peak)
  - HPA Trigger: CPU > 70%
  - Scale-up Time: < 2 minutes
```

---

## Acceptance Criteria

### Functional Requirements

1. **GIVEN** load test with 100 concurrent users
   **WHEN** executing for 10 minutes
   **THEN** p95 response time < 200ms, error rate < 0.1%, throughput > 100 req/s

2. **GIVEN** stress test ramping to 500 users
   **WHEN** executing for 5 minutes
   **THEN** system identifies breaking point (e.g., 450 users), reports CPU 100%, response time >5s

3. **GIVEN** spike test with sudden traffic burst (10 → 200 users in 10s)
   **WHEN** spike occurs
   **THEN** system handles spike without crashes, response time recovers to <200ms within 1 minute

4. **GIVEN** soak test with 50 users for 2 hours
   **WHEN** monitoring memory usage
   **THEN** JVM heap usage stable (no upward trend), no OutOfMemoryError

5. **GIVEN** scalability test triggering HPA
   **WHEN** load increases to 300 users
   **THEN** Kubernetes scales pods from 2 → 5 → 10, response time remains <200ms

6. **GIVEN** authentication endpoint test (POST /api/auth/login)
   **WHEN** 200 req/s for 5 minutes
   **THEN** p95 < 100ms, p99 < 200ms, error rate < 0.1%

7. **GIVEN** employee search test (GET /api/employees?search=John)
   **WHEN** 100 concurrent searches
   **THEN** p95 < 150ms, database query time < 50ms

8. **GIVEN** patient creation test (POST /api/patients)
   **WHEN** 50 req/s for 10 minutes
   **THEN** p95 < 200ms, all records persisted correctly (no data loss)

9. **GIVEN** report generation test (POST /api/reports/employees)
   **WHEN** 10 concurrent requests
   **THEN** p95 < 5000ms (5 seconds), PDF generated correctly (file size >10KB)

10. **GIVEN** database connection pool test
    **WHEN** 100 concurrent requests
    **THEN** connection pool utilization < 80%, no connection timeouts

11. **GIVEN** test results generated
    **WHEN** viewing Gatling HTML report
    **THEN** displays: response time charts, throughput graphs, error rate, percentiles (p50, p95, p99)

12. **GIVEN** performance regression detected (p95 > 300ms)
    **WHEN** running tests in CI/CD
    **THEN** build fails, GitHub PR comment shows regression details

13. **GIVEN** test runs in CI/CD nightly
    **WHEN** executed at 2 AM daily
    **THEN** results archived, trends tracked over time (compare to previous runs)

14. **GIVEN** test monitors JVM metrics
    **WHEN** test executes
    **THEN** records heap usage, GC pauses, CPU usage, thread count

15. **GIVEN** test monitors Kubernetes metrics
    **WHEN** HPA scales pods
    **THEN** records pod count, CPU/memory per pod, scale-up/scale-down events

---

## Technical Implementation

### Step 1: Install Gatling
```bash
# Download Gatling
wget https://repo1.maven.org/maven2/io/gatling/highcharts/gatling-charts-highcharts-bundle/3.9.5/gatling-charts-highcharts-bundle-3.9.5.zip
unzip gatling-charts-highcharts-bundle-3.9.5.zip
cd gatling-charts-highcharts-bundle-3.9.5

# Or use Maven plugin
mvn io.gatling:gatling-maven-plugin:3.9.5:test
```

### Step 2: Gatling Configuration (gatling.conf)
```hocon
gatling {
  core {
    outputDirectoryBaseName = "hospital-perf-test"
    runDescription = "Hospital Management System Performance Tests"
    encoding = "utf-8"

    simulationClass = "com.hospital.performance.LoadTestSimulation"
  }

  charting {
    indicators {
      lowerBound = 200  # Green threshold (ms)
      higherBound = 500 # Red threshold (ms)
      percentile1 = 50  # p50
      percentile2 = 75  # p75
      percentile3 = 95  # p95
      percentile4 = 99  # p99
    }
  }

  http {
    baseUrl = ${?BASE_URL}
    warmUpUrl = ${?BASE_URL}"/health"

    requestTimeout = 30000      # 30 seconds
    connectionTimeout = 10000   # 10 seconds
    maxConnectionsPerHost = 50
    shareConnections = true
  }

  data {
    writers = [console, file, graphite] # Output formats
  }
}
```

### Step 3: Load Test Simulation (LoadTestSimulation.scala)
```scala
package com.hospital.performance

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scala.concurrent.duration._

/**
 * Load Test Simulation
 *
 * Scenario: Sustained load with 100 concurrent users for 10 minutes
 * Goal: Verify system handles expected production load
 * Acceptance Criteria:
 * - p95 response time < 200ms
 * - Throughput > 100 req/s
 * - Error rate < 0.1%
 */
class LoadTestSimulation extends Simulation {

  // HTTP Configuration
  val httpProtocol = http
    .baseUrl(sys.env.getOrElse("BASE_URL", "http://localhost:8080"))
    .acceptHeader("application/json")
    .contentTypeHeader("application/json")
    .userAgentHeader("Gatling Performance Test")

  // Test Data Feeders
  val employeeSearchFeeder = csv("data/employee-search.csv").random
  val patientDataFeeder = csv("data/patient-data.csv").circular

  // Authentication Token (login once, reuse token)
  val loginChain = exec(
    http("Login")
      .post("/api/auth/login")
      .body(StringBody("""{"email":"admin@hospital.com","password":"Admin@123"}"""))
      .check(status.is(200))
      .check(jsonPath("$.token").saveAs("authToken"))
  )

  // Scenario: Employee Management Workflow
  val employeeScenario = scenario("Employee Management")
    .exec(loginChain)
    .pause(1)
    .repeat(10) {
      exec(
        http("List Employees")
          .get("/api/employees?page=0&size=20")
          .header("Authorization", "Bearer ${authToken}")
          .check(status.is(200))
          .check(jsonPath("$.content").exists)
      )
      .pause(2, 5) // Think time: 2-5 seconds
      .feed(employeeSearchFeeder)
      .exec(
        http("Search Employee")
          .get("/api/employees?search=${searchTerm}")
          .header("Authorization", "Bearer ${authToken}")
          .check(status.is(200))
      )
      .pause(1, 3)
    }

  // Scenario: Patient Management Workflow
  val patientScenario = scenario("Patient Management")
    .exec(loginChain)
    .pause(1)
    .feed(patientDataFeeder)
    .repeat(5) {
      exec(
        http("Create Patient")
          .post("/api/patients")
          .header("Authorization", "Bearer ${authToken}")
          .body(StringBody(
            """{
              "fullName": "${fullName}",
              "dateOfBirth": "${dateOfBirth}",
              "gender": "${gender}",
              "phone": "${phone}",
              "address": "${address}",
              "bloodGroup": "${bloodGroup}"
            }"""
          ))
          .check(status.is(201))
          .check(jsonPath("$.id").saveAs("patientId"))
      )
      .pause(2)
      .exec(
        http("Get Patient Details")
          .get("/api/patients/${patientId}")
          .header("Authorization", "Bearer ${authToken}")
          .check(status.is(200))
      )
      .pause(3)
    }

  // Scenario: Pharmacy Workflow
  val pharmacyScenario = scenario("Pharmacy Operations")
    .exec(loginChain)
    .pause(1)
    .repeat(8) {
      exec(
        http("Get Drug Inventory")
          .get("/api/drugs?inStock=true")
          .header("Authorization", "Bearer ${authToken}")
          .check(status.is(200))
      )
      .pause(2)
      .exec(
        http("Record Drug Sale")
          .post("/api/pharmacy/sales")
          .header("Authorization", "Bearer ${authToken}")
          .body(StringBody(
            """{
              "drugId": 1,
              "quantity": 2,
              "patientName": "John Doe",
              "patientPhone": "555-1234"
            }"""
          ))
          .check(status.is(201))
      )
      .pause(1, 4)
    }

  // Load Injection Profile
  setUp(
    employeeScenario.inject(
      rampUsers(50).during(2.minutes), // Ramp up to 50 users over 2 minutes
      constantUsersPerSec(10).during(8.minutes) // Sustain 10 users/sec for 8 minutes
    ),
    patientScenario.inject(
      rampUsers(30).during(2.minutes),
      constantUsersPerSec(6).during(8.minutes)
    ),
    pharmacyScenario.inject(
      rampUsers(20).during(2.minutes),
      constantUsersPerSec(4).during(8.minutes)
    )
  ).protocols(httpProtocol)
    .assertions(
      global.responseTime.percentile(95).lt(200), // p95 < 200ms
      global.successfulRequests.percent.gt(99.9), // Error rate < 0.1%
      global.requestsPerSec.gt(100) // Throughput > 100 req/s
    )
}
```

### Step 4: Stress Test Simulation (StressTestSimulation.scala)
```scala
package com.hospital.performance

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scala.concurrent.duration._

/**
 * Stress Test Simulation
 *
 * Scenario: Ramp up to 500 concurrent users to find breaking point
 * Goal: Identify maximum system capacity
 * Acceptance: System gracefully degrades (doesn't crash)
 */
class StressTestSimulation extends Simulation {

  val httpProtocol = http
    .baseUrl(sys.env.getOrElse("BASE_URL", "http://localhost:8080"))
    .acceptHeader("application/json")
    .contentTypeHeader("application/json")

  val loginChain = exec(
    http("Login")
      .post("/api/auth/login")
      .body(StringBody("""{"email":"test@hospital.com","password":"Test@123"}"""))
      .check(status.is(200))
      .check(jsonPath("$.token").saveAs("authToken"))
  )

  val stressScenario = scenario("Stress Test")
    .exec(loginChain)
    .repeat(20) {
      exec(
        http("List Employees")
          .get("/api/employees?page=0&size=50")
          .header("Authorization", "Bearer ${authToken}")
          .check(status.in(200, 429, 503)) // Accept rate limiting (429), service unavailable (503)
      )
      .pause(1)
    }

  setUp(
    stressScenario.inject(
      rampUsers(500).during(5.minutes) // 0 → 500 users over 5 minutes
    )
  ).protocols(httpProtocol)
    .assertions(
      global.successfulRequests.percent.gt(95) // Accept 5% errors at peak
    )
}
```

### Step 5: Spike Test Simulation (SpikeTestSimulation.scala)
```scala
package com.hospital.performance

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scala.concurrent.duration._

/**
 * Spike Test Simulation
 *
 * Scenario: Sudden traffic spike (10 → 200 users in 10 seconds)
 * Goal: Verify system handles traffic bursts without crashing
 * Acceptance: System recovers within 1 minute, no data loss
 */
class SpikeTestSimulation extends Simulation {

  val httpProtocol = http
    .baseUrl(sys.env.getOrElse("BASE_URL", "http://localhost:8080"))
    .acceptHeader("application/json")

  val loginChain = exec(
    http("Login")
      .post("/api/auth/login")
      .body(StringBody("""{"email":"test@hospital.com","password":"Test@123"}"""))
      .check(status.is(200))
      .check(jsonPath("$.token").saveAs("authToken"))
  )

  val spikeScenario = scenario("Spike Test")
    .exec(loginChain)
    .repeat(10) {
      exec(
        http("Get Employees")
          .get("/api/employees")
          .header("Authorization", "Bearer ${authToken}")
          .check(status.is(200))
      )
      .pause(1)
    }

  setUp(
    spikeScenario.inject(
      constantUsersPerSec(2).during(30.seconds), // Baseline: 10 users
      rampUsers(200).during(10.seconds),         // Spike: 10 → 200 in 10s
      constantUsersPerSec(2).during(2.minutes)   // Recovery: back to 10 users
    )
  ).protocols(httpProtocol)
    .assertions(
      global.responseTime.percentile(95).lt(500), // Allow higher p95 during spike
      global.successfulRequests.percent.gt(99)
    )
}
```

### Step 6: Soak Test Simulation (SoakTestSimulation.scala)
```scala
package com.hospital.performance

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scala.concurrent.duration._

/**
 * Soak Test Simulation
 *
 * Scenario: Sustained load (50 users) for 2 hours
 * Goal: Detect memory leaks, resource exhaustion
 * Acceptance: JVM heap usage stable, no OutOfMemoryError
 */
class SoakTestSimulation extends Simulation {

  val httpProtocol = http
    .baseUrl(sys.env.getOrElse("BASE_URL", "http://localhost:8080"))
    .acceptHeader("application/json")

  val loginChain = exec(
    http("Login")
      .post("/api/auth/login")
      .body(StringBody("""{"email":"test@hospital.com","password":"Test@123"}"""))
      .check(status.is(200))
      .check(jsonPath("$.token").saveAs("authToken"))
  )

  val soakScenario = scenario("Soak Test")
    .exec(loginChain)
    .forever { // Run indefinitely (until duration limit)
      exec(
        http("List Employees")
          .get("/api/employees")
          .header("Authorization", "Bearer ${authToken}")
          .check(status.is(200))
      )
      .pause(5)
      .exec(
        http("Get Patient")
          .get("/api/patients/1")
          .header("Authorization", "Bearer ${authToken}")
          .check(status.is(200))
      )
      .pause(5)
    }

  setUp(
    soakScenario.inject(
      rampUsers(50).during(5.minutes), // Warm-up
      constantUsersPerSec(10).during(2.hours) // Sustain for 2 hours
    )
  ).protocols(httpProtocol)
    .assertions(
      global.responseTime.percentile(95).lt(200),
      global.successfulRequests.percent.gt(99.9)
    )
}
```

### Step 7: Test Data Generators (data/generate-test-data.js)
```javascript
const fs = require('fs');
const faker = require('faker');

/**
 * Generate test data for Gatling simulations
 */

// Generate employee search terms
const employeeSearchTerms = Array.from({ length: 100 }, () => ({
  searchTerm: faker.name.firstName(),
}));

fs.writeFileSync(
  'employee-search.csv',
  'searchTerm\n' + employeeSearchTerms.map((e) => e.searchTerm).join('\n')
);

// Generate patient data
const patientData = Array.from({ length: 1000 }, () => ({
  fullName: faker.name.findName(),
  dateOfBirth: faker.date.past(50, '2000-01-01').toISOString().split('T')[0],
  gender: faker.random.arrayElement(['Male', 'Female']),
  phone: faker.phone.phoneNumber('555-####'),
  address: faker.address.streetAddress(),
  bloodGroup: faker.random.arrayElement(['A+', 'A-', 'B+', 'B-', 'O+', 'O-', 'AB+', 'AB-']),
}));

fs.writeFileSync(
  'patient-data.csv',
  'fullName,dateOfBirth,gender,phone,address,bloodGroup\n' +
    patientData.map((p) => `${p.fullName},${p.dateOfBirth},${p.gender},${p.phone},${p.address},${p.bloodGroup}`).join('\n')
);

console.log('Test data generated successfully!');
console.log(`- employee-search.csv: ${employeeSearchTerms.length} records`);
console.log(`- patient-data.csv: ${patientData.length} records`);
```

### Step 8: GitHub Actions Workflow (.github/workflows/performance-tests.yml)
```yaml
name: Nightly Performance Tests

on:
  schedule:
    - cron: '0 2 * * *' # Run at 2 AM daily
  workflow_dispatch: # Manual trigger

jobs:
  performance-test:
    runs-on: ubuntu-latest
    timeout-minutes: 30

    steps:
      - uses: actions/checkout@v3

      - name: Setup Java
        uses: actions/setup-java@v3
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Setup Gatling
        run: |
          wget https://repo1.maven.org/maven2/io/gatling/highcharts/gatling-charts-highcharts-bundle/3.9.5/gatling-charts-highcharts-bundle-3.9.5.zip
          unzip gatling-charts-highcharts-bundle-3.9.5.zip
          mv gatling-charts-highcharts-bundle-3.9.5 gatling

      - name: Start Application
        run: |
          docker-compose up -d
          sleep 30 # Wait for app to start

      - name: Run Load Test
        run: |
          cd gatling
          ./bin/gatling.sh -s com.hospital.performance.LoadTestSimulation
        env:
          BASE_URL: http://localhost:8080

      - name: Run Stress Test
        run: |
          cd gatling
          ./bin/gatling.sh -s com.hospital.performance.StressTestSimulation

      - name: Upload Gatling Report
        if: always()
        uses: actions/upload-artifact@v3
        with:
          name: gatling-report
          path: gatling/results/
          retention-days: 30

      - name: Check Performance Thresholds
        run: |
          # Parse Gatling results and check thresholds
          # Fail build if p95 > 200ms
          python scripts/check-performance-thresholds.py

      - name: Post Results to PR
        if: github.event_name == 'pull_request'
        uses: actions/github-script@v6
        with:
          script: |
            const fs = require('fs');
            const report = fs.readFileSync('performance-summary.md', 'utf8');
            github.rest.issues.createComment({
              issue_number: context.issue.number,
              owner: context.repo.owner,
              repo: context.repo.repo,
              body: report
            });
```

### Step 9: Performance Threshold Checker (scripts/check-performance-thresholds.py)
```python
import json
import sys

"""
Check performance thresholds from Gatling results

Thresholds:
- p95 < 200ms
- p99 < 500ms
- Error rate < 0.1%
- Throughput > 100 req/s
"""

# Load Gatling stats.json
with open('gatling/results/loadtestsimulation-*/js/stats.json', 'r') as f:
    stats = json.load(f)

# Extract metrics
p95 = stats['contents']['global']['group1']['percentiles']['percentile3']
p99 = stats['contents']['global']['group1']['percentiles']['percentile4']
error_rate = (stats['contents']['global']['group2']['count'] / stats['contents']['global']['group1']['count']) * 100
throughput = stats['contents']['global']['group1']['meanRequestsPerSecond']

# Check thresholds
violations = []

if p95 > 200:
    violations.append(f"❌ p95 response time: {p95}ms (threshold: 200ms)")
else:
    print(f"✅ p95 response time: {p95}ms (threshold: 200ms)")

if p99 > 500:
    violations.append(f"❌ p99 response time: {p99}ms (threshold: 500ms)")
else:
    print(f"✅ p99 response time: {p99}ms (threshold: 500ms)")

if error_rate > 0.1:
    violations.append(f"❌ Error rate: {error_rate:.2f}% (threshold: 0.1%)")
else:
    print(f"✅ Error rate: {error_rate:.2f}% (threshold: 0.1%)")

if throughput < 100:
    violations.append(f"❌ Throughput: {throughput:.1f} req/s (threshold: 100 req/s)")
else:
    print(f"✅ Throughput: {throughput:.1f} req/s (threshold: 100 req/s)")

# Generate summary report
summary = f"""
## Performance Test Results

| Metric | Value | Threshold | Status |
|--------|-------|-----------|--------|
| p95 Response Time | {p95}ms | < 200ms | {'✅' if p95 <= 200 else '❌'} |
| p99 Response Time | {p99}ms | < 500ms | {'✅' if p99 <= 500 else '❌'} |
| Error Rate | {error_rate:.2f}% | < 0.1% | {'✅' if error_rate <= 0.1 else '❌'} |
| Throughput | {throughput:.1f} req/s | > 100 req/s | {'✅' if throughput >= 100 else '❌'} |

[View Full Report](../gatling-report/index.html)
"""

with open('performance-summary.md', 'w') as f:
    f.write(summary)

# Fail build if violations exist
if violations:
    print("\n⚠️ Performance threshold violations detected:")
    for violation in violations:
        print(f"  {violation}")
    sys.exit(1)
else:
    print("\n✅ All performance thresholds met!")
    sys.exit(0)
```

---

## Testing Requirements

### Performance Tests
1. ✅ **Load Test:** 100 users, 10 minutes, p95 < 200ms
2. ✅ **Stress Test:** 0 → 500 users, find breaking point
3. ✅ **Spike Test:** 10 → 200 users in 10s, verify recovery
4. ✅ **Soak Test:** 50 users, 2 hours, verify no memory leaks
5. ✅ **Scalability Test:** Verify HPA scales pods correctly

### Threshold Validation
1. ✅ **Response Time:** p95 < 200ms, p99 < 500ms
2. ✅ **Throughput:** > 100 req/s sustained
3. ✅ **Error Rate:** < 0.1% (99.9% success)
4. ✅ **Database:** Query time < 50ms, connection pool < 80%
5. ✅ **JVM:** Heap usage < 70%, GC pause < 100ms

### Reporting
1. ✅ **HTML Report:** Gatling generates charts (response time, throughput, errors)
2. ✅ **GitHub Comment:** Post results to PR automatically
3. ✅ **Trend Analysis:** Compare to previous runs (detect regressions)

---

## Rollback Plan

If performance tests block CI/CD:
1. **Disable Nightly Tests:** Comment out cron schedule
2. **Run Manually:** Execute tests manually before releases
3. **Lower Thresholds:** Temporarily increase thresholds (p95 < 500ms)
4. **Fix Issues:** Optimize slow endpoints, add database indexes

---

## Definition of Done

- [ ] Gatling installed and configured
- [ ] 5 performance test scenarios created (Load, Stress, Spike, Soak, Scalability)
- [ ] Test data generators created (CSV feeders)
- [ ] GitHub Actions workflow configured (nightly tests)
- [ ] Performance thresholds defined (p95 < 200ms, throughput > 100 req/s)
- [ ] Threshold checker script created (fail build on violations)
- [ ] HTML reports generated with charts
- [ ] Trend analysis configured (compare to previous runs)
- [ ] Documentation created (how to run tests, interpret results)
- [ ] Code reviewed and approved
- [ ] Merged to main branch

---

## References

- [Gatling Documentation](https://gatling.io/docs/gatling/)
- [Gatling Quickstart](https://gatling.io/docs/gatling/tutorials/quickstart/)
- [Performance Testing Best Practices](https://gatling.io/docs/gatling/guides/performance_testing/)
- [Gatling CI/CD Integration](https://gatling.io/docs/gatling/guides/continuous_integration/)
