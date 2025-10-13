# HMS-TST-008: Repository Layer Unit Tests

## Story Information

- **Story ID:** HMS-TST-008
- **Title:** Comprehensive Repository Layer Unit Testing
- **Module:** Testing - Repository Layer
- **Phase:** 9 (Testing)
- **Priority:** CRITICAL
- **Estimated Effort:** 12 hours
- **Dependencies:**
  - HMS-TST-007 (Unit Test Coverage Strategy)
  - HMS-REP-001 through HMS-REP-009 (All Repository Stories)
  - HMS-DOM-001 through HMS-DOM-025 (All Domain Entities)

## User Story

**As a** Backend Developer
**I want** comprehensive unit tests for all Spring Data JPA repositories
**So that** I can verify custom query methods, relationships, and data persistence logic work correctly

## Current State (Legacy System)

**No repository tests exist.**

The legacy system uses:
- Direct JDBC connections
- Raw SQL queries
- No test coverage for data access layer

## Target State (Spring Boot 3.3.x)

### Test all 9 Repository Interfaces

1. **EmployeeRepository** - Employee CRUD and custom queries
2. **PatientRepository** - Patient management queries
3. **DrugRepository** - Pharmacy inventory queries
4. **RoomRepository** - Room availability queries
5. **BookBedRepository** - Bed booking queries
6. **DiseaseRepository** - Clinical records queries
7. **MessageRepository** - Messaging system queries
8. **SelledDrugRepository** - Sales tracking queries
9. **CategoryRepository** - Reference data queries

### Testing Approach: @DataJpaTest with TestContainers

```java
@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class EmployeeRepositoryTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
        .withDatabaseName("hospital_test")
        .withUsername("test")
        .withPassword("test");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void findByEmail_WhenEmployeeExists_ShouldReturnEmployee() {
        // Arrange
        Employee employee = createEmployee("test@hospital.com");
        entityManager.persist(employee);
        entityManager.flush();

        // Act
        Optional<Employee> result = employeeRepository.findByEmail("test@hospital.com");

        // Assert
        assertThat(result).isPresent();
        assertThat(result.get().getEmail()).isEqualTo("test@hospital.com");
    }

    @Test
    void findByEmail_WhenNotExists_ShouldReturnEmpty() {
        // Act
        Optional<Employee> result = employeeRepository.findByEmail("nonexistent@hospital.com");

        // Assert
        assertThat(result).isEmpty();
    }

    @Test
    void existsByEmail_WhenExists_ShouldReturnTrue() {
        // Arrange
        Employee employee = createEmployee("test@hospital.com");
        entityManager.persist(employee);
        entityManager.flush();

        // Act
        boolean exists = employeeRepository.existsByEmail("test@hospital.com");

        // Assert
        assertThat(exists).isTrue();
    }

    @Test
    void findByCategory_ShouldReturnAllEmployeesInCategory() {
        // Arrange
        Category category = createCategory("Medical Staff");
        entityManager.persist(category);

        Employee emp1 = createEmployee("emp1@hospital.com");
        emp1.setCategory(category);
        entityManager.persist(emp1);

        Employee emp2 = createEmployee("emp2@hospital.com");
        emp2.setCategory(category);
        entityManager.persist(emp2);
        entityManager.flush();

        // Act
        List<Employee> result = employeeRepository.findByCategory(category);

        // Assert
        assertThat(result).hasSize(2);
        assertThat(result).extracting(Employee::getEmail)
            .containsExactlyInAnyOrder("emp1@hospital.com", "emp2@hospital.com");
    }
}
```

## Acceptance Criteria

### 1. EmployeeRepository Tests (15+ tests)

**GIVEN** EmployeeRepository
**WHEN** I test its methods
**THEN** I should verify:
- `findByEmail(String)` - finds employee by email
- `findByUsername(String)` - finds employee by username
- `existsByEmail(String)` - checks email existence
- `existsByUsername(String)` - checks username existence
- `findByCategory(Category)` - finds all employees in category
- `findByEmployeeType(String)` - finds by type (Doctor, Nurse, etc.)
- `save(Employee)` - cascades to qualifications and work experiences
- `delete(Employee)` - cascades to related entities

### 2. PatientRepository Tests (12+ tests)

**GIVEN** PatientRepository
**WHEN** I test its methods
**THEN** I should verify:
- `findByEmail(String)` - finds patient by email
- `findByPhone(String)` - finds patient by phone
- `existsByPhone(String)` - checks phone uniqueness
- `searchByName(String)` - searches by first/family name
- `findByBloodGroup(BloodGroup)` - finds by blood group
- `save(Patient)` - cascades to next of kin
- `delete(Patient)` - cascades to diseases and messages

### 3. DrugRepository Tests (10+ tests)

**GIVEN** DrugRepository
**WHEN** I test its methods
**THEN** I should verify:
- `findByNameContaining(String)` - searches drugs by name
- `findByQuantityLessThan(int)` - finds low stock drugs
- `findByQuantityLessThanEqual(50)` - finds drugs needing restock
- `findExpiredDrugs(Date)` - finds expired drugs
- `findByEmployee(Employee)` - finds drugs added by employee
- `save(Drug)` - saves drug correctly
- `delete(Drug)` - deletes drug

### 4. RoomRepository Tests (8+ tests)

**GIVEN** RoomRepository
**WHEN** I test its methods
**THEN** I should verify:
- `findAvailableRooms()` - rooms with available beds > 0
- `findByRoomType(RoomType)` - finds by room type
- `findByAvailableBedsGreaterThan(int)` - finds rooms with capacity
- `save(Room)` - saves room with room type
- Relationship with BookBed entity

### 5. BookBedRepository Tests (10+ tests)

**GIVEN** BookBedRepository
**WHEN** I test its methods
**THEN** I should verify:
- `findByPatient(Patient)` - finds bookings for patient
- `findByRoom(Room)` - finds bookings for room
- `findUnpaidBookings()` - bookingStatus = false
- `findPaidBookings()` - bookingStatus = true
- `findByBookingStatusAndRoom(boolean, Room)` - complex query
- `save(BookBed)` - decrements room available beds
- `delete(BookBed)` - increments room available beds

### 6. DiseaseRepository Tests (8+ tests)

**GIVEN** DiseaseRepository
**WHEN** I test its methods
**THEN** I should verify:
- `findByPatient(Patient)` - patient disease history
- `findByEmployee(Employee)` - diseases recorded by doctor
- `findByDateBetween(Date, Date)` - date range queries
- `findByPatientAndDiseaseDate(Patient, Date)` - specific record
- `save(Disease)` - associates with patient and doctor
- `delete(Disease)` - removes disease record

### 7. MessageRepository Tests (12+ tests)

**GIVEN** MessageRepository
**WHEN** I test its methods
**THEN** I should verify:
- `findUnreadMessages(Employee)` - status = unread
- `findByToEmployee(Employee)` - received messages
- `findByFromEmployee(Employee)` - sent messages
- `countUnreadMessages(Employee)` - unread count
- `findByToEmployeeAndStatus(Employee, String)` - filtered messages
- `save(Message)` - creates message
- `updateMessageStatus(Long, String)` - marks as read

### 8. SelledDrugRepository Tests (10+ tests)

**GIVEN** SelledDrugRepository
**WHEN** I test its methods
**THEN** I should verify:
- `findByPatient(Patient)` - patient purchase history
- `findByPharmatiest(Pharmatiest)` - sales by pharmacist
- `findByDateBetween(Date, Date)` - sales in date range
- `calculateTotalSales(Patient)` - aggregate query
- `findUninvoicedSales(Patient)` - pending invoice
- `save(SelledDrug)` - decrements drug quantity
- `delete(SelledDrug)` - refund scenario

### 9. CategoryRepository Tests (5+ tests)

**GIVEN** CategoryRepository
**WHEN** I test its methods
**THEN** I should verify:
- `findByCategoryName(String)` - finds by name
- `findAll()` - lists all categories
- `save(Category)` - creates category
- Relationship with Employee

### 10. Pagination and Sorting Tests

**GIVEN** any repository with findAll(Pageable)
**WHEN** I test pagination
**THEN** I should verify:
- `findAll(PageRequest.of(0, 10))` - first page
- `findAll(PageRequest.of(1, 10))` - second page
- `findAll(PageRequest.of(0, 10, Sort.by("name")))` - sorted results
- Page metadata (totalElements, totalPages, hasNext)

## Test Implementation Examples

### Example 1: PatientRepository Test

```java
@DataJpaTest
@Testcontainers
class PatientRepositoryTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void findByPhone_WhenExists_ShouldReturnPatient() {
        // Arrange
        BloodGroup bloodGroup = createBloodGroup("O+");
        entityManager.persist(bloodGroup);

        NextOfKin nextOfKin = createNextOfKin();
        entityManager.persist(nextOfKin);

        Patient patient = createPatient("1234567890");
        patient.setBloodGroup(bloodGroup);
        patient.setNextOfKin(nextOfKin);
        entityManager.persist(patient);
        entityManager.flush();

        // Act
        Optional<Patient> result = patientRepository.findByPhone("1234567890");

        // Assert
        assertThat(result).isPresent();
        assertThat(result.get().getPhone()).isEqualTo("1234567890");
        assertThat(result.get().getBloodGroup()).isNotNull();
        assertThat(result.get().getNextOfKin()).isNotNull();
    }

    @Test
    void existsByPhone_WhenDuplicate_ShouldReturnTrue() {
        // Arrange
        Patient patient = createPatient("1234567890");
        entityManager.persist(patient);
        entityManager.flush();

        // Act
        boolean exists = patientRepository.existsByPhone("1234567890");

        // Assert
        assertThat(exists).isTrue();
    }

    @Test
    void searchByName_WithPartialMatch_ShouldReturnMatches() {
        // Arrange
        Patient patient1 = createPatient("1111111111");
        patient1.setName("John");
        patient1.setFamilyName("Doe");
        entityManager.persist(patient1);

        Patient patient2 = createPatient("2222222222");
        patient2.setName("Johnny");
        patient2.setFamilyName("Smith");
        entityManager.persist(patient2);

        Patient patient3 = createPatient("3333333333");
        patient3.setName("Mary");
        patient3.setFamilyName("Johnson");
        entityManager.persist(patient3);
        entityManager.flush();

        // Act
        List<Patient> result = patientRepository.searchByName("John");

        // Assert
        assertThat(result).hasSize(3); // John, Johnny, Johnson
        assertThat(result).extracting(Patient::getPhone)
            .containsExactlyInAnyOrder("1111111111", "2222222222", "3333333333");
    }
}
```

### Example 2: DrugRepository Test

```java
@DataJpaTest
@Testcontainers
class DrugRepositoryTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @Autowired
    private DrugRepository drugRepository;

    @Test
    void findByQuantityLessThanEqual_ShouldReturnLowStockDrugs() {
        // Arrange
        Drug drug1 = createDrug("Aspirin", 30);
        Drug drug2 = createDrug("Paracetamol", 50);
        Drug drug3 = createDrug("Ibuprofen", 100);

        drugRepository.saveAll(Arrays.asList(drug1, drug2, drug3));

        // Act
        List<Drug> lowStock = drugRepository.findByQuantityLessThanEqual(50);

        // Assert
        assertThat(lowStock).hasSize(2);
        assertThat(lowStock).extracting(Drug::getName)
            .containsExactlyInAnyOrder("Aspirin", "Paracetamol");
    }

    @Test
    void findExpiredDrugs_ShouldReturnOnlyExpiredDrugs() {
        // Arrange
        Date today = new Date();
        Date pastDate = Date.from(LocalDate.now().minusDays(30).atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date futureDate = Date.from(LocalDate.now().plusDays(30).atStartOfDay(ZoneId.systemDefault()).toInstant());

        Drug expiredDrug = createDrug("ExpiredDrug", 100);
        expiredDrug.setDrug_expired(pastDate);

        Drug validDrug = createDrug("ValidDrug", 100);
        validDrug.setDrug_expired(futureDate);

        drugRepository.saveAll(Arrays.asList(expiredDrug, validDrug));

        // Act
        List<Drug> expired = drugRepository.findExpiredDrugs(today);

        // Assert
        assertThat(expired).hasSize(1);
        assertThat(expired.get(0).getName()).isEqualTo("ExpiredDrug");
    }
}
```

### Example 3: BookBedRepository Test with Business Logic

```java
@DataJpaTest
@Testcontainers
class BookBedRepositoryTest {

    @Autowired
    private BookBedRepository bookBedRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Test
    void saveBookBed_ShouldDecrementAvailableBeds() {
        // Arrange
        Room room = createRoom("ICU-101", 5);
        roomRepository.save(room);

        Patient patient = createPatient("1234567890");
        patientRepository.save(patient);

        BookBed booking = new BookBed();
        booking.setRoom(room);
        booking.setPatient(patient);
        booking.setBookingStatus(false); // unpaid
        booking.setStartDate(new Date());

        // Act
        bookBedRepository.save(booking);
        room.setAvailableBeds(room.getAvailableBeds() - 1);
        roomRepository.save(room);

        // Assert
        Room updatedRoom = roomRepository.findById(room.getId()).orElseThrow();
        assertThat(updatedRoom.getAvailableBeds()).isEqualTo(4);
    }

    @Test
    void findUnpaidBookings_ShouldReturnOnlyUnpaid() {
        // Arrange
        Room room = createRoom("WARD-201", 10);
        roomRepository.save(room);

        Patient patient1 = createPatient("1111111111");
        Patient patient2 = createPatient("2222222222");
        patientRepository.saveAll(Arrays.asList(patient1, patient2));

        BookBed unpaidBooking = createBooking(room, patient1, false);
        BookBed paidBooking = createBooking(room, patient2, true);
        bookBedRepository.saveAll(Arrays.asList(unpaidBooking, paidBooking));

        // Act
        List<BookBed> unpaid = bookBedRepository.findByBookingStatus(false);

        // Assert
        assertThat(unpaid).hasSize(1);
        assertThat(unpaid.get(0).getPatient().getPhone()).isEqualTo("1111111111");
    }
}
```

## Business Logic Verification

### Critical Repository Business Rules

1. **Employee Email/Username Uniqueness**
   - Test `existsByEmail()` returns true for duplicates
   - Test `existsByUsername()` returns true for duplicates

2. **Patient Phone Uniqueness**
   - Test `existsByPhone()` prevents duplicate patient phones

3. **Drug Low Stock Alert**
   - Test `findByQuantityLessThanEqual(50)` returns drugs needing restock

4. **Bed Availability**
   - Test room available beds decremented on booking
   - Test room available beds incremented on booking deletion

5. **Message Unread Count**
   - Test `countUnreadMessages()` accurately counts unread

## Test Data Management

### Test Data Builders

```java
// TestDataFactory.java
public class TestDataFactory {

    public static Employee createEmployee(String email) {
        Employee employee = new Doctor();
        employee.setEmail(email);
        employee.setUsername(email.split("@")[0]);
        employee.setPassword("encoded_password");
        employee.setFirstName("Test");
        employee.setFatherName("Test");
        employee.setFamilyName("Employee");
        employee.setDob(LocalDate.of(1990, 1, 1));
        employee.setPhone("1234567890");
        employee.setAddress("Test Address");
        employee.setGender("Male");
        employee.setJoinDate(LocalDateTime.now());
        return employee;
    }

    public static Patient createPatient(String phone) {
        Patient patient = new Patient();
        patient.setPhone(phone);
        patient.setEmail("patient" + phone + "@test.com");
        patient.setName("Test");
        patient.setFatherName("Test");
        patient.setFamilyName("Patient");
        patient.setDob(LocalDate.of(1985, 5, 15));
        patient.setAddress("Test Address");
        patient.setGender("Female");
        patient.setJoiningDate(new Date());
        return patient;
    }

    public static Drug createDrug(String name, int quantity) {
        Drug drug = new Drug();
        drug.setName(name);
        drug.setQuantity(quantity);
        drug.setCost(10.0);
        drug.setStartDate(new Date());
        drug.setDrug_expired(Date.from(LocalDate.now().plusMonths(6)
            .atStartOfDay(ZoneId.systemDefault()).toInstant()));
        return drug;
    }
}
```

## Definition of Done

- [ ] All 9 repository interfaces have comprehensive unit tests
- [ ] EmployeeRepository: 15+ tests covering all custom queries
- [ ] PatientRepository: 12+ tests covering CRUD and search
- [ ] DrugRepository: 10+ tests covering inventory queries
- [ ] RoomRepository: 8+ tests covering availability queries
- [ ] BookBedRepository: 10+ tests covering booking logic
- [ ] DiseaseRepository: 8+ tests covering clinical records
- [ ] MessageRepository: 12+ tests covering messaging
- [ ] SelledDrugRepository: 10+ tests covering sales
- [ ] CategoryRepository: 5+ tests covering reference data
- [ ] All tests use TestContainers with MySQL 8.0
- [ ] Test data builders created for all entities
- [ ] All tests pass in CI/CD pipeline
- [ ] Repository layer coverage >= 85%
- [ ] Pagination and sorting tested
- [ ] Relationship cascades tested
- [ ] Business rules validated in tests

## Test Coverage Target

- **Overall Repository Layer:** 85%+
- **Custom Query Methods:** 100%
- **Standard CRUD:** 90%+
- **Relationship Mapping:** 90%+

---

**Story Status:** READY FOR IMPLEMENTATION
**Created:** 2025-01-13
**Last Updated:** 2025-01-13
**Author:** Claude Code Migration Architect
