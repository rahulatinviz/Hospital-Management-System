# Repository Layer Migration Guide

## Overview

This document provides a comprehensive mapping of legacy `HospitalService` methods to the new Spring Data JPA repositories, facilitating the migration from the monolithic DAO pattern to a modern, modular repository architecture.

**Legacy Code Location:** `/src/main/java/com/hospital/entities/HospitalService.java` (463 lines)

**New Repository Location:** `/app-v2/src/main/java/com/hospital/module/*/repository/`

---

## Architecture Changes

### Before (Legacy)
- **Pattern:** God Object + Generic DAO
- **Implementation:** Single `HospitalService` class implementing 7 DAO interfaces
- **Session Management:** Manual Hibernate session handling
- **Transaction Management:** Manual transaction handling with try-catch-finally
- **Query Language:** Mix of HQL and native SQL
- **ID Type:** Primitive `int`
- **Soft Delete:** Not consistently implemented

### After (Spring Boot)
- **Pattern:** Spring Data JPA Repositories + Specifications
- **Implementation:** 18+ specialized repository interfaces across 6 modules
- **Session Management:** Automatic via Spring Data JPA
- **Transaction Management:** Declarative with `@Transactional`
- **Query Language:** JPQL, derived queries, native SQL, Criteria API
- **ID Type:** `Long` (boxed)
- **Soft Delete:** Consistently implemented across all repositories

---

## Complete Method Migration Mapping

### 1. Employee Module Methods

#### 1.1 Generic CRUD Methods

| Legacy Method | New Repository Method | Repository | Notes |
|--------------|---------------------|------------|-------|
| `saveObject(Employee)` | `save(Employee)` | `EmployeeRepository` | Inherited from JpaRepository |
| `updateObject(Employee)` | `save(Employee)` | `EmployeeRepository` | JPA handles insert vs update |
| `deleteObject(Employee)` | `delete(Employee)` | `EmployeeRepository` | Hard delete (use softDelete() for soft delete) |
| `getObject(int id, Employee.class)` | `findByIdAndDeletedFalse(Long id)` | `EmployeeRepository` | Returns Optional<Employee> |
| `getListObjects(Employee.class)` | `findAllByDeletedFalse()` | `EmployeeRepository` | Excludes soft-deleted |

#### 1.2 Authentication Methods

| Legacy Method | New Repository Method | Repository | Query Type |
|--------------|---------------------|------------|------------|
| `getEmployee(String loginEmailOrName, String password)` | `findByLoginAndPassword(String, String)` | `EmployeeRepository` | @Query (JPQL) |

**Legacy Code:**
```java
public Employee getEmployee(String loginEmailOrName, String password) {
    Employee employee = null;
    try {
        openSession();
        employee = (Employee) getSession()
                .createQuery("From Employee where (email= :loginEmailOrName or username= :loginEmailOrName) and password = :password")
                .setParameter("loginEmailOrName", loginEmailOrName)
                .setParameter("password", password)
                .uniqueResult();
    } catch (Exception ex) {
        roleBack();
        ex.printStackTrace();
    } finally {
        closeSession();
    }
    return employee;
}
```

**New Code:**
```java
// Repository method
@Query("SELECT e FROM Employee e WHERE " +
       "(LOWER(e.email) = LOWER(:loginEmailOrName) OR LOWER(e.username) = LOWER(:loginEmailOrName)) " +
       "AND e.password = :password AND e.deleted = false")
Optional<Employee> findByLoginAndPassword(
    @Param("loginEmailOrName") String loginEmailOrName,
    @Param("password") String password
);

// Service usage
Optional<Employee> employee = employeeRepository.findByLoginAndPassword(loginEmailOrName, password);
```

#### 1.3 Category-Based Queries

| Legacy Method | New Repository Method | Repository | Query Type |
|--------------|---------------------|------------|------------|
| `getEmployees(String type)` | `findByCategoryAndDeletedFalse(Category)` | `EmployeeRepository` | Derived Query |

**Migration Notes:**
- Legacy used String for employee type
- New implementation uses Category entity (stronger typing)
- Example: `"Doctor"` → `categoryRepository.findByNameIgnoreCaseAndDeletedFalse("Doctor")`

#### 1.4 Employee Statistics

| Legacy Method | New Repository Method | Repository | Query Type |
|--------------|---------------------|------------|------------|
| `getEmployeeStatistic()` | `getEmployeeStatisticsByCategory()` | `EmployeeRepository` | @Query (JPQL) |
| | `getEmployeeStatisticsNative()` | `EmployeeRepository` | Native SQL |

**Legacy Code:**
```java
public List<EmployeeStatatistic> getEmployeeStatistic() {
    List<EmployeeStatatistic> employeeStatatistics = null;
    try {
        openSession();
        String sql = "select type,count(employeeId) as number From Employee GROUP By type";
        SQLQuery query = getSession().createSQLQuery(sql)
                .addScalar("type", org.hibernate.type.StringType.INSTANCE)
                .addScalar("number", org.hibernate.type.BigDecimalType.INSTANCE);
        query.setResultTransformer(Transformers.aliasToBean(EmployeeStatatistic.class));
        employeeStatatistics = query.list();
    } catch (Exception ex) {
        roleBack();
        ex.printStackTrace();
    } finally {
        closeSession();
    }
    return employeeStatatistics;
}
```

**New Code:**
```java
// JPQL version
@Query("SELECT e.category, COUNT(e) FROM Employee e WHERE e.deleted = false GROUP BY e.category")
List<Object[]> getEmployeeStatisticsByCategory();

// Native SQL version (better performance)
@Query(value = "SELECT c.name as categoryName, COUNT(e.id) as count " +
               "FROM employee e " +
               "JOIN category c ON e.category_id = c.id " +
               "WHERE e.deleted = false " +
               "GROUP BY c.id, c.name " +
               "ORDER BY count DESC",
       nativeQuery = true)
List<Object[]> getEmployeeStatisticsNative();
```

#### 1.5 Employee Exclusion Queries

| Legacy Method | New Repository Method | Repository | Query Type |
|--------------|---------------------|------------|------------|
| `getListEmployeeWithout(int employeeID)` | `findAllExcept(Long excludeId)` | `EmployeeRepository` | @Query (JPQL) |

**Use Case:** Used for message recipient selection (show all employees except current user)

#### 1.6 Nurse Service Time

| Legacy Method | New Repository Method | Repository | Query Type |
|--------------|---------------------|------------|------------|
| `getAllServiceTime(int nurseID)` | `findByNurseIdAndDeletedFalse(Long)` | `NurseServiceTimeRepository` | @Query (JPQL) |

---

### 2. Message Module Methods

#### 2.1 Message Query Methods

| Legacy Method | New Repository Method | Repository | Query Type |
|--------------|---------------------|------------|------------|
| `getAllMessagesSentByEmployee(Integer employeeID)` | `findAllMessagesSentByEmployee(Long)` | `MessageRepository` | @Query (JPQL) |
| `getAllMessagesForEmployee(Integer employeeID)` | `findAllMessagesForEmployee(Long)` | `MessageRepository` | @Query (JPQL) |
| `getAllUnreadMessagesForEmployee(Integer employeeID)` | `findAllUnreadMessagesForEmployee(Long)` | `MessageRepository` | @Query (JPQL) |

**Key Changes:**
- Returns List instead of null on no results
- Pagination support added
- Consistent soft-delete handling

**Legacy Code:**
```java
@Override
public List<Message> getAllMessagesForEmployee(Integer employeeID) {
    List<Message> messages = null;
    try {
        openSession();
        messages = getSession()
                .createSQLQuery("Select * From Messages where fto_employee_id= :toEmp ORDER BY messageDate Desc")
                .addEntity(Message.class)
                .setParameter("toEmp", employeeID)
                .list();
    } catch (Exception ex) {
        roleBack();
        ex.printStackTrace();
    } finally {
        closeSession();
    }
    return messages;
}
```

**New Code:**
```java
@Query("SELECT m FROM Message m WHERE m.toEmployee.id = :employeeId " +
       "AND m.deleted = false ORDER BY m.messageDate DESC")
List<Message> findAllMessagesForEmployee(@Param("employeeId") Long employeeId);

// With pagination
@Query("SELECT m FROM Message m WHERE m.toEmployee.id = :employeeId AND m.deleted = false")
Page<Message> findAllMessagesForEmployee(@Param("employeeId") Long employeeId, Pageable pageable);
```

#### 2.2 Message Deletion Methods

| Legacy Method | New Repository Method | Repository | Query Type |
|--------------|---------------------|------------|------------|
| `deleteAllMessageForEmployee(int employeeID)` | `deleteAllMessageForEmployee(Long)` | `MessageRepository` | @Modifying @Query |
| `deleteAllPatientMessages(int patientID)` | `deleteAllPatientMessages(Long)` | `MessageRepository` | @Modifying @Query |

**Legacy Code:**
```java
public void deleteAllMessageForEmployee(int employeeID) {
    try {
        openSession();
        String sql = "delete from Messages where from_employee_id= :empID or fto_employee_id= :empID";
        SQLQuery query = getSession().createSQLQuery(sql);
        query.setParameter("empID", employeeID);
        query.executeUpdate();
    } catch (Exception ex) {
        roleBack();
        ex.printStackTrace();
    } finally {
        closeSession();
    }
}
```

**New Code:**
```java
@Modifying
@Query("UPDATE Message m SET m.deleted = true " +
       "WHERE m.fromEmployee.id = :employeeId OR m.toEmployee.id = :employeeId")
int deleteAllMessageForEmployee(@Param("employeeId") Long employeeId);

// Service usage with transaction
@Transactional
public void deleteEmployeeMessages(Long employeeId) {
    int deletedCount = messageRepository.deleteAllMessageForEmployee(employeeId);
    log.info("Soft-deleted {} messages for employee {}", deletedCount, employeeId);
}
```

#### 2.3 Message Composition

| Legacy Method | New Repository Method | Repository | Query Type |
|--------------|---------------------|------------|------------|
| `composeMessage(Message message)` | `save(Message)` | `MessageRepository` | Inherited |

**New Code:**
```java
Message message = Message.builder()
    .subject(subject)
    .messageBody(body)
    .messageDate(LocalDateTime.now())
    .messageStatus(false) // unread
    .fromEmployee(sender)
    .toEmployee(recipient)
    .build();

messageRepository.save(message);
```

---

### 3. Room Module Methods

#### 3.1 Room Availability

| Legacy Method | New Repository Method | Repository | Query Type |
|--------------|---------------------|------------|------------|
| `getAllAvailableRoom()` | `findAllAvailableRooms()` | `RoomRepository` | @Query (JPQL) |

**Legacy Code:**
```java
@Override
public List<Room> getAllAvailableRoom() {
    List<Room> rooms = null;
    try {
        openSession();
        rooms = getSession().createQuery("From Room WHERE numberOfAvailableBeds >0").list();
    } catch (Exception ex) {
        roleBack();
        ex.printStackTrace();
    } finally {
        closeSession();
    }
    return rooms;
}
```

**New Code:**
```java
@Query("SELECT r FROM Room r WHERE r.numberOfAvailableBeds > 0 AND r.deleted = false ORDER BY r.roomNumber ASC")
List<Room> findAllAvailableRooms();

// With pagination
@Query("SELECT r FROM Room r WHERE r.numberOfAvailableBeds > 0 AND r.deleted = false")
Page<Room> findAllAvailableRooms(Pageable pageable);
```

#### 3.2 Room Booking Deletion

| Legacy Method | New Repository Method | Repository | Query Type |
|--------------|---------------------|------------|------------|
| `deleteAllRoomBooked(int roomID)` | `deleteAllRoomBookings(Long)` | `BookBedRepository` | @Modifying @Query |

**New Code:**
```java
@Modifying
@Query("UPDATE BookBed bb SET bb.deleted = true WHERE bb.room.id = :roomId")
int deleteAllRoomBookings(@Param("roomId") Long roomId);
```

---

### 4. Disease Module Methods

#### 4.1 Disease Queries

| Legacy Method | New Repository Method | Repository | Query Type |
|--------------|---------------------|------------|------------|
| `getAllDiseaseByEmployeeID(int employeeID)` | `findByEmployeeIdAndDeletedFalse(Long)` | `DiseaseRepository` | @Query (JPQL) |

**Legacy Code:**
```java
@Override
public List<Disease> getAllDiseaseByEmployeeID(int employeeID) {
    List<Disease> diseases = null;
    try {
        openSession();
        diseases = getSession().createQuery("From Disease where employee_id= :empID")
                .setParameter("empID", employeeID)
                .list();
    } catch (Exception ex) {
        roleBack();
        ex.printStackTrace();
    } finally {
        closeSession();
    }
    return diseases;
}
```

**New Code:**
```java
@Query("SELECT d FROM Disease d WHERE d.employee.id = :employeeId AND d.deleted = false ORDER BY d.diseaseDate DESC")
List<Disease> findByEmployeeIdAndDeletedFalse(@Param("employeeId") Long employeeId);

// With pagination
@Query("SELECT d FROM Disease d WHERE d.employee.id = :employeeId AND d.deleted = false")
Page<Disease> findByEmployeeIdAndDeletedFalse(@Param("employeeId") Long employeeId, Pageable pageable);
```

---

### 5. Pharmacy Module Methods

#### 5.1 Drug Sales

| Legacy Method | New Repository Method | Repository | Query Type |
|--------------|---------------------|------------|------------|
| `sellDrug(SelledDrug selledDrug)` | `save(SelledDrug)` | `SelledDrugRepository` | Inherited |
| `getAllSelledDrugForPatient(int patientID)` | `findByPatientIdAndDeletedFalse(Long)` | `SelledDrugRepository` | @Query (JPQL) |
| `getMaxIDObject()` | Auto-generated by JPA | | ID Strategy |

**Legacy Code:**
```java
@Override
public void sellDrug(SelledDrug selledDrug) {
    try {
        openSession();
        String sql = "insert into SelledDrugs ( SELLEDDRUGID ,Drug_ID, patient_ID, pharmatiest_ID, quantity, selledDate,unitPerDay,startDate,endDate) values(:1,:2,:3,:4,:5,:6,:7,:8,:9)";
        SQLQuery query = getSession().createSQLQuery(sql);
        query.setParameter("1", selledDrug.getSelledDrugID() + 1);
        query.setParameter("2", selledDrug.getDrug().getDrugId());
        query.setParameter("3", selledDrug.getPatient().getPatientId());
        query.setParameter("4", selledDrug.getPharmatiest().getEmployeeId());
        query.setParameter("5", selledDrug.getQuantity());
        query.setParameter("6", selledDrug.getSelledDate());
        query.setParameter("7", selledDrug.getUnitPerDay());
        query.setParameter("8", selledDrug.getStartDate());
        query.setParameter("9", selledDrug.getEndDate());
        query.executeUpdate();
    } catch (Exception ex) {
        roleBack();
        ex.printStackTrace();
    } finally {
        closeSession();
    }
}
```

**New Code:**
```java
// ID is auto-generated, no need to manually calculate
SelledDrug selledDrug = SelledDrug.builder()
    .drug(drug)
    .patient(patient)
    .pharmacist(pharmacist)
    .quantity(quantity)
    .selledDate(LocalDate.now())
    .unitPerDay(unitPerDay)
    .startDate(startDate)
    .endDate(endDate)
    .build();

selledDrugRepository.save(selledDrug);
```

**Migration Note:** The legacy `getMaxIDObject()` method is no longer needed because JPA automatically generates IDs using `@GeneratedValue(strategy = GenerationType.IDENTITY)`.

---

## Repository Summary

### Created Repositories (18 total)

#### Employee Module (6 repositories)
1. **EmployeeRepository** - Main employee management
2. **CategoryRepository** - Employee categories (Doctor, Nurse, etc.)
3. **QualificationRepository** - Employee qualifications/education
4. **WorkExperienceRepository** - Employment history
5. **ShiftTimeRepository** - Shift schedules
6. **NurseServiceTimeRepository** - Nurse service tracking

#### Patient Module (3 repositories)
7. **PatientRepository** - Patient management
8. **BloodGroupRepository** - Blood group master data
9. **NextOfKinRepository** - Emergency contacts

#### Pharmacy Module (2 repositories)
10. **DrugRepository** - Drug inventory management
11. **SelledDrugRepository** - Drug sales tracking

#### Room Module (3 repositories)
12. **RoomRepository** - Room management
13. **RoomTypeRepository** - Room types (ICU, General, etc.)
14. **BookBedRepository** - Bed booking/allocation

#### Clinical Module (1 repository)
15. **DiseaseRepository** - Disease diagnosis tracking

#### Messaging Module (1 repository)
16. **MessageRepository** - Internal messaging system

---

## Key Migration Benefits

### 1. Type Safety
- **Before:** Primitive `int` IDs, unchecked casts, null returns
- **After:** `Long` IDs, `Optional<T>` returns, generic types

### 2. Query Methods
- **Before:** Manual HQL/SQL construction, parameter binding
- **After:** Derived query methods, @Query annotations, type-safe Specifications

### 3. Transaction Management
- **Before:** Manual `openSession()`, `closeSession()`, `roleBack()`
- **After:** Declarative `@Transactional`, automatic rollback on exceptions

### 4. Pagination
- **Before:** No built-in support, manual limit/offset
- **After:** Built-in `Pageable` and `Page<T>` support

### 5. Soft Delete
- **Before:** Inconsistent implementation
- **After:** Consistent `deleted` flag with `findByIdAndDeletedFalse()` pattern

### 6. Performance Optimization
- **Before:** Manual join fetching, N+1 queries
- **After:** `@EntityGraph`, `JOIN FETCH`, projection support

### 7. Testing
- **Before:** Difficult to test, requires database
- **After:** Easy mocking with `@DataJpaTest`, test slices

---

## Service Layer Migration Pattern

### Before (Legacy)
```java
public class SomeService {
    private HospitalService hospitalService = HospitalService.getInstance();

    public Employee login(String username, String password) {
        return hospitalService.getEmployee(username, password);
    }

    public List<Employee> getAllDoctors() {
        return hospitalService.getEmployees("Doctor");
    }
}
```

### After (Spring Boot)
```java
@Service
@RequiredArgsConstructor
public class EmployeeService {
    private final EmployeeRepository employeeRepository;
    private final CategoryRepository categoryRepository;

    public Optional<Employee> login(String username, String password) {
        return employeeRepository.findByLoginAndPassword(username, password);
    }

    public List<Employee> getAllDoctors() {
        Category doctorCategory = categoryRepository
            .findByNameIgnoreCaseAndDeletedFalse("Doctor")
            .orElseThrow(() -> new NotFoundException("Doctor category not found"));
        return employeeRepository.findByCategoryAndDeletedFalse(doctorCategory);
    }
}
```

---

## Testing Examples

### Legacy (Difficult)
```java
// Requires full database setup, difficult to isolate
public class HospitalServiceTest {
    @Test
    public void testGetEmployee() {
        HospitalService service = HospitalService.getInstance();
        Employee emp = service.getEmployee("john@example.com", "password123");
        assertNotNull(emp);
    }
}
```

### New (Easy)
```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void findByLoginAndPassword_WithValidCredentials_ShouldReturnEmployee() {
        // Arrange
        Employee employee = Employee.builder()
            .email("john@example.com")
            .username("john")
            .password("encrypted_password")
            .deleted(false)
            .build();
        entityManager.persistAndFlush(employee);

        // Act
        Optional<Employee> found = repository.findByLoginAndPassword("john@example.com", "encrypted_password");

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("john@example.com");
    }
}
```

---

## Specification Examples

### Dynamic Queries (Before vs After)

**Before (Manual Criteria API):**
```java
CriteriaBuilder cb = session.getCriteriaBuilder();
CriteriaQuery<Employee> cq = cb.createQuery(Employee.class);
Root<Employee> root = cq.from(Employee.class);

List<Predicate> predicates = new ArrayList<>();
if (category != null) {
    predicates.add(cb.equal(root.get("category"), category));
}
if (keyword != null) {
    predicates.add(cb.like(root.get("email"), "%" + keyword + "%"));
}
cq.where(predicates.toArray(new Predicate[0]));

List<Employee> results = session.createQuery(cq).getResultList();
```

**After (Spring Data Specifications):**
```java
Specification<Employee> spec = EmployeeSpecification.isNotDeleted()
    .and(EmployeeSpecification.hasCategory(category))
    .and(EmployeeSpecification.searchByKeyword(keyword));

List<Employee> results = employeeRepository.findAll(spec);

// With pagination
Page<Employee> results = employeeRepository.findAll(spec, PageRequest.of(0, 20));
```

---

## Performance Comparison

### N+1 Query Problem

**Before (N+1 queries):**
```java
List<Employee> employees = hospitalService.getListObjects(Employee.class);
for (Employee emp : employees) {
    // Triggers lazy load - separate query for each employee
    System.out.println(emp.getCategory().getName());
    System.out.println(emp.getQualifications().size());
}
// Total queries: 1 + N + N = 2N + 1
```

**After (1 query with @EntityGraph):**
```java
Page<Employee> employees = employeeRepository.findAllWithCategory(PageRequest.of(0, 20));
for (Employee emp : employees.getContent()) {
    // Already loaded - no additional queries
    System.out.println(emp.getCategory().getName());
}
// Total queries: 1
```

---

## Breaking Changes & Migration Checklist

### ID Type Change
- [ ] Change all `int id` to `Long id`
- [ ] Update method parameters from `int` to `Long`
- [ ] Handle null checks (boxed Long can be null)

### Return Type Changes
- [ ] Change null returns to `Optional<T>`
- [ ] Update null checks to `Optional.isPresent()`
- [ ] Use `Optional.orElseThrow()` where appropriate

### Exception Handling
- [ ] Remove manual try-catch-finally blocks
- [ ] Add `@Transactional` to service methods
- [ ] Let Spring handle transaction rollback

### Query Adjustments
- [ ] Replace String employee "type" with Category entity
- [ ] Update column names (camelCase vs snake_case)
- [ ] Add soft-delete conditions to all queries

### Pagination
- [ ] Add `Pageable` parameters to list methods
- [ ] Update UI to handle `Page<T>` instead of `List<T>`
- [ ] Implement pagination controls

---

## Conclusion

The repository layer migration replaces a 463-line monolithic DAO with 18 specialized, type-safe, and testable repositories. This provides:

1. **Better Separation of Concerns:** Each module has its own repositories
2. **Improved Type Safety:** No more unchecked casts or primitive IDs
3. **Enhanced Query Capabilities:** Derived queries, specifications, projections
4. **Automatic Transaction Management:** No more manual session handling
5. **Built-in Pagination:** Native support for large result sets
6. **Consistent Soft Delete:** All repositories follow the same pattern
7. **Easier Testing:** Mockable repositories with @DataJpaTest
8. **Performance Optimization:** @EntityGraph, JOIN FETCH, batch operations

**Next Steps:**
1. Create service layer using new repositories (Phase 4)
2. Migrate controller/servlet layer (Phase 5)
3. Update UI to consume new REST APIs (Phase 6)
4. Comprehensive integration testing (Phase 7)
5. Performance tuning and optimization (Phase 8)

---

*Generated: October 13, 2025*
*Author: Claude Code*
*Phase: 3 - Repository Layer Migration*
