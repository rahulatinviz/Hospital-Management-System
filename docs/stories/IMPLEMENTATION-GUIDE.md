# Hospital Management System - Migration Implementation Guide

## Document Purpose

This guide provides practical instructions for implementing the migration stories, ensuring zero business logic loss and maintaining system integrity throughout the transition from Java EE 7 to Spring Boot 3.3.x.

## Quick Reference

| Item | Location |
|------|----------|
| **Story Catalog** | [00-MIGRATION-STORY-CATALOG.md](./00-MIGRATION-STORY-CATALOG.md) |
| **All Stories** | See [README.md](./README.md) for directory structure |
| **Sample Stories** | Phase 1: HMS-INF-001 to HMS-INF-004, Phase 2: HMS-DOM-001, Phase 4: HMS-SVC-001 |

## Implementation Workflow

### Step 1: Sprint Planning

```mermaid
graph TD
    A[Review Story Catalog] --> B[Check Dependencies]
    B --> C[Select Stories for Sprint]
    C --> D[Assign to Team Members]
    D --> E[Create Sprint Backlog]
    E --> F[Set Sprint Goals]
```

1. **Review Available Stories:** Check stories where all dependencies are complete
2. **Prioritize by:** Business value, risk level, and team capacity
3. **Sprint Capacity:** Plan for 70% coding, 20% testing, 10% meetings
4. **Sprint Length:** 2 weeks recommended

### Step 2: Story Implementation

For each story, follow this workflow:

#### Phase A: Understanding (30 minutes)

1. **Read Story Thoroughly:**
   - Current State: What exists today
   - Target State: What we're building
   - Business Rules: What must be preserved
   - Acceptance Criteria: How to verify success

2. **Check Dependencies:**
   ```bash
   # View story dependencies
   grep "Dependencies:" HMS-SVC-001-employee-management-service.md
   ```

3. **Review Related Code:**
   - Legacy code (current implementation)
   - Related entities/services already migrated
   - Database schema

4. **Ask Questions:**
   - Unclear requirements?
   - Missing information?
   - Technical concerns?

#### Phase B: Test-First Development (1-2 hours)

1. **Write Failing Tests First:**
   ```java
   @Test
   void createEmployee_WithValidData_ShouldSucceed() {
       // Arrange
       CreateEmployeeRequest request = validRequest();

       // Act
       EmployeeDTO result = service.createEmployee(request, "admin");

       // Assert
       assertThat(result.getId()).isNotNull();
       // ... more assertions
   }
   ```

2. **Cover All Acceptance Criteria:**
   - One test per acceptance criterion minimum
   - Edge cases and error scenarios
   - Business rule validations

3. **Run Tests (Should Fail):**
   ```bash
   mvn test -Dtest=EmployeeManagementServiceTest
   ```

#### Phase C: Implementation (2-4 hours)

1. **Create Classes:**
   ```java
   // Follow the Technical Implementation section of the story
   @Service
   @Transactional
   @RequiredArgsConstructor
   @Slf4j
   public class EmployeeManagementService {
       // Implementation
   }
   ```

2. **Preserve Business Rules:**
   - Check the "Business Rules to Preserve" section
   - Add comments referencing legacy code
   ```java
   // Business Rule: Email must be unique (AdminListener.java:138)
   validateEmailUniqueness(request.getEmail());
   ```

3. **Add Logging:**
   ```java
   log.debug("Creating employee with email: {}", request.getEmail());
   log.info("Employee created successfully with ID: {}", savedEmployee.getId());
   ```

4. **Handle Errors:**
   ```java
   if (employeeRepository.existsByEmail(email)) {
       throw new DuplicateResourceException("Employee", "email", email);
   }
   ```

#### Phase D: Testing (1-2 hours)

1. **Run Unit Tests:**
   ```bash
   mvn test -Dtest=EmployeeManagementServiceTest
   # All tests should pass
   ```

2. **Check Coverage:**
   ```bash
   mvn jacoco:report
   open target/site/jacoco/index.html
   # Verify coverage meets target (70%+)
   ```

3. **Run Integration Tests:**
   ```bash
   mvn verify -Dtest=EmployeeManagementServiceIntegrationTest
   ```

4. **Manual Testing:**
   - Start application: `mvn spring-boot:run`
   - Test with Postman/cURL
   - Verify in database

#### Phase E: Code Review (30 minutes)

1. **Self Review:**
   - [ ] All acceptance criteria met
   - [ ] Business rules preserved
   - [ ] Tests written and passing
   - [ ] Code formatted and clean
   - [ ] No console logging (use proper logger)
   - [ ] No hardcoded values

2. **Create Pull Request:**
   ```bash
   git checkout -b feature/HMS-SVC-001-employee-management-service
   git add .
   git commit -m "HMS-SVC-001: Implement Employee Management Service

   - Extract employee creation logic from AdminListener
   - Add email and username uniqueness validation
   - Implement BCrypt password encryption
   - Add cascade persist for qualifications and work experiences
   - Add audit logging
   - Add comprehensive unit and integration tests

   Closes #HMS-SVC-001"

   git push origin feature/HMS-SVC-001-employee-management-service
   ```

3. **PR Description Template:**
   ```markdown
   ## Story: HMS-SVC-001

   ### Summary
   Extract employee creation business logic from AdminListener into EmployeeManagementService.

   ### Changes
   - Created EmployeeManagementService with createEmployee method
   - Added CreateEmployeeRequest and EmployeeDTO
   - Implemented email/username uniqueness validation
   - Added BCrypt password encryption
   - Implemented cascade persist for child entities
   - Added audit logging

   ### Testing
   - Unit tests: 95% coverage
   - Integration tests: All passing
   - Manual testing: Verified with Postman

   ### Acceptance Criteria
   - [x] All 10 acceptance criteria met
   - [x] All business rules preserved
   - [x] Tests written and passing

   ### Rollback Plan
   Documented in story. Can revert to AdminListener if issues arise.
   ```

4. **Request Review:**
   - Tag tech lead or senior developer
   - Link to story documentation
   - Provide test evidence

#### Phase F: Deployment (30 minutes)

1. **Merge to Main:**
   ```bash
   # After approval
   git checkout main
   git pull origin main
   git merge feature/HMS-SVC-001-employee-management-service
   git push origin main
   ```

2. **Deploy to Staging:**
   ```bash
   # CI/CD should auto-deploy, or manual:
   docker build -t hms:HMS-SVC-001 .
   docker-compose up -d
   ```

3. **Smoke Test:**
   - Health check: `curl http://staging:8080/actuator/health`
   - Test endpoint: `curl -X POST http://staging:8080/api/employees`
   - Verify database: Check new employee record

4. **Monitor:**
   - Check application logs
   - Watch error rates
   - Monitor performance metrics

## Business Rule Verification Checklist

For EVERY story, verify these critical business rules are preserved:

### Employee Management
- [ ] Email uniqueness enforced
- [ ] Password encryption working (BCrypt)
- [ ] Cascade delete for qualifications and work experiences
- [ ] Employee type polymorphism working (Doctor, Nurse, etc.)
- [ ] Photo stored as Base64 string

### Patient Management
- [ ] Next of kin information required
- [ ] Blood group required
- [ ] Patient deletion cascades to messages and diseases
- [ ] Phone number uniqueness (if applicable)

### Pharmacy Management
- [ ] Drug quantity sold < available stock
- [ ] Stock alert when quantity <= 50
- [ ] Drug expiry date validation
- [ ] Invoice generation behavior (note: current system DELETES sold records!)

### Room Management
- [ ] Available beds = Total beds - Booked beds
- [ ] Cannot delete room with active bookings
- [ ] Booking status tracks payment

### Clinical Management
- [ ] Disease date auto-set to current date
- [ ] Doctor must be authenticated to add diseases
- [ ] Disease records linked to patient and doctor

### Billing
- [ ] Payment status toggle working
- [ ] Bed release when payment confirmed

### Messaging
- [ ] Messages can be sent to individual or all of role
- [ ] Unread status tracking working
- [ ] Message count accurate

## Testing Strategy

### Unit Testing Template

```java
@ExtendWith(MockitoExtension.class)
class ServiceNameTest {

    @Mock
    private Repository repository;

    @InjectMocks
    private ServiceName service;

    @BeforeEach
    void setUp() {
        // Setup test data
    }

    @Test
    void methodName_WhenValidInput_ShouldSucceed() {
        // Arrange
        when(repository.method()).thenReturn(expectedValue);

        // Act
        Result result = service.method(input);

        // Assert
        assertThat(result).isNotNull();
        verify(repository).method();
    }

    @Test
    void methodName_WhenInvalidInput_ShouldThrowException() {
        // Arrange
        when(repository.method()).thenThrow(new NotFoundException());

        // Act & Assert
        assertThatThrownBy(() -> service.method(input))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("expected message");
    }
}
```

### Integration Testing Template

```java
@SpringBootTest
@Transactional
class ServiceNameIntegrationTest {

    @Autowired
    private ServiceName service;

    @Autowired
    private Repository repository;

    @Test
    void methodName_EndToEnd_ShouldPersistToDatabase() {
        // Arrange
        Input input = createValidInput();

        // Act
        Result result = service.method(input);

        // Assert
        assertThat(result.getId()).isNotNull();

        // Verify in database
        Entity entity = repository.findById(result.getId()).orElseThrow();
        assertThat(entity.getField()).isEqualTo(expectedValue);
    }
}
```

### API Testing with MockMvc

```java
@SpringBootTest
@AutoConfigureMockMvc
class ApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void endpoint_WhenValidRequest_ShouldReturn201() throws Exception {
        // Arrange
        RequestDTO request = createValidRequest();

        // Act & Assert
        mockMvc.perform(post("/api/endpoint")
               .contentType(MediaType.APPLICATION_JSON)
               .content(objectMapper.writeValueAsString(request)))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.id").exists())
               .andExpect(jsonPath("$.field").value("expectedValue"));
    }
}
```

## Common Pitfalls and Solutions

### Pitfall 1: Forgetting to Preserve Business Rules

**Problem:** Implementing new code without checking legacy business logic

**Solution:**
1. Always read legacy code BEFORE implementing
2. Add comments linking to legacy code location
3. Create test cases for each business rule
4. Have another developer review business rule preservation

### Pitfall 2: Over-Cascading

**Problem:** Using `CascadeType.ALL` when not appropriate

**Solution:**
```java
// BAD
@OneToMany(cascade = CascadeType.ALL) // Includes REMOVE!
private List<Child> children;

// GOOD
@OneToMany(
    cascade = {CascadeType.PERSIST, CascadeType.MERGE},
    orphanRemoval = true
)
private List<Child> children;
```

### Pitfall 3: N+1 Query Problem

**Problem:** Lazy loading causing multiple queries

**Solution:**
```java
// Use @EntityGraph or JOIN FETCH
@Query("SELECT e FROM Employee e " +
       "LEFT JOIN FETCH e.qualifications " +
       "LEFT JOIN FETCH e.workExperiences " +
       "WHERE e.id = :id")
Optional<Employee> findByIdWithDetails(@Param("id") Long id);
```

### Pitfall 4: Transaction Boundary Issues

**Problem:** Transaction not covering entire operation

**Solution:**
```java
// Service method must have @Transactional
@Service
@Transactional // <- Apply at class level
public class EmployeeManagementService {

    public EmployeeDTO createEmployee(CreateEmployeeRequest request) {
        // All database operations in one transaction
    }
}
```

### Pitfall 5: Missing Validation

**Problem:** Not validating input at all layers

**Solution:**
```java
// DTO level
public class CreateEmployeeRequest {
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;
}

// Service level
private void validateEmailUniqueness(String email) {
    if (employeeRepository.existsByEmail(email)) {
        throw new DuplicateResourceException("Employee", "email", email);
    }
}

// Controller level
@PostMapping("/employees")
public ResponseEntity<EmployeeDTO> createEmployee(
        @Valid @RequestBody CreateEmployeeRequest request) {
    // @Valid triggers DTO validation
}
```

## Troubleshooting Guide

### Issue: Tests Failing After Implementation

**Diagnosis Steps:**
1. Read error message carefully
2. Check if test expectations match implementation
3. Verify mock setup is correct
4. Check if database state is clean between tests

**Common Causes:**
- Incorrect test data
- Missing `@Transactional` on test
- Mock not configured properly
- Database constraints not met

### Issue: Business Rule Not Working

**Diagnosis Steps:**
1. Check if business rule is in the code
2. Add debug logging
3. Write specific test for the rule
4. Compare with legacy implementation

**Common Causes:**
- Business rule overlooked during implementation
- Incorrect translation from legacy code
- Missing validation
- Wrong exception handling

### Issue: Performance Degradation

**Diagnosis Steps:**
1. Check for N+1 queries (enable SQL logging)
2. Review fetch strategies (LAZY vs EAGER)
3. Check for missing indexes
4. Profile with JProfiler or VisualVM

**Common Causes:**
- N+1 query problem
- Missing database indexes
- Inefficient queries
- Too much eager loading

## Progress Tracking

### Story Status Board

Create a Kanban board with these columns:

| To Do | In Progress | Code Review | Testing | Done |
|-------|-------------|-------------|---------|------|
| HMS-SVC-002 | HMS-SVC-001 | HMS-INF-004 | HMS-INF-003 | HMS-INF-001 |
| HMS-SVC-003 | | | | HMS-INF-002 |

### Sprint Burndown

Track remaining hours daily:

```
Day 1: 80 hours remaining
Day 2: 72 hours remaining
Day 3: 65 hours remaining
...
Day 10: 0 hours remaining (Sprint complete!)
```

### Velocity Tracking

Calculate team velocity:

```
Sprint 1: 15 story points completed
Sprint 2: 18 story points completed
Sprint 3: 20 story points completed
Average: 17.67 story points per sprint
```

## Communication Guidelines

### Daily Standup Template

```
Yesterday:
- Completed HMS-SVC-001 (Employee Management Service)
- Wrote unit tests with 95% coverage
- Created PR #123

Today:
- Work on HMS-SVC-002 (Employee Update Service)
- Review PR #122 from teammate
- Fix integration test failure

Blockers:
- None (or describe specific blocker)
```

### Escalation Path

1. **Technical Question:** Ask senior developer or tech lead
2. **Story Clarification:** Contact product owner
3. **Blocker:** Escalate to project manager
4. **Production Issue:** Follow incident response procedure

## Definition of Done (Team Agreement)

A story is considered "Done" when:

- [ ] All acceptance criteria met
- [ ] All business rules preserved and verified
- [ ] Code written following team standards
- [ ] Unit tests written with 70%+ coverage
- [ ] Integration tests written for critical paths
- [ ] All tests passing (green build)
- [ ] Code reviewed and approved by at least one reviewer
- [ ] Documentation updated (if applicable)
- [ ] Deployed to staging environment
- [ ] Smoke tested on staging
- [ ] Merged to main branch
- [ ] Story marked as complete in tracking system

## Resources

### Documentation
- [Spring Boot Documentation](https://docs.spring.io/spring-boot/docs/3.3.x/reference/)
- [Spring Data JPA Reference](https://docs.spring.io/spring-data/jpa/docs/current/reference/html/)
- [Spring Security Reference](https://docs.spring.io/spring-security/reference/)
- [Hibernate 6 Guide](https://hibernate.org/orm/documentation/6.5/)

### Tools
- IntelliJ IDEA Ultimate (recommended IDE)
- Postman (API testing)
- MySQL Workbench (database management)
- Git (version control)
- Maven (build tool)
- Docker (containerization)

### Team Contacts
- Tech Lead: [Name] - [Email]
- Product Owner: [Name] - [Email]
- Project Manager: [Name] - [Email]
- DevOps Engineer: [Name] - [Email]

## Conclusion

Following this implementation guide ensures:
- ✅ Zero business logic loss
- ✅ Consistent code quality
- ✅ Comprehensive testing
- ✅ Clear progress tracking
- ✅ Successful migration completion

**Remember:** When in doubt, refer back to the story documentation and ask for clarification. It's better to ask questions early than to implement incorrectly!

---

**Last Updated:** 2025-10-09
**Document Version:** 1.0
**Authors:** Claude Code Migration Team
