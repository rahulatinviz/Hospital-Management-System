# HMS-REP-005: BedBooking Repository Implementation

## Story Information
- **Story ID:** HMS-REP-005
- **Title:** Implement BedBooking Repository with Spring Data JPA
- **Module:** Repository Layer - BedBooking
- **Phase:** 3 (Repository Layer)
- **Priority:** Critical
- **Estimated Effort:** 2-3 hours
- **Dependencies:** HMS-DOM series (Domain Model entities)

## Description
Implement Spring Data JPA repository for BedBooking with custom query methods, specifications, and projections for efficient data access.

## Repository Interface

```java
@Repository
public interface BedBookingRepository extends JpaRepository<BedBooking, Long>, 
                                             JpaSpecificationExecutor<BedBooking> {
    
    // Custom query methods
    findByPatient, findByRoom, findActiveBookings, findByDepartment, findByCheckInDateBetween, findByBookingStatus
    
    // Using @Query annotation for complex queries
    @Query("SELECT e FROM BedBooking e WHERE ...")
    List<BedBooking> customComplexQuery(...);
    
    // Native SQL for performance-critical queries
    @Query(value = "SELECT * FROM table_name WHERE ...", nativeQuery = true)
    List<BedBooking> performanceOptimizedQuery(...);
    
    // Projections for DTO queries
    @Query("SELECT new com.hospital.dto.BedBookingDTO(...) FROM BedBooking e WHERE ...")
    List<BedBookingDTO> findDTOsByCondition(...);
    
    // Pagination and Sorting
    Page<BedBooking> findAll(Specification<BedBooking> spec, Pageable pageable);
}
```

## Acceptance Criteria

1. **Repository Extension**
   - Extends JpaRepository<BedBooking, Long>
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
   - Return Page<BedBooking> or Slice<BedBooking>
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

import com.hospital.domain.entity.BedBooking;
import com.hospital.domain.entity.BedBooking_;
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
public interface BedBookingRepository extends JpaRepository<BedBooking, Long>,
                                             JpaSpecificationExecutor<BedBooking> {
    
    // Standard queries
    Optional<BedBooking> findByIdAndDeletedFalse(Long id);
    List<BedBooking> findAllByDeletedFalse();
    
    // Custom queries based on findByPatient, findByRoom, findActiveBookings, findByDepartment, findByCheckInDateBetween, findByBookingStatus
    // Implementation here...
    
    // Pagination
    Page<BedBooking> findAllByDeletedFalse(Pageable pageable);
    
    // @EntityGraph for fetch optimization
    @EntityGraph(attributePaths = {"relationship1", "relationship2"})
    Optional<BedBooking> findWithRelationshipsById(Long id);
}
```

### Specification Class

```java
package com.hospital.repository.specification;

import com.hospital.domain.entity.BedBooking;
import org.springframework.data.jpa.domain.Specification;

public class BedBookingSpecification {

    public static Specification<BedBooking> isNotDeleted() {
        return (root, query, cb) -> cb.isFalse(root.get("deleted"));
    }

    public static Specification<BedBooking> hasField(String value) {
        return (root, query, cb) -> cb.equal(root.get("fieldName"), value);
    }

    public static Specification<BedBooking> searchByKeyword(String keyword) {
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
class BedBookingRepositoryTest {

    @Autowired
    private BedBookingRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void testFindByIdAndDeletedFalse() {
        // Arrange
        BedBooking entity = createBedBooking();
        entityManager.persistAndFlush(entity);

        // Act
        Optional<BedBooking> found = repository.findByIdAndDeletedFalse(entity.getId());

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(entity.getId());
    }

    @Test
    void testFindByIdAndDeletedFalse_WithDeletedEntity_ShouldReturnEmpty() {
        // Arrange
        BedBooking entity = createBedBooking();
        entity.setDeleted(true);
        entityManager.persistAndFlush(entity);

        // Act
        Optional<BedBooking> found = repository.findByIdAndDeletedFalse(entity.getId());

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

    private BedBooking createBedBooking() {
        // Create and return test entity
        return new BedBooking();
    }
}
```

## Definition of Done

- [ ] BedBookingRepository interface created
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
