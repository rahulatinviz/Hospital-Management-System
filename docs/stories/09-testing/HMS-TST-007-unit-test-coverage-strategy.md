# HMS-TST-007: Unit Test Coverage Strategy

## Story Information

- **Story ID:** HMS-TST-007
- **Title:** Implement Comprehensive Unit Test Coverage Strategy
- **Module:** Testing Infrastructure
- **Phase:** 9 (Testing)
- **Priority:** CRITICAL
- **Estimated Effort:** 8 hours
- **Dependencies:**
  - HMS-INF-001 (Spring Boot Project Setup)
  - HMS-SVC-001 through HMS-SVC-029 (All Service Layer Stories)
  - HMS-REP-001 through HMS-REP-009 (All Repository Stories)
  - HMS-CTL-001 through HMS-CTL-015 (All Controller Stories)

## User Story

**As a** Development Team Lead
**I want** a comprehensive unit testing strategy with clear coverage targets and best practices
**So that** we can ensure code quality, catch bugs early, and maintain confidence in our codebase during the migration

## Current State (Legacy System)

### No Testing Infrastructure

```java
// Current system has ZERO unit tests
// src/test/ directory does not exist
// No JUnit dependencies in pom.xml
// No testing methodology or standards
```

**Problems:**
- Cannot verify business logic correctness
- Regression bugs go undetected
- Refactoring is risky
- Code quality unknown
- Deployment confidence low

## Target State (Spring Boot 3.3.x)

### Comprehensive Unit Testing Framework

**Test Coverage Targets:**
- Service Layer: 90%+ coverage
- Repository Layer: 85%+ coverage
- Controller Layer: 80%+ coverage
- Overall Project: 70%+ coverage

**Testing Stack:**
```xml
<!-- pom.xml -->
<dependencies>
    <!-- JUnit 5 -->
    <dependency>
        <groupId>org.junit.jupiter</groupId>
        <artifactId>junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>

    <!-- Mockito -->
    <dependency>
        <groupId>org.mockito</groupId>
        <artifactId>mockito-core</artifactId>
        <scope>test</scope>
    </dependency>

    <!-- Mockito JUnit Jupiter -->
    <dependency>
        <groupId>org.mockito</groupId>
        <artifactId>mockito-junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>

    <!-- AssertJ -->
    <dependency>
        <groupId>org.assertj</groupId>
        <artifactId>assertj-core</artifactId>
        <scope>test</scope>
    </dependency>

    <!-- Spring Boot Test -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>

    <!-- Test Containers (for integration tests) -->
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>

    <!-- Jacoco (code coverage) -->
    <plugin>
        <groupId>org.jacoco</groupId>
        <artifactId>jacoco-maven-plugin</artifactId>
        <version>0.8.11</version>
    </plugin>
</dependencies>
```

## Acceptance Criteria

### 1. Testing Framework Setup

**GIVEN** the Spring Boot project
**WHEN** I configure the testing dependencies
**THEN** the project should have:
- JUnit 5 as the test runner
- Mockito for mocking dependencies
- AssertJ for fluent assertions
- Spring Boot Test for Spring context support
- Jacoco for code coverage reporting

### 2. Service Layer Unit Tests (90%+ Coverage)

**GIVEN** a service class like EmployeeManagementService
**WHEN** I write unit tests
**THEN** I should test:
- All public methods
- Happy path scenarios
- Error scenarios (exceptions)
- Edge cases (null values, empty collections)
- Business rule validation
- Transaction boundaries

**Example:**
```java
@ExtendWith(MockitoExtension.class)
class EmployeeManagementServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private EmployeeManagementService employeeManagementService;

    @Test
    void createEmployee_WithValidData_ShouldSucceed() {
        // Arrange
        CreateEmployeeRequest request = createValidRequest();
        when(employeeRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(employeeRepository.save(any())).thenReturn(createEmployee());

        // Act
        EmployeeDTO result = employeeManagementService.createEmployee(request, "admin");

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getEmail()).isEqualTo(request.getEmail());
        verify(employeeRepository).save(any(Employee.class));
    }
}
```

### 3. Repository Layer Unit Tests (85%+ Coverage)

**GIVEN** a repository interface like EmployeeRepository
**WHEN** I write unit tests with @DataJpaTest
**THEN** I should test:
- Standard CRUD operations
- Custom query methods
- Named queries
- Query method naming conventions
- Pagination and sorting

**Example:**
```java
@DataJpaTest
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Test
    void findByEmail_WhenExists_ShouldReturnEmployee() {
        // Arrange
        Employee employee = createEmployee("test@hospital.com");
        employeeRepository.save(employee);

        // Act
        Optional<Employee> result = employeeRepository.findByEmail("test@hospital.com");

        // Assert
        assertThat(result).isPresent();
        assertThat(result.get().getEmail()).isEqualTo("test@hospital.com");
    }
}
```

### 4. Controller Layer Unit Tests (80%+ Coverage)

**GIVEN** a REST controller like EmployeeController
**WHEN** I write unit tests with @WebMvcTest
**THEN** I should test:
- HTTP method mappings
- Request validation
- Response status codes
- Response body structure
- Exception handling
- Security (authentication required)

**Example:**
```java
@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmployeeManagementService employeeService;

    @Test
    void createEmployee_WithValidRequest_ShouldReturn201() throws Exception {
        // Arrange
        CreateEmployeeRequest request = createValidRequest();
        EmployeeDTO response = createEmployeeDTO();
        when(employeeService.createEmployee(any(), anyString())).thenReturn(response);

        // Act & Assert
        mockMvc.perform(post("/api/v1/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(response.getId()))
                .andExpect(jsonPath("$.email").value(response.getEmail()));
    }
}
```

### 5. Test Naming Conventions

**GIVEN** the testing strategy
**WHEN** developers write tests
**THEN** test method names should follow:
- Format: `methodName_condition_expectedBehavior()`
- Examples:
  - `createEmployee_WithValidData_ShouldSucceed()`
  - `createEmployee_WithDuplicateEmail_ShouldThrowException()`
  - `findByEmail_WhenNotExists_ShouldReturnEmpty()`

### 6. Assertion Best Practices

**GIVEN** a test case
**WHEN** I write assertions
**THEN** I should use:
- AssertJ for fluent, readable assertions
- Specific matchers (isEqualTo, containsExactly, hasSize)
- Clear failure messages

**Example:**
```java
// Good: AssertJ
assertThat(result)
    .isNotNull()
    .extracting(Employee::getEmail)
    .isEqualTo("test@hospital.com");

// Avoid: JUnit assertions
assertEquals("test@hospital.com", result.getEmail());
```

### 7. Test Data Builders

**GIVEN** complex object creation in tests
**WHEN** I need test data
**THEN** I should use:
- Builder pattern for readability
- Factory methods for common scenarios
- Shared test fixtures when appropriate

**Example:**
```java
// TestDataBuilder.java
public class TestDataBuilder {

    public static CreateEmployeeRequest createValidEmployeeRequest() {
        return CreateEmployeeRequest.builder()
            .firstName("John")
            .fatherName("Michael")
            .familyName("Doe")
            .email("john.doe@hospital.com")
            .username("johndoe")
            .password("SecurePass123")
            .dateOfBirth(LocalDate.of(1990, 1, 1))
            .phone("1234567890")
            .address("123 Main St")
            .gender("Male")
            .employeeType("Doctor")
            .categoryId(1L)
            .build();
    }
}
```

### 8. Mocking Best Practices

**GIVEN** a unit test with dependencies
**WHEN** I mock collaborators
**THEN** I should:
- Mock only external dependencies
- Never mock the class under test
- Use `@Mock` for dependencies
- Use `@InjectMocks` for the test subject
- Verify important interactions

### 9. Coverage Thresholds

**GIVEN** the Jacoco plugin configured
**WHEN** I run `mvn test`
**THEN** the build should:
- Fail if service layer coverage < 90%
- Fail if repository layer coverage < 85%
- Fail if controller layer coverage < 80%
- Fail if overall coverage < 70%

### 10. Test Execution Speed

**GIVEN** the full unit test suite
**WHEN** I run `mvn test`
**THEN** all unit tests should complete in < 30 seconds
- Unit tests must be fast (no database, no HTTP calls)
- Use mocks for all external dependencies
- Avoid Thread.sleep() in tests

## Technical Implementation

### 1. Jacoco Configuration

```xml
<!-- pom.xml -->
<build>
    <plugins>
        <plugin>
            <groupId>org.jacoco</groupId>
            <artifactId>jacoco-maven-plugin</artifactId>
            <version>0.8.11</version>
            <executions>
                <execution>
                    <goals>
                        <goal>prepare-agent</goal>
                    </goals>
                </execution>
                <execution>
                    <id>report</id>
                    <phase>test</phase>
                    <goals>
                        <goal>report</goal>
                    </goals>
                </execution>
                <execution>
                    <id>jacoco-check</id>
                    <goals>
                        <goal>check</goal>
                    </goals>
                    <configuration>
                        <rules>
                            <rule>
                                <element>PACKAGE</element>
                                <limits>
                                    <limit>
                                        <counter>LINE</counter>
                                        <value>COVEREDRATIO</value>
                                        <minimum>0.70</minimum>
                                    </limit>
                                </limits>
                            </rule>
                            <rule>
                                <element>CLASS</element>
                                <limits>
                                    <limit>
                                        <counter>LINE</counter>
                                        <value>COVEREDRATIO</value>
                                        <minimum>0.70</minimum>
                                    </limit>
                                </limits>
                                <excludes>
                                    <exclude>*.*DTO</exclude>
                                    <exclude>*.*Config</exclude>
                                    <exclude>*.*Application</exclude>
                                </excludes>
                            </rule>
                        </rules>
                    </configuration>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

### 2. Base Test Classes

```java
// BaseServiceTest.java
@ExtendWith(MockitoExtension.class)
public abstract class BaseServiceTest {

    @Mock
    protected AuditLogger auditLogger;

    @BeforeEach
    void setUp() {
        // Common setup for all service tests
    }
}

// BaseRepositoryTest.java
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public abstract class BaseRepositoryTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");
}

// BaseControllerTest.java
@WebMvcTest
@Import(SecurityConfig.class)
public abstract class BaseControllerTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;
}
```

### 3. Test Utilities

```java
// TestUtils.java
public class TestUtils {

    public static <T> String toJson(T object) throws JsonProcessingException {
        return new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .writeValueAsString(object);
    }

    public static <T> T fromJson(String json, Class<T> clazz) throws IOException {
        return new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .readValue(json, clazz);
    }
}
```

## Business Rules to Test

### Employee Management
- Email uniqueness validation
- Password encryption required
- Join date auto-set
- Cascade delete qualifications/work experience

### Patient Management
- Phone number uniqueness
- Next of kin required
- Blood group required

### Pharmacy Management
- Drug quantity sold must be <= available stock
- Stock alert when quantity <= 50
- Drug expiry date must be in future

### Bed Booking
- Available beds must be > 0
- Booking status false = unpaid

### Billing
- Payment toggles booking status
- Bed released when paid

## Test Coverage Targets by Module

| Module | Target Coverage | Critical Tests |
|--------|----------------|----------------|
| Service Layer | 90%+ | Business logic, validation, transactions |
| Repository Layer | 85%+ | Custom queries, relationships |
| Controller Layer | 80%+ | HTTP mappings, validation, security |
| Entity Classes | 60%+ | Validation annotations, relationships |
| DTOs | 50%+ | Mapping logic, validation |
| Config Classes | N/A | Excluded from coverage |

## Test Execution Commands

```bash
# Run all unit tests
mvn test

# Run unit tests with coverage
mvn clean test jacoco:report

# View coverage report
open target/site/jacoco/index.html

# Run tests for specific module
mvn test -Dtest=EmployeeManagementServiceTest

# Run tests matching pattern
mvn test -Dtest=*ServiceTest

# Skip integration tests (run only unit tests)
mvn test -DexcludeGroups=integration
```

## Definition of Done

- [ ] Jacoco plugin configured in pom.xml
- [ ] Coverage thresholds enforced (70% overall, 90% service, 85% repository, 80% controller)
- [ ] Base test classes created (BaseServiceTest, BaseRepositoryTest, BaseControllerTest)
- [ ] Test utilities created (TestDataBuilder, TestUtils)
- [ ] Documentation created: TESTING-STRATEGY.md
- [ ] All service classes have unit tests (29 service classes)
- [ ] All repository interfaces have unit tests (9 repositories)
- [ ] All controller classes have unit tests (8 controllers)
- [ ] Test naming conventions followed
- [ ] AssertJ used for all assertions
- [ ] Mockito used for all mocking
- [ ] Build fails if coverage thresholds not met
- [ ] All unit tests pass in CI/CD pipeline
- [ ] Coverage reports generated and published
- [ ] Team trained on testing best practices

## Rollback Plan

1. **If tests fail unexpectedly:**
   - Review test failures and fix tests or code
   - Do not disable tests to pass build

2. **If coverage targets too aggressive:**
   - Adjust Jacoco thresholds temporarily
   - Create plan to reach target coverage
   - Do not remove coverage enforcement

3. **If tests slow down build:**
   - Profile tests to find slow ones
   - Optimize slow tests
   - Consider parallel execution

## Related Stories

- HMS-TST-008: Repository Layer Unit Tests (depends on this)
- HMS-TST-009: Service Layer Unit Tests (depends on this)
- HMS-TST-010: Controller Layer Unit Tests (depends on this)
- HMS-TST-014: Test Coverage Reporting (uses Jacoco from this story)

---

**Story Status:** READY FOR IMPLEMENTATION
**Created:** 2025-01-13
**Last Updated:** 2025-01-13
**Author:** Claude Code Migration Architect
