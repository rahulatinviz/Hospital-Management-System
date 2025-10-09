# HMS-DOM-013: NurseServiceTime Entity Migration

## Story Information
- **Story ID:** HMS-DOM-013
- **Title:** NurseServiceTime Entity Migration to Spring Data JPA
- **Module:** Nursing Management
- **Phase:** 2 (Domain Model Migration)
- **Priority:** Medium
- **Estimated Effort:** 1.5-2 hours
- **Dependencies:** HMS-INF-002 (Database Configuration)

## Description
Migrate NurseServiceTime from legacy Hibernate 4.3.1 to modern Spring Data JPA with proper validation, indexing, and business logic.

## Current State
Legacy implementation using Hibernate 4 annotations with issues: EAGER fetching, CascadeType.ALL, primitive types, java.util.Date, no validation.

## Target State
Modern JPA entity with Jakarta Persistence, Lombok, Bean Validation, proper indexing, LocalDate/LocalDateTime, audit fields, and business logic methods.

## Acceptance Criteria
1. Uses jakarta.persistence.* annotations
2. Proper indexes for frequently queried fields
3. Validation annotations on required fields
4. LAZY fetch for relationships (default)
5. Careful cascade type selection (avoid ALL)
6. equals() and hashCode() based on ID
7. Audit fields with @EntityListeners
8. Soft delete support
9. snake_case column naming
10. Proper field types (Long, Boolean objects)

## Business Rules to Preserve
All business rules from legacy NurseServiceTime must be preserved through validation and business logic methods.

## Technical Implementation
- Database migration script (Flyway V2_13)
- Entity class with modern annotations
- DTO classes
- MapStruct mapper
- Unit tests (80%+ coverage)
- Validation tests

## Testing Requirements
- Entity persistence tests
- Relationship tests
- Validation tests
- Business logic tests
- Integration tests

## Definition of Done
- [ ] NurseServiceTime entity created with modern JPA
- [ ] Database migration script tested
- [ ] DTOs created
- [ ] Mapper interface created
- [ ] Unit tests passing (80%+ coverage)
- [ ] Validation tests passing
- [ ] Code review approved
- [ ] Documentation updated
