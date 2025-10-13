# Lombok Compilation Fix Guide

## Problem

The Spring Boot application fails to compile with the following error:
```
Fatal error compiling: java.lang.ExceptionInInitializerError: com.sun.tools.javac.code.TypeTag :: UNKNOWN
```

This is caused by incompatibility between Lombok 1.18.34 and OpenJDK 17.0.15.

## Quick Fix: Manual Delombok

Since the project only uses Lombok in a few places, the quickest solution is to manually replace Lombok annotations with standard Java code.

### Files Affected (5 files)

1. `DatabaseConfig.java` - Uses @Slf4j, @RequiredArgsConstructor
2. `DatabaseHealthIndicator.java` - Uses @Slf4j, @RequiredArgsConstructor
3. `CorrelationIdFilter.java` - Uses @Slf4j
4. `ErrorResponse.java` - Uses @Data, @Builder, @NoArgsConstructor, @AllArgsConstructor
5. `GlobalExceptionHandler.java` - Uses @Slf4j

## Step-by-Step Fix

### File 1: DatabaseConfig.java

**Find** (lines 21-23):
```java
@Configuration
@RequiredArgsConstructor
@Slf4j
public class DatabaseConfig {
```

**Replace with**:
```java
@Configuration
public class DatabaseConfig {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DatabaseConfig.class);
```

### File 2: DatabaseHealthIndicator.java

**Find** (lines 29-32):
```java
@Component
@RequiredArgsConstructor
@Slf4j
public class DatabaseHealthIndicator implements HealthIndicator {

    private final DataSource dataSource;
```

**Replace with**:
```java
@Component
public class DatabaseHealthIndicator implements HealthIndicator {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DatabaseHealthIndicator.class);
    private final DataSource dataSource;

    public DatabaseHealthIndicator(DataSource dataSource) {
        this.dataSource = dataSource;
    }
```

### File 3: CorrelationIdFilter.java

**Find** (lines 23-26):
```java
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
public class CorrelationIdFilter implements Filter {
```

**Replace with**:
```java
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter implements Filter {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(CorrelationIdFilter.class);
```

### File 4: ErrorResponse.java

This is the most complex file. Here's the complete replacement:

**Find** (lines 19-23):
```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {
```

**Replace with**:
```java
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {
```

**Then add getters, setters, and constructors** after the field declarations (line 66):

```java
    // Constructors
    public ErrorResponse() {
    }

    public ErrorResponse(LocalDateTime timestamp, int status, String error, String message, String path) {
        this.timestamp = timestamp;
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
    }

    public ErrorResponse(LocalDateTime timestamp, int status, String error, String message, String path,
                          Map<String, String> fieldErrors, List<String> details, String correlationId) {
        this.timestamp = timestamp;
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
        this.fieldErrors = fieldErrors;
        this.details = details;
        this.correlationId = correlationId;
    }

    // Getters and Setters
    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }

    public void setFieldErrors(Map<String, String> fieldErrors) {
        this.fieldErrors = fieldErrors;
    }

    public List<String> getDetails() {
        return details;
    }

    public void setDetails(List<String> details) {
        this.details = details;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    // Builder pattern
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private LocalDateTime timestamp;
        private int status;
        private String error;
        private String message;
        private String path;
        private Map<String, String> fieldErrors;
        private List<String> details;
        private String correlationId;

        public Builder timestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder status(int status) {
            this.status = status;
            return this;
        }

        public Builder error(String error) {
            this.error = error;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder path(String path) {
            this.path = path;
            return this;
        }

        public Builder fieldErrors(Map<String, String> fieldErrors) {
            this.fieldErrors = fieldErrors;
            return this;
        }

        public Builder details(List<String> details) {
            this.details = details;
            return this;
        }

        public Builder correlationId(String correlationId) {
            this.correlationId = correlationId;
            return this;
        }

        public ErrorResponse build() {
            ErrorResponse response = new ErrorResponse();
            response.timestamp = this.timestamp;
            response.status = this.status;
            response.error = this.error;
            response.message = this.message;
            response.path = this.path;
            response.fieldErrors = this.fieldErrors;
            response.details = this.details;
            response.correlationId = this.correlationId;
            return response;
        }
    }
```

### File 5: GlobalExceptionHandler.java

**Find** (lines 27-29):
```java
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
```

**Replace with**:
```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class);
```

## Verification

After making these changes, rebuild the project:

```bash
cd /Users/rahulchauhan/Develop/git/Personal/Hospital-Management-System/app-v2
mvn clean install
```

Expected output:
```
[INFO] BUILD SUCCESS
[INFO] Total time:  XX.XXX s
```

## Alternative: Use Java 21

If you prefer to keep Lombok annotations, install Java 21 LTS:

1. Download from: https://adoptium.net/
2. Install Java 21
3. Set JAVA_HOME:
   ```bash
   export JAVA_HOME=$(/usr/libexec/java_home -v 21)
   ```
4. Verify:
   ```bash
   java -version
   # Should show: openjdk version "21.x.x"
   ```
5. Update pom.xml:
   ```xml
   <properties>
       <java.version>21</java.version>
       <maven.compiler.source>21</maven.compiler.source>
       <maven.compiler.target>21</maven.compiler.target>
   </properties>
   ```
6. Rebuild:
   ```bash
   mvn clean install
   ```

## Notes

- The manual delombok approach removes the dependency on Lombok annotation processing
- All functionality remains the same - only the code generation method changes
- This is a one-time fix - future code can use Lombok once Java 21 is installed
- The ErrorResponse class is the most complex due to the Builder pattern

## Additional Resources

- Lombok Documentation: https://projectlombok.org/
- Spring Boot with Lombok: https://spring.io/guides/gs/accessing-data-jpa/
- Java 21 Features: https://openjdk.org/projects/jdk/21/
