# Hospital Management System v2

Spring Boot modular monolith migration of the Hospital Management System.

## Technology Stack

- **Java:** 17 LTS
- **Spring Boot:** 3.3.5
- **Database:** MySQL 8.0
- **ORM:** Spring Data JPA / Hibernate
- **Build Tool:** Maven 3.9+
- **Reporting:** Jasper Reports 6.21.0

## Prerequisites

Before running the application, ensure you have:

- **Java 17 LTS** installed
- **Maven 3.9+** installed
- **MySQL 8.0** server running on `localhost:3306`
- Database `hospital_v2_db` created
- MySQL credentials: username=`root`, password=`12345678`

### Database Setup

Run the following command to create the database:

```bash
mysql -u root -p
```

Then execute:

```sql
CREATE DATABASE IF NOT EXISTS hospital_v2_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

The application will use the existing database tables from the legacy application.

## Building the Application

To build the application, run:

```bash
mvn clean install
```

This will:
- Compile the Java source code
- Run all unit and integration tests
- Package the application into a JAR file

## Running the Application

To run the application locally, use:

```bash
mvn spring-boot:run
```

The application will start on **port 8080** with context path `/api`.

Access the application at: `http://localhost:8080/api`

### Health Check

Once the application is running, verify it's healthy:

```bash
curl http://localhost:8080/api/actuator/health
```

Expected response:
```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP",
      "details": {
        "database": "MySQL",
        "pool.active": 0,
        "pool.idle": 5,
        "pool.total": 5,
        "pool.waiting": 0,
        "pool.max": 10,
        "pool.min": 5
      }
    }
  }
}
```

## Running Tests

To run all tests:

```bash
mvn test
```

To run specific test classes:

```bash
mvn test -Dtest=HospitalManagementApplicationTests
mvn test -Dtest=DatabaseConnectionTest
mvn test -Dtest=GlobalExceptionHandlerTest
```

## Architecture

### Modular Monolith Structure

The application follows a modular monolith architecture with the following modules:

```
com.hospital
├── common/                  # Shared infrastructure
│   ├── config/             # Configuration classes
│   ├── exception/          # Exception handling
│   └── util/               # Utility classes
├── security/               # Security & authentication
│   ├── config/            # Security configuration
│   ├── jwt/               # JWT utilities
│   └── service/           # Authentication services
└── module/                # Business modules
    ├── employee/          # Employee management
    ├── patient/           # Patient management
    ├── pharmacy/          # Pharmacy operations
    ├── clinical/          # Clinical services
    ├── billing/           # Billing management
    ├── messaging/         # Messaging system
    └── room/              # Room management
```

Each module follows a layered architecture:
- **Controller** - REST endpoints
- **Service** - Business logic
- **Repository** - Data access
- **Entity** - JPA entities
- **DTO** - Data transfer objects

## Configuration

### Application Properties

Key configuration properties in `src/main/resources/application.properties`:

- **Server:** Port 8080, context path `/api`
- **Database:** MySQL connection to `hospital_v2_db`
- **Connection Pool:** HikariCP (max 10, min 5, leak detection 60s)
- **JPA:** Validate schema on startup
- **Actuator:** Health and info endpoints enabled
- **Logging:** DEBUG for application, INFO for frameworks

### Database Connection Pool

HikariCP is configured with:
- Maximum pool size: 10
- Minimum idle connections: 5
- Connection timeout: 30 seconds
- Leak detection threshold: 60 seconds

### Logging

Logs are written to the `logs/` directory:

- **application.log** - All application logs (30-day retention)
- **error.log** - Error logs only (30-day retention)
- **audit.log** - Audit trail for sensitive operations (30-day retention, 100MB per file)
- **sql.log** - SQL query logs (7-day retention)

All logs include correlation ID for request tracking.

## Exception Handling

The application uses global exception handling with standardized error responses:

| Exception Type | HTTP Status | Description |
|---------------|-------------|-------------|
| ResourceNotFoundException | 404 | Resource not found |
| DuplicateResourceException | 409 | Resource already exists |
| BusinessRuleViolationException | 400 | Business rule violated |
| InsufficientStockException | 400 | Insufficient pharmacy stock |
| MethodArgumentNotValidException | 400 | Validation failed |
| AuthenticationException | 401 | Authentication failed |
| AccessDeniedException | 403 | Access denied |
| Exception | 500 | Internal server error |

### Error Response Format

```json
{
  "timestamp": "2025-10-13T10:30:00",
  "status": 404,
  "error": "Not Found",
  "message": "Employee not found with id: '123'",
  "path": "/api/employees/123",
  "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
}
```

## Security

The application uses Spring Security with JWT-based authentication:

- **JWT Secret:** Configured in `application.properties`
- **Token Expiration:** 24 hours
- **Refresh Token:** 7 days
- **Default Admin:** username=`admin`, password=`admin123`

## Actuator Endpoints

| Endpoint | Description |
|----------|-------------|
| `/api/actuator/health` | Application health status |
| `/api/actuator/info` | Application information |

## Development Guidelines

### Code Style

- Use Lombok annotations to reduce boilerplate (configured in pom.xml)
- Follow Java 17 LTS best practices
- Write comprehensive JavaDoc comments
- Use meaningful variable and method names

### Testing

- Write unit tests for all service methods
- Write integration tests for all REST endpoints
- Maintain minimum 80% code coverage
- Use H2 in-memory database for tests

### Logging

- Use SLF4J with Logback
- Include correlation ID in all logs
- Log sensitive operations to audit log
- Use appropriate log levels (DEBUG, INFO, WARN, ERROR)

## Migration Status

This is the foundation phase (HMS-INF-001 through HMS-INF-004) of the migration:

- ✅ Spring Boot project setup
- ✅ Database configuration with HikariCP
- ✅ Exception handling framework
- ✅ Logging configuration

### Next Steps

- Employee module migration (HMS-EMP-001 to HMS-EMP-006)
- Patient module migration
- Pharmacy module migration
- Clinical services migration
- Billing module migration
- Messaging system migration
- Room management migration

## Support

For questions or issues, contact the Hospital Management System development team.

## License

Copyright © 2025 Hospital Management System Team. All rights reserved.
