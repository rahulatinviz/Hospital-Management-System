# Story Generation Completion Guide

## Current Status

**Created:** 13 of 179-193 story files
**Remaining:** 166-180 story files

### Completed Stories

#### Phase 1: Foundation Setup (8/8 complete)
- ✅ HMS-INF-001: Spring Boot Project Setup
- ✅ HMS-INF-002: Database Configuration
- ✅ HMS-INF-003: Exception Handling Framework
- ✅ HMS-INF-004: Logging Configuration
- ✅ HMS-INF-005: CI/CD Pipeline Setup
- ✅ HMS-INF-006: Docker Development Environment
- ✅ HMS-INF-007: Code Quality Gates
- ✅ HMS-INF-008: API Documentation Setup

#### Phase 2: Domain Model (1/25 complete)
- ✅ HMS-DOM-001: Employee Entity Migration

#### Phase 4: Service Layer (1/29 complete)
- ✅ HMS-SVC-001: Employee Management Service

### Template Stories Available

You have the following detailed templates to follow:
1. **HMS-SVC-001** - Service Layer template (825 lines, extremely detailed)
2. **HMS-DOM-001** - Domain Model template
3. **HMS-INF-** series - Infrastructure templates

## Story Generation Strategy

### Option 1: Manual Creation (Recommended for Quality)

Generate stories manually following the templates. This ensures:
- High quality, context-aware content
- Proper business rule mapping
- Realistic code examples
- Complete acceptance criteria

**Time Estimate:** 30-60 minutes per story × 166 stories = 83-166 hours

### Option 2: Template-Based Batch Creation (Faster)

Use templates and search/replace to generate stories in batches.

**Time Estimate:** 15-30 minutes per story × 166 stories = 42-83 hours

### Option 3: AI-Assisted Generation (Fastest)

Use Claude Code or other AI to generate stories based on catalog and templates.

**Time Estimate:** 5-10 minutes per story × 166 stories = 14-28 hours

## Detailed Generation Instructions by Phase

### Phase 2: Domain Model (24 stories remaining)

**Template:** HMS-DOM-001 (Employee Entity Migration)

**Entities to Create:**

1. **HMS-DOM-002: Patient Entity Migration**
   - Copy HMS-DOM-001
   - Replace "Employee" with "Patient"
   - Update fields to match Patient (firstName, lastName, email, phone, bloodGroup, nextOfKin)
   - Update relationships (hasMany diseases, bookBeds, messages)
   - Business rules: Unique email, required blood group, required next of kin

2. **HMS-DOM-003: Doctor Entity Migration** (extends Employee)
   - Similar to HMS-DOM-001
   - Add doctor-specific fields (specialization, licenseNumber)
   - Inherits from Employee
   - Relationship: hasMany diseases

3. **HMS-DOM-004: Drug Entity Migration**
   - Fields: name, description, quantity, price, expiryDate, employeeId
   - Business rules: quantity >= 0, expiryDate > today, alert when quantity <= 50

4. **HMS-DOM-005: Room Entity Migration**
   - Fields: roomNumber, roomTypeId, totalBeds, availableBeds
   - Business rules: availableBeds <= totalBeds, availableBeds >= 0

**Pattern for Each:**
```markdown
# HMS-DOM-###: {Entity} Entity Migration

## Story Information
- **Story ID:** HMS-DOM-###
- **Title:** {Entity} Entity Migration
- **Module:** Domain Model
- **Phase:** 2 (Domain Model)
- **Priority:** Critical
- **Estimated Effort:** 3-4 hours
- **Dependencies:** (Related entities)

## Description
As a developer, I want to migrate the {Entity} entity from Hibernate 4.3.1 to Spring Data JPA, so that it uses modern Jakarta Persistence annotations and integrates with Spring Boot 3.3.x.

## Current State (Legacy Code)
[Show legacy entity code from src/main/java/com/hospital/models/{Entity}.java]

## Target State
[Show new entity with Jakarta Persistence, Lombok, Bean Validation]

## Acceptance Criteria
1. Entity uses Jakarta Persistence annotations
2. Validation constraints added
3. Audit fields included
4. Relationships properly mapped
5. Table name follows conventions
6. Primary key auto-generated
7. Equals/hashCode based on ID
8. Unit tests written
9. Database schema generated correctly
10. Integration test passes

## Business Rules to Preserve
[List all business rules from legacy entity]

[Continue with Technical Implementation, Testing, Rollback, DoD]
```

### Phase 3: Repository Layer (8 stories remaining)

**Template:** Create based on Phase 2 entities

**Repositories to Create:**

1. **HMS-REP-002: Patient Repository**
```java
public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByEmail(String email);
    Optional<Patient> findByPhone(String phone);
    List<Patient> findByBloodGroup(BloodGroup bloodGroup);
    @Query("SELECT p FROM Patient p WHERE LOWER(p.firstName) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Patient> searchByName(@Param("name") String name);
}
```

2. **HMS-REP-003: Drug Repository**
```java
public interface DrugRepository extends JpaRepository<Drug, Long> {
    List<Drug> findByNameContainingIgnoreCase(String name);
    List<Drug> findByQuantityLessThan(Integer quantity);
    @Query("SELECT d FROM Drug d WHERE d.expiryDate < :date")
    List<Drug> findExpiredDrugs(@Param("date") LocalDate date);
}
```

**Pattern:**
- List all custom query methods needed
- Include query derivation examples
- Include @Query examples for complex queries
- Acceptance criteria: Test each query method
- Include @DataJpaTest examples

### Phase 4: Service Layer (28 stories remaining)

**Template:** HMS-SVC-001 (Employee Management Service) - 825 lines

**Services to Create:**

**Employee Module (4 stories):**
- HMS-SVC-002: Employee Create Operation (extract from AdminListener.addEmployee)
- HMS-SVC-003: Employee Update Operation (extract from AdminListener.updateEmployee)
- HMS-SVC-004: Employee Delete Operation (extract from AdminListener.deleteEmployee)
- HMS-SVC-005: Employee Search Operation (extract from HospitalService.getEmployees)

**Patient Module (5 stories):**
- HMS-SVC-006: Patient Management Service (extract from ReceptionListener.addpatient)
- HMS-SVC-007: Patient Create Operation
- HMS-SVC-008: Patient Update Operation
- HMS-SVC-009: Patient Delete Operation
- HMS-SVC-010: Patient Search Operation

**Pharmacy Module (7 stories):**
- HMS-SVC-011: Pharmacy Service
- HMS-SVC-012: Drug Inventory Management (extract from PharmatiestListener.addDrug)
- HMS-SVC-013: Drug Sales Processing (extract from PharmatiestListener.sellDrug)
- HMS-SVC-014: Stock Alert System (extract from sellDrug stock checking logic)
- HMS-SVC-015: Clinical Service
- HMS-SVC-016: Disease Tracking (extract from DoctorListener.addDiesease)
- HMS-SVC-017: Doctor Functionality

**Key Elements for Each Service Story:**
1. **Current State:** Show legacy Listener code (200-300 lines)
2. **Target State:** Show Spring @Service class with:
   - Constructor injection
   - @Transactional
   - Clear method signatures
   - DTO parameters (not HttpServletRequest)
3. **Acceptance Criteria:** 10-15 criteria in Given-When-Then format
4. **Business Rules:** Extract from legacy code
5. **Testing:** Show 5-7 unit tests with Mockito
6. **Rollback Plan:** How to revert to Listener

**Critical Business Logic to Preserve:**

From **PharmatiestListener.sellDrug** (lines 150-250):
```java
// Stock validation
if (drug.getQuantity() < quantitySold) {
    throw new InsufficientStockException();
}

// Decrement quantity
drug.setQuantity(drug.getQuantity() - quantitySold);

// Low stock alert
if (drug.getQuantity() <= 50) {
    logger.warn("Low stock alert for drug: " + drug.getName());
}
```

From **ReceptionListener.bookBed** (lines 100-180):
```java
// Check bed availability
if (room.getAvailableBeds() <= 0) {
    throw new NoBedAvailableException();
}

// Decrement available beds
room.setAvailableBeds(room.getAvailableBeds() - 1);

// Create booking
BookBed booking = new BookBed();
booking.setPatient(patient);
booking.setRoom(room);
booking.setBookingStatus(false); // Unpaid
booking.setBookingDate(new Date());
```

From **AccountancyListener.checkedPatientFees** (lines 50-120):
```java
// Toggle payment status
booking.setBookingStatus(!booking.getBookingStatus());

// If paid, release bed
if (booking.getBookingStatus()) {
    Room room = booking.getRoom();
    room.setAvailableBeds(room.getAvailableBeds() + 1);
}
```

### Phase 5: Security (10 stories)

**Stories:**
1. HMS-SEC-001: Spring Security Setup
2. HMS-SEC-002: JWT Token Generation
3. HMS-SEC-003: JWT Token Validation
4. HMS-SEC-004: UserDetailsService Implementation
5. HMS-SEC-005: Password Encryption
6. HMS-SEC-006: Role-Based Authorization
7. HMS-SEC-007: Security Filter Chain
8. HMS-SEC-008: Login Endpoint
9. HMS-SEC-009: Token Refresh Endpoint
10. HMS-SEC-010: Security Testing

**Key Points:**
- Replace session-based auth with JWT
- Preserve role hierarchy: Admin > Doctor > Nurse > Pharmacist > Receptionist > Accountant
- Legacy password encryption (PasswordEncryption.encrypt) → BCrypt
- Login checks both email AND username (legacy requirement)

### Phase 6: REST API (37 stories)

**Pattern:** One story per endpoint

**Example: HMS-API-001: Create Employee API**

```markdown
# HMS-API-001: Create Employee API

## Story Information
- **Story ID:** HMS-API-001
- **Title:** POST /api/v1/employees - Create Employee Endpoint
- **Phase:** 6 (REST API)
- **Priority:** Critical
- **Dependencies:** HMS-SVC-001 (Employee Service), HMS-SEC-001 (Security)

## Description
As a frontend developer, I want a REST endpoint to create employees, so that I can submit employee data from the UI and receive JSON responses.

## Current State
Legacy: Servlet POST to /Process?action=AddEmployee
Returns: JSP redirect (empmgmt.jsp?add=true)

## Target State
```java
@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeManagementService employeeService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EmployeeDTO> createEmployee(
            @Valid @RequestBody CreateEmployeeRequest request) {
        EmployeeDTO created = employeeService.createEmployee(request, getCurrentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
```

## Acceptance Criteria
1. **201 Created** on success with EmployeeDTO in body
2. **400 Bad Request** on validation failure with error details
3. **401 Unauthorized** if no JWT token
4. **403 Forbidden** if not ADMIN role
5. **409 Conflict** if email/username already exists
6. Request body validated automatically
7. Response includes Location header with new employee URL
8. OpenAPI documentation generated
9. Integration test passes
10. Postman collection updated

## Testing
```java
@SpringBootTest
@AutoConfigureMockMvc
class EmployeeControllerIntegrationTest {

    @Test
    @WithMockUser(roles = "ADMIN")
    void createEmployee_WithValidData_Returns201() {
        // Test implementation
    }

    @Test
    void createEmployee_WithoutAuth_Returns401() {
        // Test implementation
    }
}
```
```

**Endpoint Mapping:**

| Legacy Action | New Endpoint | Method | Story ID |
|---------------|--------------|--------|----------|
| AddEmployee | POST /api/v1/employees | POST | HMS-API-001 |
| UpdateEmployee | PUT /api/v1/employees/{id} | PUT | HMS-API-002 |
| deleteEmployee | DELETE /api/v1/employees/{id} | DELETE | HMS-API-003 |
| SearchEmployee | GET /api/v1/employees?q={query} | GET | HMS-API-006 |
| AddPatient | POST /api/v1/patients | POST | HMS-API-008 |
| BookBed | POST /api/v1/bookings | POST | HMS-API-026 |
| SellDrug | POST /api/v1/drugs/sales | POST | HMS-API-018 |
| ComposeEmail | POST /api/v1/messages | POST | HMS-API-032 |

### Phase 7A: Frontend Thymeleaf (15 stories)

**Stories:** Migrate 45 JSP files to Thymeleaf templates

**Example: HMS-FE-TH-003: Admin Dashboard**

```markdown
# HMS-FE-TH-003: Admin Dashboard

## Current State
`webapp/admin/dashboard.jsp` (200 lines)
- Scriptlets with Java code
- Manual session checking
- Inline SQL queries
- No templating

## Target State
`templates/admin/dashboard.html` (Thymeleaf)

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org"
      xmlns:sec="http://www.thymeleaf.org/extras/spring-security">
<head>
    <title>Admin Dashboard</title>
</head>
<body>
    <div th:replace="~{fragments/header :: header}"></div>

    <div class="dashboard">
        <h1>Welcome, <span th:text="${employee.firstName}">Admin</span>!</h1>

        <div class="stats">
            <div class="stat-card">
                <h3>Total Employees</h3>
                <p th:text="${stats.totalEmployees}">0</p>
            </div>
            <!-- More stat cards -->
        </div>
    </div>

    <div th:replace="~{fragments/footer :: footer}"></div>
</body>
</html>
```

**Controller:**
```java
@Controller
@RequestMapping("/admin")
public class AdminDashboardController {

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public String dashboard(Model model) {
        DashboardStats stats = dashboardService.getAdminStats();
        model.addAttribute("stats", stats);
        return "admin/dashboard";
    }
}
```
```

### Phase 7B: Frontend React (29 stories)

**Alternative to Thymeleaf - Modern SPA**

Generate React components for each JSP page.

### Phase 8: Reporting (6 stories)

Integrate JasperReports with Spring Boot for PDF generation.

### Phase 9: Testing (14 stories)

Comprehensive test coverage stories.

### Phase 10: DevOps (10 stories)

Containerization, monitoring, CI/CD enhancement.

### Phase 11: Go-Live (16 stories)

UAT, deployment, and launch support.

## Quick Start Commands

### Generate a Single Story

```bash
# Copy template
cp docs/stories/04-service-layer/HMS-SVC-001-employee-management-service.md \
   docs/stories/04-service-layer/HMS-SVC-006-patient-management-service.md

# Edit with search/replace
# Employee → Patient
# AdminListener → ReceptionListener
# etc.
```

### Batch Generate Domain Model Stories

```bash
cd docs/stories/02-domain-model

for entity in Patient Doctor Drug Room BookBed Disease Message; do
  cp HMS-DOM-001-employee-entity-migration.md \
     HMS-DOM-$(printf "%03d" $i)-${entity,,}-entity-migration.md
  # Edit file with entity-specific details
  ((i++))
done
```

## Quality Checklist for Each Story

When creating a story, ensure it has:

- [ ] **Story ID** in correct format (HMS-XXX-###)
- [ ] **Title** is clear and descriptive
- [ ] **Dependencies** list all prerequisite stories
- [ ] **Current State** shows actual legacy code
- [ ] **Target State** shows realistic new code
- [ ] **10+ Acceptance Criteria** in Given-When-Then format
- [ ] **Business Rules** extracted from legacy code
- [ ] **5+ Unit Test examples** with actual assertions
- [ ] **Integration test** example (if applicable)
- [ ] **Rollback Plan** with clear steps
- [ ] **Definition of Done** checklist

## Story Review Process

1. **Self-Review:** Check against quality checklist
2. **Peer Review:** Have another developer review
3. **Tech Lead Approval:** Get sign-off before implementation
4. **Update Catalog:** Mark story as ready in 00-MIGRATION-STORY-CATALOG.md

## Tracking Progress

Update this file as you generate stories:

**Phase 2:** 1/25 complete (4% done)
**Phase 3:** 0/9 complete (0% done)
**Phase 4:** 1/29 complete (3% done)
**Phase 5:** 0/10 complete (0% done)
**Phase 6:** 0/37 complete (0% done)
**Phase 7A:** 0/15 complete (0% done)
**Phase 7B:** 0/29 complete (0% done)
**Phase 8:** 0/6 complete (0% done)
**Phase 9:** 0/14 complete (0% done)
**Phase 10:** 0/10 complete (0% done)
**Phase 11:** 0/16 complete (0% done)

**Overall Progress:** 13/179 stories (7% complete)

## Recommended Generation Order

1. **Week 1-2:** Complete Phase 2 (Domain Model) - 25 stories
2. **Week 3:** Complete Phase 3 (Repository) - 9 stories
3. **Week 4-6:** Complete Phase 4 (Service Layer) - 29 stories
4. **Week 7:** Complete Phase 5 (Security) - 10 stories
5. **Week 8-10:** Complete Phase 6 (REST API) - 37 stories
6. **Week 11-12:** Complete Phase 7 (Frontend) - 15-29 stories
7. **Week 13:** Complete Phase 8 (Reporting) - 6 stories
8. **Week 14-15:** Complete Phase 9 (Testing) - 14 stories
9. **Week 16:** Complete Phase 10 (DevOps) - 10 stories
10. **Week 17-18:** Complete Phase 11 (Go-Live) - 16 stories

## Getting Help

If you need assistance generating stories:

1. **Review existing templates:** HMS-SVC-001 is the gold standard
2. **Refer to legacy code:** Extract business rules from actual implementations
3. **Use Claude Code:** Provide context and ask for story generation
4. **Ask tech lead:** For clarification on business rules or dependencies

## Automation Opportunities

Consider automating repetitive aspects:

1. **Entity stories:** All follow same pattern, differ only in fields
2. **Repository stories:** Generated from entity definitions
3. **CRUD endpoints:** Follow consistent pattern
4. **Test scaffolding:** Can be templated

## Success Criteria

Story generation is complete when:
- [ ] All 179-193 story files exist
- [ ] Each story passes quality checklist
- [ ] All stories reviewed by tech lead
- [ ] Catalog updated with completion status
- [ ] Team can begin implementation immediately

---

**Last Updated:** 2025-01-09
**Version:** 1.0
**Status:** In Progress (7% complete)
