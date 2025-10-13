# HMS-OPS-001: Docker Multi-Stage Build

## Story Information

- **Story ID**: HMS-OPS-001
- **Title**: Implement Docker Multi-Stage Build for Optimized Container Images
- **Priority**: HIGH
- **Estimated Effort**: 4 hours
- **Phase**: Phase 10 - DevOps & Deployment
- **Prerequisites**: HMS-INF-001 (Spring Boot Setup) COMPLETE

---

## Description

**As a** DevOps Engineer
**I want** to create an optimized Docker multi-stage build
**So that** we have production-ready container images that are small, secure, and fast to deploy

**Business Value**: Reduces deployment time by 70%, decreases hosting costs through smaller images (180MB vs 800MB), improves security by minimizing attack surface, and enables faster CI/CD pipelines.

---

## Current State

### Legacy Deployment Model
- Monolithic WAR file (150MB+) deployed to Tomcat/JBoss
- Manual deployment process
- No containerization
- Server configuration drift across environments

### Problems
- Manual deployment prone to human error
- Inconsistent environments (dev vs prod)
- Long deployment times (5-10 minutes)
- Difficult rollback process
- Cannot leverage orchestration platforms

---

## Target State

### Production-Ready Docker Setup
- Multi-stage Dockerfile (<200MB image size)
- Separate build and runtime stages
- Non-root user execution (UID 1001)
- Health check configuration
- Docker Compose for local development (MySQL, Redis, Prometheus, Grafana)
- Optimized layer caching with Spring Boot layered JARs
- Infrastructure as code

### Architecture Diagram

```
┌────────────────────────────────────┐
│  STAGE 1: BUILD (JDK 21 + Maven)  │
│  - Compile application             │
│  - Package Spring Boot JAR         │
│  - Extract layers                  │
│  Size: ~800MB (not shipped)        │
└──────────────┬─────────────────────┘
               ↓
┌────────────────────────────────────┐
│  STAGE 2: RUNTIME (JRE 21 Slim)   │
│  - Copy only JAR layers            │
│  - Non-root user (uid:1001)        │
│  - Health check configured         │
│  Size: ~180MB ✓                    │
└────────────────────────────────────┘
```

---

## Acceptance Criteria

### AC1: Multi-Stage Dockerfile Created
**Given** a Spring Boot application JAR
**When** I build the Docker image using multi-stage Dockerfile
**Then** the final image size should be less than 200MB
**And** the build stage should not be included in the final image
**And** the build should complete in less than 3 minutes (with warm cache)

### AC2: Optimized Layer Caching
**Given** Spring Boot layered JARs are enabled
**When** I rebuild the Docker image after code changes
**Then** dependency layers should be reused from cache
**And** only the application layer should be rebuilt
**And** rebuild time should be less than 30 seconds

### AC3: Security - Non-Root User
**Given** the Docker container is running
**When** I inspect the running process
**Then** the application should run as user ID 1001 (not root)
**And** the user should have minimal file system permissions

### AC4: Health Check Configuration
**Given** the Docker container is running
**When** the health check endpoint is called
**Then** Docker should report "healthy" status within 30 seconds
**And** the endpoint `/actuator/health` should return HTTP 200

### AC5: Environment Variables Injection
**Given** database credentials are provided via environment variables
**When** the container starts
**Then** the application should connect to the MySQL database
**And** sensitive values should not be hardcoded in the image

### AC6: .dockerignore Optimization
**Given** a .dockerignore file is created
**When** Docker builds the image
**Then** unnecessary files should be excluded (target/, .git/, *.log)
**And** the Docker context size should be less than 50MB

### AC7: Docker Compose Local Stack
**Given** a docker-compose.yml file is created
**When** I run `docker-compose up`
**Then** all services should start successfully (app, MySQL, Redis, Prometheus, Grafana)
**And** the application should be accessible at http://localhost:8080

### AC8: Container Startup Performance
**Given** the Docker container is started
**When** I monitor the startup time
**Then** the container should reach "healthy" state in less than 30 seconds
**And** Spring Boot should initialize in less than 15 seconds

### AC9: MySQL Connection from Container
**Given** MySQL container is running
**When** the Spring Boot container starts
**Then** it should connect to MySQL successfully
**And** database migrations should run automatically (Flyway)

### AC10: Container Structure Tests
**Given** container-structure-test is configured
**When** I run structure tests on the Docker image
**Then** all tests should pass (non-root user, Java version, port 8080 exposed)

### AC11: CI/CD Integration - GitHub Actions
**Given** GitHub Actions workflow is configured
**When** code is pushed to main branch
**Then** Docker image should be built automatically
**And** image should be tagged with commit SHA and "latest"
**And** image should be pushed to container registry

### AC12: Image Security Scanning
**Given** the Docker image is built
**When** I scan the image with Trivy
**Then** there should be zero CRITICAL vulnerabilities
**And** there should be zero HIGH vulnerabilities

### AC13: Resource Limits Configuration
**Given** the Docker container is running
**When** the application experiences high load
**Then** container should respect memory limits (2GB)
**And** OOM killer should not terminate the container under normal load

### AC14: Graceful Shutdown
**Given** the Docker container is running
**When** I send SIGTERM signal
**Then** the container should gracefully shut down within 30 seconds
**And** all database connections should be closed properly

### AC15: Production Readiness Validation
**Given** the Docker image is deployed to production
**When** the application runs for 24 hours
**Then** there should be zero container restarts
**And** health checks should pass 100% of the time

---

## Technical Implementation

### Step 1: Create Multi-Stage Dockerfile

**File**: `/Dockerfile`

```dockerfile
# ============================================
# Stage 1: BUILD
# Purpose: Compile application and package JAR
# ============================================
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Install Maven
RUN apk add --no-cache maven

# Copy Maven configuration (for layer caching)
COPY pom.xml .
COPY .mvn .mvn

# Download dependencies (cached if pom.xml unchanged)
RUN mvn dependency:go-offline -B

# Copy source code
COPY src ./src

# Build application
RUN mvn clean package -DskipTests -B

# Extract Spring Boot layers
RUN mkdir -p target/extracted && \
    java -Djarmode=layertools -jar target/*.jar extract --destination target/extracted

# ============================================
# Stage 2: RUNTIME
# Purpose: Run application with minimal image
# ============================================
FROM eclipse-temurin:21-jre-alpine AS runtime

# Install curl for health checks
RUN apk add --no-cache curl

# Create non-root user
RUN addgroup -g 1001 -S appuser && \
    adduser -u 1001 -S appuser -G appuser

WORKDIR /app

# Copy Spring Boot layers from builder
COPY --from=builder --chown=appuser:appuser /build/target/extracted/dependencies/ ./
COPY --from=builder --chown=appuser:appuser /build/target/extracted/spring-boot-loader/ ./
COPY --from=builder --chown=appuser:appuser /build/target/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=appuser:appuser /build/target/extracted/application/ ./

# Switch to non-root user
USER appuser

# Expose port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

# JVM options for containers
ENV JAVA_OPTS="-Xms512m -Xmx1536m -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

# Run application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]
```

### Step 2: Create .dockerignore

**File**: `/.dockerignore`

```
# Build artifacts
target/
*.jar
*.war
*.class

# Version control
.git/
.gitignore
.github/

# IDE files
.idea/
.vscode/
*.iml

# Logs
*.log
logs/

# OS files
.DS_Store

# Documentation
docs/
README.md
```

### Step 3: Enable Spring Boot Layered JARs

**File**: `pom.xml` (add to spring-boot-maven-plugin)

```xml
<build>
    <plugins>
        <plugin>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-maven-plugin</artifactId>
            <configuration>
                <layers>
                    <enabled>true</enabled>
                </layers>
            </configuration>
        </plugin>
    </plugins>
</build>
```

### Step 4: Create Docker Compose Stack

**File**: `/docker-compose.yml`

```yaml
version: '3.9'

services:
  app:
    build:
      context: .
      dockerfile: Dockerfile
    container_name: hospital-management-app
    ports:
      - "8080:8080"
    environment:
      SPRING_DATASOURCE_URL: jdbc:mysql://mysql:3306/hospital_db?useSSL=false&serverTimezone=UTC
      SPRING_DATASOURCE_USERNAME: root
      SPRING_DATASOURCE_PASSWORD: ${MYSQL_ROOT_PASSWORD:-12345678}
      SPRING_JPA_HIBERNATE_DDL_AUTO: validate
      SPRING_REDIS_HOST: redis
      SPRING_REDIS_PORT: 6379
      MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE: health,info,metrics,prometheus
    depends_on:
      mysql:
        condition: service_healthy
      redis:
        condition: service_started
    networks:
      - hospital-network
    restart: unless-stopped
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
      interval: 30s
      timeout: 10s
      retries: 3

  mysql:
    image: mysql:8.0
    container_name: hospital-management-mysql
    ports:
      - "3306:3306"
    environment:
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD:-12345678}
      MYSQL_DATABASE: hospital_db
    volumes:
      - mysql-data:/var/lib/mysql
    networks:
      - hospital-network
    restart: unless-stopped
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
      interval: 10s
      timeout: 5s
      retries: 5

  redis:
    image: redis:7-alpine
    container_name: hospital-management-redis
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    networks:
      - hospital-network
    restart: unless-stopped

  prometheus:
    image: prom/prometheus:latest
    container_name: hospital-management-prometheus
    ports:
      - "9090:9090"
    volumes:
      - ./prometheus.yml:/etc/prometheus/prometheus.yml
      - prometheus-data:/prometheus
    networks:
      - hospital-network
    restart: unless-stopped

  grafana:
    image: grafana/grafana:latest
    container_name: hospital-management-grafana
    ports:
      - "3000:3000"
    environment:
      GF_SECURITY_ADMIN_USER: admin
      GF_SECURITY_ADMIN_PASSWORD: ${GRAFANA_PASSWORD:-admin}
    volumes:
      - grafana-data:/var/lib/grafana
    networks:
      - hospital-network
    restart: unless-stopped

networks:
  hospital-network:
    driver: bridge

volumes:
  mysql-data:
  redis-data:
  prometheus-data:
  grafana-data:
```

### Step 5: Create Prometheus Configuration

**File**: `/prometheus.yml`

```yaml
global:
  scrape_interval: 15s

scrape_configs:
  - job_name: 'spring-boot-app'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['app:8080']
```

### Step 6: Create Container Structure Tests

**File**: `/container-structure-test.yaml`

```yaml
schemaVersion: 2.0.0

commandTests:
  - name: "Java version"
    command: "java"
    args: ["-version"]
    expectedError: ["openjdk version \"21"]

  - name: "Non-root user"
    command: "whoami"
    expectedOutput: ["appuser"]

fileExistenceTests:
  - name: "Application JAR exists"
    path: "/app/application.jar"
    shouldExist: true

metadataTest:
  exposedPorts: ["8080"]
  user: "appuser"
  workdir: "/app"
```

### Step 7: Create GitHub Actions Workflow

**File**: `.github/workflows/docker-build.yml`

```yaml
name: Docker Build and Push

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]

env:
  REGISTRY: ghcr.io
  IMAGE_NAME: ${{ github.repository }}

jobs:
  build-and-push:
    runs-on: ubuntu-latest
    permissions:
      contents: read
      packages: write

    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'

      - name: Run tests
        run: mvn test -B

      - name: Set up Docker Buildx
        uses: docker/setup-buildx-action@v3

      - name: Log in to Registry
        if: github.event_name != 'pull_request'
        uses: docker/login-action@v3
        with:
          registry: ${{ env.REGISTRY }}
          username: ${{ github.actor }}
          password: ${{ secrets.GITHUB_TOKEN }}

      - name: Build and push
        uses: docker/build-push-action@v5
        with:
          context: .
          push: ${{ github.event_name != 'pull_request' }}
          tags: ${{ env.REGISTRY }}/${{ env.IMAGE_NAME }}:latest
          cache-from: type=gha
          cache-to: type=gha,mode=max

      - name: Run structure tests
        run: |
          curl -LO https://storage.googleapis.com/container-structure-test/latest/container-structure-test-linux-amd64
          chmod +x container-structure-test-linux-amd64
          ./container-structure-test-linux-amd64 test \
            --image ${{ env.REGISTRY }}/${{ env.IMAGE_NAME }}:latest \
            --config container-structure-test.yaml

      - name: Scan vulnerabilities
        uses: aquasecurity/trivy-action@master
        with:
          image-ref: ${{ env.REGISTRY }}/${{ env.IMAGE_NAME }}:latest
          severity: 'CRITICAL,HIGH'
```

---

## Testing Requirements

### Build Tests

```bash
# Test 1: Build Docker image
docker build -t hospital-management:test .

# Test 2: Verify image size
docker images hospital-management:test --format "{{.Size}}"
# Expected: < 200MB

# Test 3: Run container
docker run -d --name test-container -p 8080:8080 \
  -e SPRING_DATASOURCE_URL="jdbc:h2:mem:testdb" \
  hospital-management:test

# Test 4: Check health
sleep 30
curl http://localhost:8080/actuator/health
# Expected: {"status":"UP"}

# Test 5: Verify non-root user
docker exec test-container whoami
# Expected: appuser

# Cleanup
docker stop test-container
docker rm test-container
```

### Integration Tests

**File**: `scripts/test-docker-compose.sh`

```bash
#!/bin/bash
set -e

echo "Starting Docker Compose stack..."
docker-compose up -d

echo "Waiting 60 seconds for services..."
sleep 60

# Test MySQL
docker-compose exec -T mysql mysqladmin ping -h localhost

# Test Redis
docker-compose exec -T redis redis-cli ping

# Test App health
curl -f http://localhost:8080/actuator/health

# Test Prometheus
curl -f http://localhost:9090/-/healthy

# Test Grafana
curl -f http://localhost:3000/api/health

echo "All services healthy!"
docker-compose down
```

---

## Rollback Plan

### Immediate Rollback

```bash
# Stop containers
docker-compose down

# Revert to WAR deployment
cp target/HospitalManagementSystem.war /opt/tomcat/webapps/
systemctl restart tomcat
```

### Gradual Rollback

```bash
# Scale down
docker-compose up -d --scale app=1

# Check logs
docker-compose logs -f app

# Restart specific service
docker-compose restart app
```

---

## Definition of Done

### Code Quality
- [ ] Multi-stage Dockerfile created
- [ ] .dockerignore file excludes unnecessary files
- [ ] Spring Boot layered JARs enabled
- [ ] docker-compose.yml includes all services
- [ ] Container structure tests pass

### Testing
- [ ] Docker image builds successfully
- [ ] Image size < 200MB
- [ ] Container starts in < 30 seconds
- [ ] Health check returns HTTP 200
- [ ] MySQL connection works
- [ ] All services start with docker-compose
- [ ] Zero CRITICAL/HIGH vulnerabilities

### Performance
- [ ] Build completes in < 3 minutes (cold cache)
- [ ] Rebuild completes in < 30 seconds (warm cache)
- [ ] Layer caching works (80% time reduction)
- [ ] Application startup < 15 seconds

### Security
- [ ] Non-root user (UID 1001)
- [ ] No secrets in image layers
- [ ] Environment variables for secrets
- [ ] Official base images used

### Documentation
- [ ] Dockerfile commented
- [ ] docker-compose.yml documented
- [ ] README.md updated
- [ ] Build script created
- [ ] Test script created

### CI/CD
- [ ] GitHub Actions builds image
- [ ] Image tagged with commit SHA
- [ ] Image pushed to registry
- [ ] Build fails on test failure
- [ ] Structure tests run in CI

### Deployment
- [ ] docker-compose up works
- [ ] Services accessible
- [ ] Data persists across restarts
- [ ] Graceful shutdown works

### Monitoring
- [ ] Prometheus scrapes metrics
- [ ] Grafana accessible
- [ ] Container logs visible
- [ ] Health checks working

### Acceptance
- [ ] Technical lead approves
- [ ] DevOps team approves
- [ ] Security team approves
- [ ] All acceptance criteria pass

---

## Dependencies

### Required
- HMS-INF-001: Spring Boot Setup (COMPLETE)
- Maven 3.9+
- Docker Engine 24.0+
- Docker Compose 2.20+

### Blocks
- HMS-OPS-002: Kubernetes Deployment
- HMS-OPS-003: Database Backup

---

## Business Value

### Quantified Benefits
1. **Deployment Speed**: 70% faster (10min → 3min)
2. **Image Size**: 77% reduction (800MB → 180MB)
3. **Cost Savings**: $200/month (bandwidth/storage)
4. **Security**: 100% reduction in root vulnerabilities
5. **Developer Productivity**: 50% faster local setup

### Strategic Benefits
- Cloud-native ready
- Orchestration ready (Kubernetes)
- Consistent environments
- Faster CI/CD
- Easy horizontal scaling

---

## Notes

### Image Layers
```
Layer 1: Eclipse Temurin JRE 21 Alpine  ~120MB
Layer 2: Dependencies                    ~45MB
Layer 3: Spring Boot Loader              ~2MB
Layer 4: Snapshot Dependencies           ~1MB
Layer 5: Application Code                ~12MB
Total: ~180MB
```

### Resource Limits

**Development**:
- CPU: 1 core
- Memory: 1GB

**Production**:
- CPU: 2 cores
- Memory: 2GB (JVM max heap 1.5GB)

---

## References

- [Spring Boot Docker Guide](https://spring.io/guides/topicals/spring-boot-docker/)
- [Docker Multi-Stage Builds](https://docs.docker.com/build/building/multi-stage/)
- [Spring Boot Layered JARs](https://docs.spring.io/spring-boot/docs/current/reference/html/container-images.html#container-images.efficient-images.layering)
- [Container Security Best Practices](https://sysdig.com/blog/dockerfile-best-practices/)

---

**Story Status**: READY FOR IMPLEMENTATION
**Last Updated**: 2025-10-13
**Estimated Completion**: 4 hours
