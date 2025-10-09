# HMS-INF-006: Docker Development Environment

## Story Information

- **Story ID:** HMS-INF-006
- **Title:** Docker Development Environment Setup
- **Module:** Infrastructure
- **Phase:** 1 (Foundation Setup)
- **Priority:** High
- **Estimated Effort:** 4 hours
- **Dependencies:** HMS-INF-001 (Spring Boot Project Setup), HMS-INF-002 (Database Configuration)

## Description

As a developer, I want a Docker-based local development environment, so that all team members have consistent development setups and can easily run the application with all dependencies.

## Current State (Legacy Code)

The legacy application requires manual setup:
- Manual MySQL installation and configuration
- Manual Tomcat/JBoss server setup
- Inconsistent Java versions across developer machines
- Complex environment variable configuration
- Difficult onboarding for new developers

## Target State

```dockerfile
# Dockerfile
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

# Copy Maven wrapper and pom.xml
COPY .mvn/ .mvn
COPY mvnw pom.xml ./

# Download dependencies (cached layer)
RUN ./mvnw dependency:go-offline

# Copy source code
COPY src ./src

# Build application
RUN ./mvnw clean package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Create non-root user
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

# Copy JAR from build stage
COPY --from=build /app/target/*.jar app.jar

# Expose port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# Run application
ENTRYPOINT ["java", "-jar", "app.jar"]
```

```yaml
# docker-compose.yml
version: '3.8'

services:
  mysql:
    image: mysql:8.0
    container_name: hospital-mysql
    restart: unless-stopped
    environment:
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD:-rootpass}
      MYSQL_DATABASE: ${MYSQL_DATABASE:-hospital_db}
      MYSQL_USER: ${MYSQL_USER:-hospital_user}
      MYSQL_PASSWORD: ${MYSQL_PASSWORD:-hospital_pass}
    ports:
      - "3306:3306"
    volumes:
      - mysql_data:/var/lib/mysql
      - ./database/init:/docker-entrypoint-initdb.d
    networks:
      - hospital-network
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
      interval: 10s
      timeout: 5s
      retries: 5

  app:
    build:
      context: .
      dockerfile: Dockerfile
    container_name: hospital-app
    restart: unless-stopped
    depends_on:
      mysql:
        condition: service_healthy
    environment:
      SPRING_PROFILES_ACTIVE: ${SPRING_PROFILES_ACTIVE:-dev}
      SPRING_DATASOURCE_URL: jdbc:mysql://mysql:3306/${MYSQL_DATABASE:-hospital_db}?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
      SPRING_DATASOURCE_USERNAME: ${MYSQL_USER:-hospital_user}
      SPRING_DATASOURCE_PASSWORD: ${MYSQL_PASSWORD:-hospital_pass}
      JAVA_OPTS: ${JAVA_OPTS:--Xms512m -Xmx1024m}
    ports:
      - "8080:8080"
    volumes:
      - ./logs:/app/logs
    networks:
      - hospital-network
    healthcheck:
      test: ["CMD", "wget", "--quiet", "--tries=1", "--spider", "http://localhost:8080/actuator/health"]
      interval: 30s
      timeout: 10s
      retries: 5
      start_period: 60s

  phpmyadmin:
    image: phpmyadmin:latest
    container_name: hospital-phpmyadmin
    restart: unless-stopped
    depends_on:
      - mysql
    environment:
      PMA_HOST: mysql
      PMA_PORT: 3306
      PMA_USER: ${MYSQL_USER:-hospital_user}
      PMA_PASSWORD: ${MYSQL_PASSWORD:-hospital_pass}
    ports:
      - "8081:80"
    networks:
      - hospital-network

volumes:
  mysql_data:
    driver: local

networks:
  hospital-network:
    driver: bridge
```

```yaml
# docker-compose.dev.yml (override for development)
version: '3.8'

services:
  app:
    build:
      context: .
      dockerfile: Dockerfile.dev
    volumes:
      - ./src:/app/src
      - ./target:/app/target
      - ~/.m2:/root/.m2
    environment:
      SPRING_DEVTOOLS_RESTART_ENABLED: "true"
      SPRING_DEVTOOLS_LIVERELOAD_ENABLED: "true"
    ports:
      - "8080:8080"
      - "5005:5005"  # Debug port
    command: mvn spring-boot:run -Dspring-boot.run.jvmArguments="-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"
```

```dockerfile
# Dockerfile.dev (optimized for development with hot reload)
FROM eclipse-temurin:21-jdk-alpine
WORKDIR /app

# Install Maven
RUN apk add --no-cache maven

# Copy project files
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .

# Download dependencies
RUN mvn dependency:go-offline

# Copy source code
COPY src ./src

# Expose ports
EXPOSE 8080 5005

# Run with Spring Boot Maven plugin (hot reload)
CMD ["mvn", "spring-boot:run", "-Dspring-boot.run.jvmArguments=-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"]
```

```bash
# .env.example (copy to .env and customize)
# MySQL Configuration
MYSQL_ROOT_PASSWORD=rootpass
MYSQL_DATABASE=hospital_db
MYSQL_USER=hospital_user
MYSQL_PASSWORD=hospital_pass

# Application Configuration
SPRING_PROFILES_ACTIVE=dev
JAVA_OPTS=-Xms512m -Xmx1024m

# JWT Configuration
JWT_SECRET=your-secret-key-here-change-in-production
JWT_EXPIRATION_MS=86400000
```

```bash
# scripts/docker-dev.sh (development helper script)
#!/bin/bash

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Functions
print_info() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# Check if .env exists
if [ ! -f .env ]; then
    print_warning ".env file not found. Creating from .env.example..."
    cp .env.example .env
    print_info ".env file created. Please review and update if needed."
fi

case "$1" in
    start)
        print_info "Starting development environment..."
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml up -d
        print_info "Waiting for services to be healthy..."
        sleep 10
        print_info "Application: http://localhost:8080"
        print_info "PHPMyAdmin: http://localhost:8081"
        print_info "Debug port: 5005"
        ;;
    stop)
        print_info "Stopping development environment..."
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml down
        ;;
    restart)
        print_info "Restarting development environment..."
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml restart
        ;;
    logs)
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml logs -f "${2:-app}"
        ;;
    clean)
        print_warning "This will remove all containers and volumes. Are you sure? (y/N)"
        read -r response
        if [[ "$response" =~ ^([yY][eE][sS]|[yY])$ ]]; then
            print_info "Cleaning up..."
            docker-compose -f docker-compose.yml -f docker-compose.dev.yml down -v
            docker system prune -f
            print_info "Cleanup complete."
        fi
        ;;
    build)
        print_info "Building Docker images..."
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml build
        ;;
    shell)
        print_info "Opening shell in ${2:-app} container..."
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml exec "${2:-app}" sh
        ;;
    mysql)
        print_info "Opening MySQL shell..."
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml exec mysql mysql -u${MYSQL_USER:-hospital_user} -p${MYSQL_PASSWORD:-hospital_pass} ${MYSQL_DATABASE:-hospital_db}
        ;;
    *)
        echo "Usage: $0 {start|stop|restart|logs|clean|build|shell|mysql}"
        echo ""
        echo "Commands:"
        echo "  start    - Start all services"
        echo "  stop     - Stop all services"
        echo "  restart  - Restart all services"
        echo "  logs     - View logs (optional: specify service name)"
        echo "  clean    - Remove all containers and volumes"
        echo "  build    - Rebuild Docker images"
        echo "  shell    - Open shell in container (optional: specify service name)"
        echo "  mysql    - Open MySQL command line"
        exit 1
        ;;
esac
```

## Acceptance Criteria

### 1. Docker Compose Startup

**GIVEN** Docker is installed and running
**WHEN** I run `docker-compose up`
**THEN** MySQL container should start
**AND** wait for MySQL to be healthy
**AND** application container should start
**AND** both services should be running and healthy

### 2. Database Connectivity

**GIVEN** containers are running
**WHEN** application starts
**THEN** it should connect to MySQL successfully
**AND** create database schema automatically
**AND** be ready to accept requests

### 3. Application Accessibility

**GIVEN** Docker Compose is running
**WHEN** all services are healthy
**THEN** application should be accessible at http://localhost:8080
**AND** respond to health check at http://localhost:8080/actuator/health
**AND** PHPMyAdmin should be accessible at http://localhost:8081

### 4. Hot Reload in Development

**GIVEN** development environment is running
**WHEN** I modify a Java source file
**THEN** Spring Boot DevTools should detect the change
**AND** automatically restart the application
**AND** changes should be reflected without manual restart

### 5. Remote Debugging

**GIVEN** development environment is running
**WHEN** I connect IntelliJ/Eclipse debugger to port 5005
**THEN** debugger should attach successfully
**AND** I should be able to set breakpoints
**AND** step through code execution

### 6. Volume Persistence

**GIVEN** Docker Compose is running
**WHEN** I create data in the database
**AND** stop containers with `docker-compose down`
**AND** restart with `docker-compose up`
**THEN** database data should persist
**AND** application logs should persist in `./logs` directory

### 7. Environment Variable Override

**GIVEN** a `.env` file with custom values
**WHEN** Docker Compose starts
**THEN** services should use values from `.env`
**AND** MySQL credentials should match `.env` values
**AND** application should use custom JAVA_OPTS

### 8. Multi-Stage Build Optimization

**GIVEN** production Dockerfile
**WHEN** `docker build` runs
**THEN** build stage should compile code
**AND** runtime stage should use JRE (not JDK)
**AND** final image size should be < 300MB
**AND** image should contain only JAR file and runtime dependencies

### 9. Health Checks

**GIVEN** containers are running
**WHEN** health checks execute
**THEN** MySQL health check should verify database is accepting connections
**AND** application health check should verify Spring Boot actuator endpoint
**AND** unhealthy containers should be automatically restarted

### 10. Network Isolation

**GIVEN** Docker Compose network is created
**WHEN** containers are running
**THEN** application should communicate with MySQL via internal network
**AND** services should resolve each other by container name
**AND** external traffic should only access exposed ports

### 11. Quick Start Script

**GIVEN** helper script `./scripts/docker-dev.sh`
**WHEN** I run `./scripts/docker-dev.sh start`
**THEN** environment should start with single command
**AND** display useful URLs and ports
**AND** confirm when services are ready

### 12. Clean Teardown

**GIVEN** development environment is running
**WHEN** I run `./scripts/docker-dev.sh clean`
**THEN** all containers should be removed
**AND** all volumes should be removed
**AND** unused Docker resources should be pruned

### 13. Container Logs Access

**GIVEN** containers are running
**WHEN** I run `./scripts/docker-dev.sh logs app`
**THEN** application logs should stream in real-time
**AND** logs should include Spring Boot startup messages
**AND** I should be able to filter logs by service name

### 14. MySQL Command Line Access

**GIVEN** MySQL container is running
**WHEN** I run `./scripts/docker-dev.sh mysql`
**THEN** MySQL shell should open
**AND** I should be authenticated as hospital_user
**AND** hospital_db should be selected

### 15. Production-Ready Image

**GIVEN** production Dockerfile
**WHEN** image is built and scanned
**THEN** no critical vulnerabilities should be found
**AND** image should run as non-root user
**AND** only necessary files should be included
**AND** health check should be configured

## Technical Implementation

### .dockerignore

```
# .dockerignore
target/
!target/*.jar
logs/
*.log
.git/
.idea/
.vscode/
*.iml
.env
.DS_Store
node_modules/
```

### Database Initialization Script

```sql
-- database/init/01-init.sql
-- This script runs automatically when MySQL container starts for the first time

CREATE DATABASE IF NOT EXISTS hospital_db;
USE hospital_db;

-- Grant privileges
GRANT ALL PRIVILEGES ON hospital_db.* TO 'hospital_user'@'%';
FLUSH PRIVILEGES;

-- Create initial admin user (password will be hashed by application)
-- This is just a placeholder; actual schema will be created by Hibernate
```

### IntelliJ Run Configuration

```xml
<!-- .run/Docker Compose.run.xml (IntelliJ IDEA) -->
<component name="ProjectRunConfigurationManager">
  <configuration default="false" name="Docker Compose" type="docker-deploy" factoryName="docker-compose.yml" server-name="Docker">
    <deployment type="docker-compose.yml">
      <settings>
        <option name="sourceFilePath" value="docker-compose.yml" />
      </settings>
    </deployment>
    <method v="2" />
  </configuration>
</component>
```

### VS Code Launch Configuration

```json
// .vscode/launch.json
{
    "version": "0.2.0",
    "configurations": [
        {
            "type": "java",
            "name": "Debug Spring Boot (Docker)",
            "request": "attach",
            "hostName": "localhost",
            "port": 5005
        }
    ]
}
```

## Business Rules to Preserve

1. **Isolated Development:** Each developer's environment is isolated via Docker
2. **Consistent Configuration:** All developers use same MySQL version, Java version, and dependencies
3. **Data Persistence:** Database data persists across container restarts
4. **Production Parity:** Development environment matches production as closely as possible
5. **Security:** No hardcoded credentials in Dockerfiles or compose files

## Testing Requirements

### Local Testing

```bash
# Test complete startup
./scripts/docker-dev.sh start

# Verify services are running
docker-compose ps

# Expected output:
# NAME                  STATUS              PORTS
# hospital-app          Up (healthy)        0.0.0.0:8080->8080/tcp
# hospital-mysql        Up (healthy)        0.0.0.0:3306->3306/tcp
# hospital-phpmyadmin   Up                  0.0.0.0:8081->80/tcp

# Test application is accessible
curl http://localhost:8080/actuator/health
# Expected: {"status":"UP"}

# Test database connection
./scripts/docker-dev.sh mysql
# Should open MySQL shell connected to hospital_db

# Test hot reload
# 1. Start environment
# 2. Modify a Controller file
# 3. Save file
# 4. Verify application restarts automatically in logs

# Test clean teardown
./scripts/docker-dev.sh clean
docker ps -a | grep hospital
# Should show no hospital containers
```

### Integration Testing

```bash
# Test with different profiles
SPRING_PROFILES_ACTIVE=test docker-compose up

# Test volume persistence
1. Start environment
2. Create test data in database
3. Stop containers: docker-compose down
4. Restart: docker-compose up
5. Verify data still exists

# Test build from scratch
docker-compose build --no-cache
docker-compose up
```

## Rollback Plan

1. **Remove Docker Configuration:**
   ```bash
   git checkout HEAD~1 -- Dockerfile docker-compose.yml
   ```

2. **Return to Manual Setup:**
   - Uninstall Docker Desktop (if needed)
   - Install MySQL manually
   - Configure application.properties with localhost:3306
   - Run application with `mvn spring-boot:run`

3. **Emergency Stop:**
   ```bash
   docker-compose down -v
   docker system prune -af
   ```

## Definition of Done

- [ ] Dockerfile created and tested
- [ ] Dockerfile.dev created for development
- [ ] docker-compose.yml created
- [ ] docker-compose.dev.yml override created
- [ ] .env.example created with all required variables
- [ ] .dockerignore configured
- [ ] scripts/docker-dev.sh helper script created and executable
- [ ] Database initialization scripts created
- [ ] README.md updated with Docker instructions
- [ ] Successful test: `docker-compose up` starts all services
- [ ] Application accessible at http://localhost:8080
- [ ] PHPMyAdmin accessible at http://localhost:8081
- [ ] Hot reload working in development mode
- [ ] Remote debugging functional on port 5005
- [ ] Data persists across container restarts
- [ ] Production image size < 300MB
- [ ] Health checks functioning correctly
- [ ] All helper script commands working
- [ ] Team members can run environment with one command
- [ ] Documentation reviewed and approved
