# HMS-INF-001: Spring Boot Project Setup

## Story Information

- **Story ID:** HMS-INF-001
- **Title:** Initialize Spring Boot 3.3.x Project with Maven
- **Module:** Infrastructure
- **Phase:** 1 (Foundation & Setup)
- **Priority:** Critical
- **Estimated Effort:** 4 hours
- **Dependencies:** None

## Description

As a developer, I want to create a new Spring Boot 3.3.x project with Maven configuration, so that we have a clean foundation for migrating the Hospital Management System with all necessary dependencies configured.

## Current State

- Java 8 application with traditional Maven configuration
- Dependencies: Hibernate 4.3.1, MySQL Connector 5.1, Jasper Reports 6.2.0, JSTL 1.2, Gson 1.4
- No Spring framework
- Manual dependency management

## Target State

- Java 21 LTS Spring Boot 3.3.x application
- Spring Boot Starter dependencies (Web, Data JPA, Security, Validation)
- Modern MySQL Connector 8.0.33
- JasperReports compatible with Spring Boot
- Modular project structure

## Acceptance Criteria

1. **GIVEN** a new Spring Boot project
   **WHEN** I generate it using Spring Initializr or Maven archetype
   **THEN** it should use Java 21 and Spring Boot 3.3.x

2. **GIVEN** the project configuration
   **WHEN** I review the pom.xml
   **THEN** it should include:
   - spring-boot-starter-web
   - spring-boot-starter-data-jpa
   - spring-boot-starter-security
   - spring-boot-starter-validation
   - spring-boot-starter-test
   - mysql-connector-j 8.0.33
   - jasperreports-spring-boot-starter
   - lombok (for reducing boilerplate)

3. **GIVEN** the application.properties file
   **WHEN** I configure database connection
   **THEN** it should use Spring Boot property names (spring.datasource.*)

4. **GIVEN** the project structure
   **WHEN** I create packages
   **THEN** it should follow modular monolith pattern:
   - com.hospital.module.employee
   - com.hospital.module.patient
   - com.hospital.module.pharmacy
   - com.hospital.module.clinical
   - com.hospital.module.billing
   - com.hospital.module.messaging
   - com.hospital.module.room
   - com.hospital.common (shared utilities)
   - com.hospital.security

5. **GIVEN** the Spring Boot application
   **WHEN** I run `mvn spring-boot:run`
   **THEN** the application should start successfully on port 8080

## Technical Implementation

### New pom.xml structure
```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.3.5</version>
    </parent>

    <groupId>com.hospital</groupId>
    <artifactId>hospital-management-system</artifactId>
    <version>2.0.0-SNAPSHOT</version>
    <name>Hospital Management System</name>

    <properties>
        <java.version>21</java.version>
        <jasperreports.version>6.21.0</jasperreports.version>
    </properties>

    <dependencies>
        <!-- Spring Boot Starters -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>

        <!-- Database -->
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <version>8.0.33</version>
        </dependency>

        <!-- Utilities -->
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <scope>provided</scope>
        </dependency>

        <!-- JasperReports -->
        <dependency>
            <groupId>net.sf.jasperreports</groupId>
            <artifactId>jasperreports</artifactId>
            <version>${jasperreports.version}</version>
        </dependency>

        <!-- Testing -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

### Package Structure
```
src/main/java/com/hospital/
├── HospitalManagementApplication.java (main class)
├── common/
│   ├── config/
│   ├── exception/
│   └── util/
├── security/
│   ├── config/
│   ├── jwt/
│   └── service/
├── module/
│   ├── employee/
│   │   ├── controller/
│   │   ├── service/
│   │   ├── repository/
│   │   ├── entity/
│   │   └── dto/
│   ├── patient/
│   │   ├── controller/
│   │   ├── service/
│   │   ├── repository/
│   │   ├── entity/
│   │   └── dto/
│   ├── pharmacy/
│   ├── clinical/
│   ├── billing/
│   ├── messaging/
│   └── room/
```

### Main Application Class
```java
package com.hospital;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class HospitalManagementApplication {
    public static void main(String[] args) {
        SpringApplication.run(HospitalManagementApplication.class, args);
    }
}
```

### application.properties
```properties
# Application
spring.application.name=hospital-management-system
server.port=8080

# Database
spring.datasource.url=jdbc:mysql://localhost:3306/hospital_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=12345678
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA/Hibernate
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

# Logging
logging.level.com.hospital=DEBUG
logging.level.org.hibernate.SQL=DEBUG
```

## Business Rules to Preserve

- Database connection configuration must remain compatible with existing MySQL 8.0 database
- Application must be able to connect to hospital_db database
- All existing tables should remain accessible

## Testing Requirements

### Unit Tests
- N/A (infrastructure setup)

### Integration Tests
1. **Application Context Loading Test**
   ```java
   @SpringBootTest
   class HospitalManagementApplicationTests {
       @Test
       void contextLoads() {
           // Verifies Spring context loads successfully
       }
   }
   ```

2. **Database Connection Test**
   ```java
   @SpringBootTest
   @AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
   class DatabaseConnectionTest {
       @Autowired
       private DataSource dataSource;

       @Test
       void testDatabaseConnection() throws SQLException {
           assertThat(dataSource.getConnection()).isNotNull();
       }
   }
   ```

### Test Coverage Target
- N/A for infrastructure setup

## Rollback Plan

1. Keep original project intact in separate branch (master)
2. Create migration branch (migrate-spring-boot)
3. If Spring Boot setup fails:
   - Delete new Spring Boot project
   - Continue using existing Java EE setup
   - Revisit approach with different framework version

## Definition of Done

- [ ] Spring Boot 3.3.x project created with Java 21
- [ ] All required dependencies configured in pom.xml
- [ ] Package structure created following modular monolith pattern
- [ ] application.properties configured with database connection
- [ ] Application starts successfully with `mvn spring-boot:run`
- [ ] Context loads test passes
- [ ] Database connection test passes
- [ ] README.md updated with new build/run instructions
- [ ] Code pushed to migration branch
- [ ] Story reviewed and accepted by tech lead
