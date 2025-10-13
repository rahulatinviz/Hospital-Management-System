# HMS-TST-009: Service Layer Unit Tests

## Story Information

- **Story ID:** HMS-TST-009
- **Title:** Comprehensive Service Layer Unit Testing
- **Module:** Testing - Service Layer
- **Phase:** 9 (Testing)
- **Priority:** CRITICAL
- **Estimated Effort:** 16 hours
- **Dependencies:**
  - HMS-TST-007 (Unit Test Coverage Strategy)
  - HMS-SVC-001 through HMS-SVC-029 (All Service Stories)

## User Story

**As a** Backend Developer
**I want** comprehensive unit tests for all service layer classes
**So that** I can verify business logic, validation rules, and transaction behavior without external dependencies

## Target: 90%+ Service Layer Coverage

### Services to Test (29 Total)

**Employee Module (5 services):**
- EmployeeManagementService
- EmployeeSearchService
- PasswordManagementService
- QualificationService
- WorkExperienceService

**Patient Module (5 services):**
- PatientManagementService
- PatientSearchService
- NextOfKinService
- PatientHistoryService
- PatientBillingService

**Pharmacy Module (7 services):**
- DrugManagementService
- DrugSaleService
- DrugInventoryService
- StockAlertService
- DrugInvoiceService
- PharmacyReportService
- DrugExpiryService

**Clinical Module (3 services):**
- DiseaseManagementService
- DiagnosisService
- ClinicalReportService

**Bed Management (3 services):**
- BedBookingService
- BedAvailabilityService
- BookingPaymentService

**Billing (2 services):**
- BillingService
- FeeCalculationService

**Messaging (2 services):**
- MessageService
- NotificationService

**Room Management (2 services):**
- RoomManagementService
- RoomTypeService

## Acceptance Criteria

### 1. Test All Public Methods

**GIVEN** any service class
**WHEN** I write unit tests
**THEN** I must test:
- All public methods (100% coverage)
- Happy path scenarios
- Error scenarios (all exception types)
- Edge cases (null, empty, boundary values)
- Business rule validation
- Transaction behavior

### 2. Mock All Dependencies

**GIVEN** a service under test
**WHEN** I set up the test
**THEN** I must:
- Use `@ExtendWith(MockitoExtension.class)`
- Mock all repositories with `@Mock`
- Mock all external services with `@Mock`
- Use `@InjectMocks` for service under test
- Never use real database or HTTP calls

### 3. Verify Critical Business Rules

**GIVEN** EmployeeManagementService
**WHEN** I test createEmployee()
**THEN** I must verify:
- Email uniqueness check (`existsByEmail()`)
- Password encryption (`passwordEncoder.encode()`)
- Join date auto-set (LocalDateTime.now())
- Cascade save to qualifications/work experiences
- Audit logging
- Exception handling

**GIVEN** DrugSaleService
**WHEN** I test sellDrug()
**THEN** I must verify:
- Stock validation (quantity sold <= available)
- Stock decrement after sale
- Low stock alert when quantity <= 50
- Transaction rollback on error
- SelledDrug record creation

**GIVEN** BedBookingService
**WHEN** I test bookBed()
**THEN** I must verify:
- Bed availability check (availableBeds > 0)
- Available beds decrement
- Booking status set to false (unpaid)
- Booking date auto-set
- Exception when no beds available

### 4. Test Exception Scenarios

**GIVEN** any service method
**WHEN** I test error conditions
**THEN** I must test:
- `DuplicateResourceException` for unique constraint violations
- `ResourceNotFoundException` for missing entities
- `InsufficientStockException` for pharmacy stock issues
- `BusinessRuleViolationException` for business logic violations
- `IllegalArgumentException` for invalid input
- `NullPointerException` prevention

### 5. Test Transaction Behavior

**GIVEN** a service method marked `@Transactional`
**WHEN** an error occurs midway
**THEN** I must verify:
- All database changes rolled back
- No partial commits
- Exceptions propagated correctly

### 6. Use AssertJ for All Assertions

**GIVEN** test assertions
**WHEN** I write them
**THEN** I must use AssertJ fluent syntax:

```java
assertThat(result)
    .isNotNull()
    .extracting(EmployeeDTO::getEmail)
    .isEqualTo("test@hospital.com");

assertThat(employees)
    .hasSize(3)
    .extracting(Employee::getEmail)
    .containsExactlyInAnyOrder("emp1@test.com", "emp2@test.com", "emp3@test.com");

assertThatThrownBy(() -> service.createEmployee(invalidRequest))
    .isInstanceOf(DuplicateResourceException.class)
    .hasMessageContaining("already exists");
```

### 7. Verify Mock Interactions

**GIVEN** a service test
**WHEN** I assert behavior
**THEN** I must verify important interactions:

```java
verify(employeeRepository).existsByEmail("test@hospital.com");
verify(passwordEncoder).encode("password123");
verify(employeeRepository).save(any(Employee.class));
verify(auditLogger).logEmployeeCreated(eq(1L), eq("admin"));
verifyNoMoreInteractions(employeeRepository);
```

### 8. Test Data Builders

**GIVEN** complex test data requirements
**WHEN** I create test objects
**THEN** I must use builder pattern:

```java
public class ServiceTestDataBuilder {

    public static CreateEmployeeRequest validEmployeeRequest() {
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

### 9. Test Naming Convention

**GIVEN** test method names
**WHEN** I write tests
**THEN** I must follow:
- Format: `methodName_condition_expectedBehavior()`
- Examples:
  - `createEmployee_WithValidData_ShouldSucceed()`
  - `createEmployee_WithDuplicateEmail_ShouldThrowDuplicateResourceException()`
  - `sellDrug_WithInsufficientStock_ShouldThrowInsufficientStockException()`
  - `bookBed_WhenNoBedsAvailable_ShouldThrowBusinessRuleViolationException()`

### 10. Coverage Target: 90%+

**GIVEN** service layer tests complete
**WHEN** I run Jacoco coverage
**THEN** I must achieve:
- Overall service layer coverage >= 90%
- Each service class >= 85%
- All public methods tested
- Build fails if below threshold

## Test Implementation Examples

### Example 1: EmployeeManagementService Test

```java
@ExtendWith(MockitoExtension.class)
class EmployeeManagementServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmployeeMapper employeeMapper;

    @Mock
    private AuditLogger auditLogger;

    @InjectMocks
    private EmployeeManagementService employeeManagementService;

    @Test
    void createEmployee_WithValidData_ShouldSucceed() {
        // Arrange
        CreateEmployeeRequest request = ServiceTestDataBuilder.validEmployeeRequest();
        Category category = new Category();
        category.setId(1L);

        when(employeeRepository.existsByEmail(anyString())).thenReturn(false);
        when(employeeRepository.existsByUsername(anyString())).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$encodedPassword");

        Doctor savedDoctor = new Doctor();
        savedDoctor.setId(1L);
        savedDoctor.setEmail("john.doe@hospital.com");
        when(employeeRepository.save(any(Employee.class))).thenReturn(savedDoctor);

        EmployeeDTO expectedDTO = new EmployeeDTO();
        expectedDTO.setId(1L);
        when(employeeMapper.toDTO(any(Employee.class))).thenReturn(expectedDTO);

        // Act
        EmployeeDTO result = employeeManagementService.createEmployee(request, "admin");

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);

        verify(employeeRepository).existsByEmail("john.doe@hospital.com");
        verify(employeeRepository).existsByUsername("johndoe");
        verify(categoryRepository).findById(1L);
        verify(passwordEncoder).encode("SecurePass123");
        verify(employeeRepository).save(argThat(emp ->
            emp instanceof Doctor &&
            emp.getPassword().equals("$2a$10$encodedPassword")
        ));
        verify(auditLogger).logEmployeeCreated(1L, "admin");
    }

    @Test
    void createEmployee_WithDuplicateEmail_ShouldThrowDuplicateResourceException() {
        // Arrange
        CreateEmployeeRequest request = ServiceTestDataBuilder.validEmployeeRequest();
        when(employeeRepository.existsByEmail("john.doe@hospital.com")).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> employeeManagementService.createEmployee(request, "admin"))
            .isInstanceOf(DuplicateResourceException.class)
            .hasMessageContaining("Employee already exists with email");

        verify(employeeRepository).existsByEmail("john.doe@hospital.com");
        verify(employeeRepository, never()).save(any());
        verify(auditLogger, never()).logEmployeeCreated(anyLong(), anyString());
    }

    @Test
    void createEmployee_WithInvalidCategory_ShouldThrowResourceNotFoundException() {
        // Arrange
        CreateEmployeeRequest request = ServiceTestDataBuilder.validEmployeeRequest();
        when(employeeRepository.existsByEmail(anyString())).thenReturn(false);
        when(employeeRepository.existsByUsername(anyString())).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> employeeManagementService.createEmployee(request, "admin"))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("Category not found");

        verify(categoryRepository).findById(1L);
        verify(employeeRepository, never()).save(any());
    }
}
```

### Example 2: DrugSaleService Test (Business Rules)

```java
@ExtendWith(MockitoExtension.class)
class DrugSaleServiceTest {

    @Mock
    private DrugRepository drugRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private SelledDrugRepository selledDrugRepository;

    @Mock
    private StockAlertService stockAlertService;

    @InjectMocks
    private DrugSaleService drugSaleService;

    @Test
    void sellDrug_WithSufficientStock_ShouldSucceed() {
        // Arrange
        SellDrugRequest request = SellDrugRequest.builder()
            .drugId(1L)
            .patientId(1L)
            .quantitySold(10)
            .build();

        Drug drug = new Drug();
        drug.setId(1L);
        drug.setQuantity(100);
        drug.setName("Aspirin");

        Patient patient = new Patient();
        patient.setPatientId(1L);

        when(drugRepository.findById(1L)).thenReturn(Optional.of(drug));
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(selledDrugRepository.save(any(SelledDrug.class))).thenReturn(new SelledDrug());

        // Act
        drugSaleService.sellDrug(request, "pharmacist1");

        // Assert
        assertThat(drug.getQuantity()).isEqualTo(90); // 100 - 10

        verify(drugRepository).findById(1L);
        verify(patientRepository).findById(1L);
        verify(selledDrugRepository).save(argThat(sd ->
            sd.getQuantity() == 10 &&
            sd.getDrug().getId().equals(1L) &&
            sd.getPatient().getPatientId().equals(1L)
        ));
        verify(drugRepository).save(drug);
        verify(stockAlertService, never()).sendLowStockAlert(any()); // 90 > 50
    }

    @Test
    void sellDrug_WithInsufficientStock_ShouldThrowException() {
        // Arrange
        SellDrugRequest request = SellDrugRequest.builder()
            .drugId(1L)
            .patientId(1L)
            .quantitySold(150)
            .build();

        Drug drug = new Drug();
        drug.setId(1L);
        drug.setQuantity(100);

        when(drugRepository.findById(1L)).thenReturn(Optional.of(drug));

        // Act & Assert
        assertThatThrownBy(() -> drugSaleService.sellDrug(request, "pharmacist1"))
            .isInstanceOf(InsufficientStockException.class)
            .hasMessageContaining("Insufficient stock");

        verify(drugRepository).findById(1L);
        verify(selledDrugRepository, never()).save(any());
        verify(drugRepository, never()).save(any());
    }

    @Test
    void sellDrug_ResultingInLowStock_ShouldTriggerAlert() {
        // Arrange
        SellDrugRequest request = SellDrugRequest.builder()
            .drugId(1L)
            .patientId(1L)
            .quantitySold(55)
            .build();

        Drug drug = new Drug();
        drug.setId(1L);
        drug.setQuantity(60); // After sale: 60 - 55 = 5
        drug.setName("Aspirin");

        Patient patient = new Patient();
        patient.setPatientId(1L);

        when(drugRepository.findById(1L)).thenReturn(Optional.of(drug));
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(selledDrugRepository.save(any())).thenReturn(new SelledDrug());

        // Act
        drugSaleService.sellDrug(request, "pharmacist1");

        // Assert
        assertThat(drug.getQuantity()).isEqualTo(5);
        verify(stockAlertService).sendLowStockAlert(drug); // 5 <= 50
    }
}
```

### Example 3: BedBookingService Test

```java
@ExtendWith(MockitoExtension.class)
class BedBookingServiceTest {

    @Mock
    private BookBedRepository bookBedRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private PatientRepository patientRepository;

    @InjectMocks
    private BedBookingService bedBookingService;

    @Test
    void bookBed_WithAvailableBeds_ShouldSucceed() {
        // Arrange
        BookBedRequest request = new BookBedRequest();
        request.setRoomId(1L);
        request.setPatientId(1L);

        Room room = new Room();
        room.setId(1L);
        room.setAvailableBeds(5);

        Patient patient = new Patient();
        patient.setPatientId(1L);

        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(bookBedRepository.save(any(BookBed.class))).thenReturn(new BookBed());

        // Act
        bedBookingService.bookBed(request, "receptionist1");

        // Assert
        assertThat(room.getAvailableBeds()).isEqualTo(4); // Decremented

        verify(bookBedRepository).save(argThat(booking ->
            booking.getBookingStatus() == false && // unpaid
            booking.getRoom().getId().equals(1L) &&
            booking.getPatient().getPatientId().equals(1L)
        ));
        verify(roomRepository).save(room);
    }

    @Test
    void bookBed_WithNoAvailableBeds_ShouldThrowException() {
        // Arrange
        BookBedRequest request = new BookBedRequest();
        request.setRoomId(1L);
        request.setPatientId(1L);

        Room room = new Room();
        room.setId(1L);
        room.setAvailableBeds(0); // No beds available

        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));

        // Act & Assert
        assertThatThrownBy(() -> bedBookingService.bookBed(request, "receptionist1"))
            .isInstanceOf(BusinessRuleViolationException.class)
            .hasMessageContaining("No beds available");

        verify(roomRepository).findById(1L);
        verify(bookBedRepository, never()).save(any());
        verify(roomRepository, never()).save(any());
    }
}
```

## Business Rules Test Matrix

| Service | Business Rule | Test Method |
|---------|--------------|-------------|
| EmployeeManagementService | Email must be unique | `createEmployee_WithDuplicateEmail_ShouldThrowException()` |
| EmployeeManagementService | Password must be encrypted | `createEmployee_ShouldEncryptPassword()` |
| EmployeeManagementService | Join date auto-set | `createEmployee_ShouldSetJoinDateToNow()` |
| DrugSaleService | Quantity sold <= available | `sellDrug_WithInsufficientStock_ShouldThrowException()` |
| DrugSaleService | Stock alert at 50 units | `sellDrug_ResultingInLowStock_ShouldTriggerAlert()` |
| DrugSaleService | Stock decrement on sale | `sellDrug_ShouldDecrementDrugQuantity()` |
| BedBookingService | Available beds > 0 | `bookBed_WithNoAvailableBeds_ShouldThrowException()` |
| BedBookingService | Beds decrement on booking | `bookBed_ShouldDecrementAvailableBeds()` |
| BedBookingService | Booking status = unpaid | `bookBed_ShouldSetBookingStatusToFalse()` |
| BillingService | Payment toggles status | `checkFees_ShouldToggleBookingStatus()` |
| BillingService | Bed released when paid | `checkFees_WhenPaid_ShouldReleaseBed()` |

## Definition of Done

- [ ] All 29 service classes have comprehensive unit tests
- [ ] Each service has 10-20 test methods
- [ ] All public methods tested (100% coverage)
- [ ] All business rules verified with tests
- [ ] All exception scenarios tested
- [ ] All mock interactions verified
- [ ] AssertJ used for all assertions
- [ ] Test naming conventions followed
- [ ] Test data builders created
- [ ] Service layer coverage >= 90%
- [ ] All tests pass in CI/CD pipeline
- [ ] Build fails if coverage < 90%
- [ ] No real database or HTTP calls in tests
- [ ] Test execution time < 60 seconds

---

**Story Status:** READY FOR IMPLEMENTATION
**Created:** 2025-01-13
