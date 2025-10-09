# HMS-REP-001: Employee Repository Implementation

## Story Information
- **Story ID:** HMS-REP-001
- **Title:** Implement Employee Repository with Spring Data JPA
- **Module:** Repository Layer - Employee
- **Phase:** 3 (Repository Layer)
- **Priority:** Critical
- **Estimated Effort:** 2-3 hours
- **Dependencies:** HMS-DOM series (Domain Model entities)

## Description
Implement Spring Data JPA repository for Employee with custom query methods, specifications, and projections for efficient data access.

## Repository Interface

```java
@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long>, 
                                             JpaSpecificationExecutor<Employee> {
    
    // Custom query methods
    findByEmail, findByUsername, existsByEmail, existsByUsername, findByCategory, findByEmployeeType, searchByName
    
    // Using @Query annotation for complex queries
    @Query("SELECT e FROM Employee e WHERE ...")
    List<Employee> customComplexQuery(...);
    
    // Native SQL for performance-critical queries
    @Query(value = "SELECT * FROM table_name WHERE ...", nativeQuery = true)
    List<Employee> performanceOptimizedQuery(...);
    
    // Projections for DTO queries
    @Query("SELECT new com.hospital.dto.EmployeeDTO(...) FROM Employee e WHERE ...")
    List<EmployeeDTO> findDTOsByCondition(...);
    
    // Pagination and Sorting
    Page<Employee> findAll(Specification<Employee> spec, Pageable pageable);
}
```

## Acceptance Criteria

1. **Repository Extension**
   - Extends JpaRepository<Employee, Long>
   - Extends JpaSpecificationExecutor for dynamic queries
   - Annotated with @Repository

2. **Method Naming Convention**
   - Follows Spring Data naming conventions
   - findBy, existsBy, countBy, deleteBy prefixes
   - Property names match entity fields exactly

3. **Custom Query Methods**
   - All business-required queries implemented
   - Complex queries use @Query annotation
   - Native queries for performance optimization
   - Proper JPQL syntax with named parameters

4. **Pagination Support**
   - Methods accept Pageable parameter
   - Return Page<Employee> or Slice<Employee>
   - Support for sorting via Sort parameter

5. **Projections**
   - DTO projections for read-only queries
   - Interface projections for specific fields
   - Dynamic projections using generic types

6. **Performance Optimization**
   - @EntityGraph for fetch strategy control
   - Native queries for complex joins
   - Batch fetching configured
   - Query hints for optimization

7. **Specifications**
   - Specification class for dynamic queries
   - Criteria API for type-safe queries
   - Support for AND/OR conditions
   - Reusable specification methods

8. **Transaction Management**
   - Read-only transactions for queries
   - Proper isolation levels
   - Timeout configuration

9. **Soft Delete Handling**
   - Queries exclude soft-deleted records by default
   - Methods to find including deleted
   - findAllIncludingDeleted() methods

10. **Error Handling**
    - EmptyResultDataAccessException handled
    - OptionalEmpty handled properly
    - DataIntegrityViolationException handled

## Technical Implementation

### Repository Interface

```java
package com.hospital.repository;

import com.hospital.domain.entity.Employee;
import com.hospital.domain.entity.Employee_;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long>,
                                             JpaSpecificationExecutor<Employee> {
    
    // Standard queries
    Optional<Employee> findByIdAndDeletedFalse(Long id);
    List<Employee> findAllByDeletedFalse();
    
    // Custom queries based on findByEmail, findByUsername, existsByEmail, existsByUsername, findByCategory, findByEmployeeType, searchByName
    // Implementation here...
    
    // Pagination
    Page<Employee> findAllByDeletedFalse(Pageable pageable);
    
    // @EntityGraph for fetch optimization
    @EntityGraph(attributePaths = {"relationship1", "relationship2"})
    Optional<Employee> findWithRelationshipsById(Long id);
}
```

### Specification Class

```java
package com.hospital.repository.specification;

import com.hospital.domain.entity.Employee;
import org.springframework.data.jpa.domain.Specification;

public class EmployeeSpecification {

    public static Specification<Employee> isNotDeleted() {
        return (root, query, cb) -> cb.isFalse(root.get("deleted"));
    }

    public static Specification<Employee> hasField(String value) {
        return (root, query, cb) -> cb.equal(root.get("fieldName"), value);
    }

    public static Specification<Employee> searchByKeyword(String keyword) {
        return (root, query, cb) -> {
            String pattern = "%" + keyword.toLowerCase() + "%";
            return cb.or(
                cb.like(cb.lower(root.get("field1")), pattern),
                cb.like(cb.lower(root.get("field2")), pattern)
            );
        };
    }
}
```

## Business Rules

1. **Default Behavior:** All queries exclude soft-deleted records unless explicitly requested
2. **Eager Loading:** Use @EntityGraph only when needed to avoid N+1 queries
3. **Pagination:** Large result sets must use pagination (no findAll() without Pageable)
4. **Query Optimization:** Complex queries must be analyzed with EXPLAIN PLAN
5. **Caching:** Frequently accessed queries should be cached at service layer
6. **Transaction Boundaries:** Queries are read-only unless part of write operation

## Testing Requirements

```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void testFindByIdAndDeletedFalse() {
        // Arrange
        Employee entity = createEmployee();
        entityManager.persistAndFlush(entity);

        // Act
        Optional<Employee> found = repository.findByIdAndDeletedFalse(entity.getId());

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(entity.getId());
    }

    @Test
    void testFindByIdAndDeletedFalse_WithDeletedEntity_ShouldReturnEmpty() {
        // Arrange
        Employee entity = createEmployee();
        entity.setDeleted(true);
        entityManager.persistAndFlush(entity);

        // Act
        Optional<Employee> found = repository.findByIdAndDeletedFalse(entity.getId());

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    void testCustomQuery() {
        // Test custom query methods
    }

    @Test
    void testPagination() {
        // Test pagination works correctly
    }

    @Test
    void testSpecification() {
        // Test specification-based queries
    }

    private Employee createEmployee() {
        // Create and return test entity
        return new Employee();
    }
}
```

## Definition of Done

- [ ] EmployeeRepository interface created
- [ ] All required query methods implemented
- [ ] Custom @Query methods for complex queries
- [ ] Specification class created for dynamic queries
- [ ] @EntityGraph defined for optimized fetches
- [ ] Pagination methods implemented
- [ ] Projection interfaces/DTOs defined
- [ ] Soft delete queries exclude deleted records by default
- [ ] Repository tests written and passing (90%+ coverage)
- [ ] Query performance verified with EXPLAIN PLAN
- [ ] Integration test with actual database
- [ ] Code review approved
- [ ] Documentation updated

## Query Performance Guidelines

- Index all foreign key columns
- Index columns used in WHERE clauses
- Use EXPLAIN PLAN to verify query execution
- Limit result sets with pagination
- Use projections for read-only queries
- Cache frequently accessed data
- Avoid N+1 queries with @EntityGraph or JOIN FETCH
- Use native queries for complex aggregations
- Monitor slow query log
