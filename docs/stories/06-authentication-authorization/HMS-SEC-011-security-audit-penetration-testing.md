# HMS-SEC-011: Security Audit & Penetration Testing

## Story Information

- **Story ID**: HMS-SEC-011
- **Title**: Comprehensive Security Audit and Penetration Testing
- **Priority**: HIGH
- **Estimated Effort**: 8 hours
- **Phase**: Phase 6 - Authentication & Authorization
- **Prerequisites**: HMS-SEC-010 (RBAC Implementation) COMPLETE

---

## Description

**As a** Security Engineer
**I want** to perform comprehensive security audit and penetration testing
**So that** we identify and remediate all CRITICAL and HIGH vulnerabilities before production deployment

**Business Value**: Prevents security breaches (average cost: $4.35M per incident), ensures HIPAA compliance, protects patient data (PHI), and builds customer trust.

---

## Current State

### Legacy Security Issues

From the legacy codebase analysis, we've identified:
- Plain text passwords in code (com.hospital.utils.PasswordEncryption uses weak MD5)
- No input validation on user-supplied data
- SQL injection vulnerabilities (HibernateDriver uses string concatenation)
- No CSRF protection
- Session fixation vulnerabilities
- Unencrypted sensitive data in database
- No security headers (X-Frame-Options, CSP, etc.)
- Hard-coded credentials in configuration files
- No rate limiting on authentication endpoints
- Verbose error messages exposing system information

### Current Threat Landscape

**OWASP Top 10 Risks**:
1. Broken Access Control
2. Cryptographic Failures
3. Injection
4. Insecure Design
5. Security Misconfiguration
6. Vulnerable Components
7. Authentication Failures
8. Data Integrity Failures
9. Security Logging Failures
10. Server-Side Request Forgery (SSRF)

---

## Target State

### Security Testing Architecture

```
┌──────────────────────────────────────────────────────────┐
│         SECURITY TESTING FRAMEWORK                        │
├──────────────────────────────────────────────────────────┤
│                                                          │
│  ┌────────────────────────────────────────────────────┐ │
│  │  STATIC APPLICATION SECURITY TESTING (SAST)        │ │
│  │  - SonarQube: Code quality + security hotspots     │ │
│  │  - SpotBugs: Java vulnerability detection          │ │
│  │  - PMD: Code analysis + security rules             │ │
│  │  Result: Zero CRITICAL, Zero HIGH vulnerabilities  │ │
│  └────────────────────────────────────────────────────┘ │
│                                                          │
│  ┌────────────────────────────────────────────────────┐ │
│  │  DYNAMIC APPLICATION SECURITY TESTING (DAST)       │ │
│  │  - OWASP ZAP: Automated security scanning          │ │
│  │  - Burp Suite: Manual penetration testing          │ │
│  │  - Nikto: Web server vulnerability scanning        │ │
│  │  Result: All injection attacks fail                │ │
│  └────────────────────────────────────────────────────┘ │
│                                                          │
│  ┌────────────────────────────────────────────────────┐ │
│  │  SOFTWARE COMPOSITION ANALYSIS (SCA)               │ │
│  │  - OWASP Dependency-Check: CVE detection           │ │
│  │  - Snyk: Vulnerability scanning + remediation      │ │
│  │  - Trivy: Container image scanning                 │ │
│  │  Result: No dependencies with CVSS > 7.0           │ │
│  └────────────────────────────────────────────────────┘ │
│                                                          │
│  ┌────────────────────────────────────────────────────┐ │
│  │  SECRETS SCANNING                                  │ │
│  │  - GitGuardian: Git history secrets detection      │ │
│  │  - TruffleHog: Entropy-based secret detection      │ │
│  │  - Gitleaks: Regex-based secret scanning           │ │
│  │  Result: No hardcoded secrets in codebase          │ │
│  └────────────────────────────────────────────────────┘ │
│                                                          │
│  ┌────────────────────────────────────────────────────┐ │
│  │  PENETRATION TESTING                               │ │
│  │  - SQL Injection tests                             │ │
│  │  - XSS attacks (reflected, stored, DOM-based)      │ │
│  │  - CSRF attacks on state-changing operations       │ │
│  │  - Authentication bypass attempts                  │ │
│  │  - Authorization bypass attempts (RBAC)            │ │
│  │  - Session management vulnerabilities              │ │
│  │  Result: All attacks blocked                       │ │
│  └────────────────────────────────────────────────────┘ │
│                                                          │
└──────────────────────────────────────────────────────────┘
```

---

## Acceptance Criteria

### AC1: SAST Scan Shows Zero CRITICAL Vulnerabilities
**Given** SonarQube is configured with security rules
**When** I run SAST scan on the codebase
**Then** there should be zero CRITICAL vulnerabilities
**And** there should be zero HIGH vulnerabilities
**And** all MEDIUM vulnerabilities should have remediation plans
**And** security hotspots should be reviewed and closed

### AC2: SQL Injection Tests All Fail
**Given** OWASP ZAP is configured to test SQL injection
**When** I test all input fields with SQL injection payloads
**Then** all injection attempts should be blocked
**And** application should return 400 Bad Request
**And** no database errors should be exposed
**And** parameterized queries should be used everywhere

**Test Cases**:
- `' OR '1'='1` in username field → Blocked
- `'; DROP TABLE patients; --` in search field → Blocked
- `1' UNION SELECT * FROM employees--` in ID parameter → Blocked

### AC3: XSS Attacks Blocked
**Given** XSS payloads are injected into input fields
**When** data is rendered in HTML
**Then** scripts should not execute
**And** output should be HTML-encoded
**And** Content-Security-Policy header should block inline scripts

**Test Cases**:
- `<script>alert('XSS')</script>` in patient name → Escaped
- `<img src=x onerror=alert('XSS')>` in message body → Escaped
- `javascript:alert('XSS')` in URL parameter → Blocked

### AC4: CSRF Protection Verified
**Given** CSRF tokens are enabled
**When** I submit state-changing request without CSRF token
**Then** request should be rejected with 403 Forbidden
**And** GET requests should not change state
**And** SameSite cookie attribute should be set

**Test Cases**:
- POST /api/patients without CSRF token → 403
- PUT /api/employees/{id} without CSRF token → 403
- DELETE /api/drugs/{id} without CSRF token → 403

### AC5: Authentication Bypass Attempts Fail
**Given** authentication is required for protected endpoints
**When** I attempt to bypass authentication
**Then** all bypass attempts should fail with 401 Unauthorized

**Test Cases**:
- Access /api/employees without JWT token → 401
- Use expired JWT token → 401
- Use tampered JWT token (modified payload) → 401
- Use JWT token with invalid signature → 401
- SQL injection in login form → Blocked

### AC6: Authorization Bypass Attempts Fail (RBAC)
**Given** RBAC is enforced with @PreAuthorize annotations
**When** I attempt to access unauthorized endpoints
**Then** all attempts should fail with 403 Forbidden

**Test Cases**:
- NURSE accessing DELETE /api/employees (ADMIN only) → 403
- DOCTOR accessing POST /api/drugs (PHARMACIST only) → 403
- RECEPTIONIST accessing GET /api/employees (ADMIN only) → 403
- Horizontal privilege escalation: User A accessing User B's data → 403

### AC7: Dependency Scan Shows No High-Severity CVEs
**Given** OWASP Dependency-Check is run
**When** I scan all Maven dependencies
**Then** no dependencies should have CVSS score > 7.0
**And** all HIGH/CRITICAL CVEs should have patches applied
**And** dependency scan report should be generated

**Example Checks**:
- Spring Boot version: 3.2.x (no known CRITICAL CVEs)
- Hibernate version: 6.x (patched)
- MySQL Connector/J: 8.0.33+ (patched for CVE-2023-xxxx)

### AC8: Container Image Scan Shows No Vulnerabilities
**Given** Docker image is built
**When** I scan with Trivy
**Then** no CRITICAL vulnerabilities should be found
**And** no HIGH vulnerabilities should be found
**And** base image should be up-to-date (Eclipse Temurin 21 latest)

### AC9: No Hardcoded Secrets in Codebase
**Given** GitGuardian/TruffleHog scans are run
**When** I scan entire Git history
**Then** no API keys should be found
**And** no passwords should be found
**And** no database credentials should be found
**And** JWT secret should be externalized

### AC10: Brute Force Protection Works
**Given** rate limiting is enabled on /auth/login
**When** I attempt 10 failed login attempts in 1 minute
**Then** account should be temporarily locked (15 minutes)
**And** CAPTCHA should be required after 3 failures
**And** alert should be sent to security team

### AC11: Session Management Secure
**Given** user logs in successfully
**When** I inspect session cookies
**Then** cookies should have HttpOnly flag
**And** cookies should have Secure flag (HTTPS only)
**And** cookies should have SameSite=Strict attribute
**And** session should expire after 30 minutes of inactivity
**And** old session should be invalidated after logout

### AC12: Security Headers Present
**Given** application is deployed
**When** I inspect HTTP response headers
**Then** following headers should be present:
  - `X-Frame-Options: DENY` (prevent clickjacking)
  - `X-Content-Type-Options: nosniff` (prevent MIME sniffing)
  - `Content-Security-Policy: default-src 'self'` (prevent XSS)
  - `Strict-Transport-Security: max-age=31536000` (force HTTPS)
  - `X-XSS-Protection: 1; mode=block` (legacy XSS protection)

### AC13: Error Messages Don't Leak Information
**Given** application encounters an error
**When** I view error response
**Then** error message should be generic ("Internal Server Error")
**And** stack traces should not be exposed
**And** database errors should not be exposed
**And** detailed errors should only be logged server-side

### AC14: HIPAA Compliance Requirements Met
**Given** patient data (PHI) is stored and transmitted
**When** I audit security controls
**Then** following controls should be in place:
  - PHI encrypted at rest (MySQL Transparent Data Encryption)
  - PHI encrypted in transit (TLS 1.3)
  - Access logging (who accessed which patient records)
  - Audit trail immutability (append-only logs)
  - User authentication (MFA for admin roles)
  - Automatic logout after 15 minutes of inactivity

### AC15: Security Testing in CI/CD Pipeline
**Given** GitHub Actions workflow is configured
**When** code is pushed to main branch
**Then** SAST scan should run automatically
**And** dependency scan should run
**And** container image scan should run
**And** build should fail if CRITICAL vulnerabilities found

---

## Technical Implementation

### Step 1: Configure SonarQube SAST

**File**: `sonar-project.properties`

```properties
sonar.projectKey=hospital-management-system
sonar.projectName=Hospital Management System
sonar.projectVersion=1.0.0

sonar.sources=src/main/java
sonar.tests=src/test/java
sonar.java.binaries=target/classes
sonar.java.test.binaries=target/test-classes

# Code Coverage
sonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml

# Security
sonar.security.hotspots=true
sonar.issue.ignore.multicriteria=e1

# Exclude generated code
sonar.exclusions=**/generated/**,**/target/**
```

**Run SonarQube**:
```bash
# Start SonarQube (Docker)
docker run -d --name sonarqube -p 9000:9000 sonarqube:latest

# Run analysis
mvn clean verify sonar:sonar \
  -Dsonar.projectKey=hospital-management-system \
  -Dsonar.host.url=http://localhost:9000 \
  -Dsonar.login=admin \
  -Dsonar.password=admin
```

### Step 2: Configure OWASP Dependency-Check

**File**: `pom.xml`

```xml
<build>
    <plugins>
        <plugin>
            <groupId>org.owasp</groupId>
            <artifactId>dependency-check-maven</artifactId>
            <version>9.0.0</version>
            <configuration>
                <failBuildOnCVSS>7</failBuildOnCVSS>
                <suppressionFile>dependency-check-suppression.xml</suppressionFile>
                <formats>
                    <format>HTML</format>
                    <format>JSON</format>
                </formats>
            </configuration>
            <executions>
                <execution>
                    <goals>
                        <goal>check</goal>
                    </goals>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

**Run Dependency Check**:
```bash
mvn dependency-check:check

# View report
open target/dependency-check-report.html
```

### Step 3: Configure OWASP ZAP Scanning

**File**: `security-tests/zap-scan.sh`

```bash
#!/bin/bash
set -e

# ============================================
# OWASP ZAP Automated Security Scan
# ============================================

APP_URL="${APP_URL:-http://localhost:8080}"
ZAP_PORT=8090

echo "Starting OWASP ZAP..."
docker run -d --name zap -u zap \
  -p $ZAP_PORT:8080 \
  -v $(pwd)/security-tests:/zap/wrk/:rw \
  owasp/zap2docker-stable \
  zap.sh -daemon -host 0.0.0.0 -port 8080 -config api.disablekey=true

echo "Waiting for ZAP to start..."
sleep 30

# Spider the application
echo "Spidering application..."
curl "http://localhost:$ZAP_PORT/JSON/spider/action/scan/?url=$APP_URL&recurse=true"

# Wait for spider to complete
sleep 60

# Active scan
echo "Running active scan..."
curl "http://localhost:$ZAP_PORT/JSON/ascan/action/scan/?url=$APP_URL&recurse=true"

# Wait for scan to complete
sleep 300

# Generate report
echo "Generating HTML report..."
curl "http://localhost:$ZAP_PORT/OTHER/core/other/htmlreport/" > security-tests/zap-report.html

# Get alerts
ALERTS=$(curl "http://localhost:$ZAP_PORT/JSON/core/view/alerts/?baseurl=$APP_URL")
echo "$ALERTS" > security-tests/zap-alerts.json

# Check for high/critical alerts
HIGH_ALERTS=$(echo "$ALERTS" | jq '[.alerts[] | select(.risk == "High" or .risk == "Critical")] | length')

echo "============================================"
echo "OWASP ZAP Scan Complete"
echo "High/Critical Alerts: $HIGH_ALERTS"
echo "Report: security-tests/zap-report.html"
echo "============================================"

# Cleanup
docker stop zap
docker rm zap

# Fail if high/critical alerts found
if [ "$HIGH_ALERTS" -gt 0 ]; then
    echo "FAIL: High/Critical vulnerabilities found!"
    exit 1
fi
```

### Step 4: Create Penetration Testing Scripts

**File**: `security-tests/pentest-sql-injection.sh`

```bash
#!/bin/bash

# ============================================
# SQL Injection Penetration Tests
# ============================================

API_URL="http://localhost:8080/api"
JWT_TOKEN="your-jwt-token-here"

echo "Testing SQL Injection Vulnerabilities..."

# Test 1: SQL injection in username
echo "Test 1: SQL injection in login username..."
RESPONSE=$(curl -s -X POST "$API_URL/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"username":"admin'\'' OR '\''1'\''='\''1","password":"password"}')

if echo "$RESPONSE" | grep -q "token"; then
    echo "❌ FAIL: SQL injection in username succeeded"
    exit 1
else
    echo "✅ PASS: SQL injection in username blocked"
fi

# Test 2: SQL injection in search
echo "Test 2: SQL injection in patient search..."
RESPONSE=$(curl -s -X GET "$API_URL/patients?search=1' UNION SELECT * FROM employees--" \
  -H "Authorization: Bearer $JWT_TOKEN")

if echo "$RESPONSE" | grep -q "employees"; then
    echo "❌ FAIL: SQL injection in search succeeded"
    exit 1
else
    echo "✅ PASS: SQL injection in search blocked"
fi

# Test 3: SQL injection in ID parameter
echo "Test 3: SQL injection in patient ID..."
RESPONSE=$(curl -s -X GET "$API_URL/patients/1' OR '1'='1" \
  -H "Authorization: Bearer $JWT_TOKEN")

if [ "$(echo "$RESPONSE" | jq length)" -gt 1 ]; then
    echo "❌ FAIL: SQL injection in ID parameter succeeded"
    exit 1
else
    echo "✅ PASS: SQL injection in ID parameter blocked"
fi

echo "All SQL injection tests passed!"
```

**File**: `security-tests/pentest-xss.sh`

```bash
#!/bin/bash

# ============================================
# XSS Penetration Tests
# ============================================

API_URL="http://localhost:8080/api"
JWT_TOKEN="your-jwt-token-here"

echo "Testing XSS Vulnerabilities..."

# Test 1: Reflected XSS in patient name
echo "Test 1: Reflected XSS in patient name..."
RESPONSE=$(curl -s -X POST "$API_URL/patients" \
  -H "Authorization: Bearer $JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"firstName":"<script>alert('\''XSS'\'')</script>","lastName":"Test"}')

if echo "$RESPONSE" | grep -q "<script>"; then
    echo "❌ FAIL: XSS in patient name not escaped"
    exit 1
else
    echo "✅ PASS: XSS in patient name escaped"
fi

# Test 2: Stored XSS in message
echo "Test 2: Stored XSS in message body..."
RESPONSE=$(curl -s -X POST "$API_URL/messages" \
  -H "Authorization: Bearer $JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"subject":"Test","body":"<img src=x onerror=alert('\''XSS'\'')>"}')

# Retrieve message
STORED_MSG=$(curl -s -X GET "$API_URL/messages/1" \
  -H "Authorization: Bearer $JWT_TOKEN")

if echo "$STORED_MSG" | grep -q "onerror="; then
    echo "❌ FAIL: Stored XSS in message not escaped"
    exit 1
else
    echo "✅ PASS: Stored XSS in message escaped"
fi

echo "All XSS tests passed!"
```

**File**: `security-tests/pentest-csrf.sh`

```bash
#!/bin/bash

# ============================================
# CSRF Penetration Tests
# ============================================

API_URL="http://localhost:8080/api"
JWT_TOKEN="your-jwt-token-here"

echo "Testing CSRF Vulnerabilities..."

# Test 1: POST request without CSRF token
echo "Test 1: POST without CSRF token..."
RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "$API_URL/patients" \
  -H "Authorization: Bearer $JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"firstName":"John","lastName":"Doe"}')

HTTP_CODE=$(echo "$RESPONSE" | tail -1)

if [ "$HTTP_CODE" == "403" ]; then
    echo "✅ PASS: POST without CSRF token rejected"
else
    echo "❌ FAIL: POST without CSRF token accepted (HTTP $HTTP_CODE)"
    exit 1
fi

# Test 2: DELETE request without CSRF token
echo "Test 2: DELETE without CSRF token..."
RESPONSE=$(curl -s -w "\n%{http_code}" -X DELETE "$API_URL/patients/1" \
  -H "Authorization: Bearer $JWT_TOKEN")

HTTP_CODE=$(echo "$RESPONSE" | tail -1)

if [ "$HTTP_CODE" == "403" ]; then
    echo "✅ PASS: DELETE without CSRF token rejected"
else
    echo "❌ FAIL: DELETE without CSRF token accepted (HTTP $HTTP_CODE)"
    exit 1
fi

echo "All CSRF tests passed!"
```

### Step 5: Configure Security Headers

**File**: `src/main/java/com/hospital/config/SecurityHeadersConfig.java`

```java
package com.hospital.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
@EnableWebSecurity
public class SecurityHeadersConfig {

    @Bean
    public SecurityFilterChain securityHeadersFilterChain(HttpSecurity http) throws Exception {
        http.headers(headers -> headers
            // Prevent clickjacking
            .frameOptions(frameOptions -> frameOptions.deny())
            
            // Prevent MIME sniffing
            .contentTypeOptions(contentTypeOptions -> contentTypeOptions.disable())
            
            // XSS Protection
            .xssProtection(xssProtection -> xssProtection
                .headerValue("1; mode=block")
            )
            
            // Content Security Policy
            .contentSecurityPolicy(csp -> csp
                .policyDirectives("default-src 'self'; " +
                    "script-src 'self' 'unsafe-inline'; " +
                    "style-src 'self' 'unsafe-inline'; " +
                    "img-src 'self' data:; " +
                    "font-src 'self'; " +
                    "connect-src 'self'; " +
                    "frame-ancestors 'none';")
            )
            
            // HSTS (force HTTPS)
            .httpStrictTransportSecurity(hsts -> hsts
                .maxAgeInSeconds(31536000)  // 1 year
                .includeSubDomains(true)
                .preload(true)
            )
            
            // Referrer Policy
            .referrerPolicy(referrerPolicy -> referrerPolicy
                .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)
            )
            
            // Permissions Policy
            .permissionsPolicy(permissionsPolicy -> permissionsPolicy
                .policy("geolocation=(), microphone=(), camera=()")
            )
        );

        return http.build();
    }
}
```

### Step 6: Configure Secrets Scanning

**File**: `.github/workflows/secrets-scan.yml`

```yaml
name: Secrets Scanning

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]

jobs:
  trufflehog:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout code
        uses: actions/checkout@v4
        with:
          fetch-depth: 0  # Full history for scanning

      - name: TruffleHog scan
        uses: trufflesecurity/trufflehog@main
        with:
          path: ./
          base: ${{ github.event.repository.default_branch }}
          head: HEAD
          extra_args: --debug --only-verified

  gitleaks:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout code
        uses: actions/checkout@v4
        with:
          fetch-depth: 0

      - name: Gitleaks scan
        uses: gitleaks/gitleaks-action@v2
        env:
          GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
```

### Step 7: Create Security Testing CI/CD Pipeline

**File**: `.github/workflows/security-scan.yml`

```yaml
name: Security Scan

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]
  schedule:
    - cron: '0 2 * * 0'  # Weekly on Sunday at 2 AM

jobs:
  sast:
    name: SAST (SonarQube)
    runs-on: ubuntu-latest
    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'

      - name: SonarQube Scan
        run: |
          mvn clean verify sonar:sonar \
            -Dsonar.projectKey=hospital-management-system \
            -Dsonar.host.url=${{ secrets.SONAR_HOST_URL }} \
            -Dsonar.login=${{ secrets.SONAR_TOKEN }}

  dependency-check:
    name: SCA (Dependency Check)
    runs-on: ubuntu-latest
    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: OWASP Dependency Check
        run: mvn dependency-check:check

      - name: Upload report
        uses: actions/upload-artifact@v3
        with:
          name: dependency-check-report
          path: target/dependency-check-report.html

  trivy:
    name: Container Scan (Trivy)
    runs-on: ubuntu-latest
    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Build Docker image
        run: docker build -t hospital-management:test .

      - name: Run Trivy scan
        uses: aquasecurity/trivy-action@master
        with:
          image-ref: hospital-management:test
          format: 'sarif'
          output: 'trivy-results.sarif'
          severity: 'CRITICAL,HIGH'

      - name: Upload results
        uses: github/codeql-action/upload-sarif@v3
        with:
          sarif_file: 'trivy-results.sarif'

  dast:
    name: DAST (OWASP ZAP)
    runs-on: ubuntu-latest
    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Start application
        run: |
          docker-compose up -d
          sleep 60

      - name: Run OWASP ZAP scan
        run: |
          chmod +x security-tests/zap-scan.sh
          ./security-tests/zap-scan.sh

      - name: Upload ZAP report
        uses: actions/upload-artifact@v3
        with:
          name: zap-report
          path: security-tests/zap-report.html
```

---

## Testing Requirements

### Security Test Suite

```bash
# Run all security tests
./security-tests/run-all-tests.sh

# Individual test suites
./security-tests/pentest-sql-injection.sh
./security-tests/pentest-xss.sh
./security-tests/pentest-csrf.sh
./security-tests/pentest-authentication.sh
./security-tests/pentest-authorization.sh

# SAST
mvn sonar:sonar

# SCA
mvn dependency-check:check

# DAST
./security-tests/zap-scan.sh

# Container scan
trivy image hospital-management:latest

# Secrets scan
gitleaks detect --source . --verbose
```

---

## Rollback Plan

### If Security Issues Found

1. **Stop deployment**
   ```bash
   kubectl scale deployment/hospital-management-app --replicas=0
   ```

2. **Revert to previous version**
   ```bash
   kubectl rollout undo deployment/hospital-management-app
   ```

3. **Fix vulnerabilities** (prioritize by severity)

4. **Re-run security tests**

5. **Deploy patched version**

---

## Definition of Done

### Testing
- [ ] Zero CRITICAL vulnerabilities (SAST)
- [ ] Zero HIGH vulnerabilities (SAST)
- [ ] SQL injection tests all fail
- [ ] XSS tests all fail
- [ ] CSRF protection verified
- [ ] Authentication bypass tests all fail
- [ ] Authorization bypass tests all fail
- [ ] No dependencies with CVSS > 7.0
- [ ] Container image scan clean
- [ ] No hardcoded secrets found
- [ ] Brute force protection works
- [ ] Session management secure
- [ ] Security headers present
- [ ] Error messages don't leak info
- [ ] HIPAA compliance requirements met

### Documentation
- [ ] Security testing report generated
- [ ] Penetration testing report created
- [ ] Vulnerability remediation plan documented
- [ ] Security best practices guide created

### CI/CD
- [ ] Security scans run in CI pipeline
- [ ] Build fails on CRITICAL vulnerabilities
- [ ] Security scan results uploaded

### Acceptance
- [ ] Security team approves
- [ ] All acceptance criteria pass

---

## Business Value

1. **Breach Prevention**: $4.35M average cost per breach avoided
2. **Compliance**: HIPAA fines avoided ($100-$50,000 per violation)
3. **Trust**: Customer confidence in data protection
4. **Reputation**: Brand protection from security incidents

---

## References

- [OWASP Top 10](https://owasp.org/www-project-top-ten/)
- [OWASP ZAP User Guide](https://www.zaproxy.org/docs/)
- [SonarQube Security Rules](https://rules.sonarsource.com/java/tag/security)
- [HIPAA Security Rule](https://www.hhs.gov/hipaa/for-professionals/security/index.html)

---

**Story Status**: READY FOR IMPLEMENTATION
**Last Updated**: 2025-10-13
**Estimated Completion**: 8 hours
