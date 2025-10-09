# HMS-SVC-029: Service Layer Integration Tests

## Story Information
- **Story ID:** HMS-SVC-029
- **Title:** Implement Service Layer Integration Tests in Service Layer
- **Module:** Testing
- **Phase:** 4 (Service Layer)
- **Priority:** Critical
- **Estimated Effort:** 3-5 hours
- **Dependencies:** Corresponding Repository and Domain Model stories

## Description
Extract business logic for Service Layer Integration Tests from legacy Listener classes into a dedicated service class with proper transaction management, validation, error handling, and audit logging.

## Current State (Legacy Code)
Business logic embedded in Servlet-coupled Listener classes with HttpServletRequest/HttpServletResponse parameters, no separation of concerns, manual transaction management, and JSP redirects for error handling.

## Target State (Service Layer)
```java
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class ServiceService {

    private final Repository repository;
    private final Validator validator;
    private final Mapper mapper;
    private final AuditLogger auditLogger;
    private final EventPublisher eventPublisher;

    public DTO performOperation(Request request, String performedBy) {
        log.debug("Performing Service Layer Integration Tests...");
        
        // Validation
        validateRequest(request);
        
        // Business logic
        Entity entity = executeBusinessLogic(request);
        
        // Audit
        auditLogger.log(entity.getId(), performedBy);
        
        // Events
        eventPublisher.publish(new OperationEvent(entity));
        
        log.info("Service Layer Integration Tests completed successfully");
        return mapper.toDTO(entity);
    }
}
```

## Acceptance Criteria

1. **Service Creation**
   - @Service annotation
   - @Transactional at class level
   - Constructor injection via @RequiredArgsConstructor
   - Logging with @Slf4j

2. **Business Logic Extraction**
   - All business rules from legacy code preserved
   - No servlet API dependencies
   - Pure Java business logic
   - Domain-driven design principles

3. **Validation**
   - Input validation before processing
   - Business rule validation
   - Throws meaningful exceptions
   - Validation messages externalized

4. **Error Handling**
   - Custom exceptions for business errors
   - @ControllerAdvice will handle at controller layer
   - Proper exception hierarchy
   - Error codes for client interpretation

5. **Transaction Management**
   - @Transactional with proper propagation
   - Rollback on runtime exceptions
   - Isolation level configured
   - Timeout configured for long operations

6. **Audit Logging**
   - Who performed the operation
   - When it was performed
   - What was changed
   - Integration with audit log system

7. **Event Publishing**
   - Publish domain events for decoupling
   - Other services can react to events
   - Async event processing where appropriate
   - Event sourcing for critical operations

8. **DTOs and Mappers**
   - Request DTOs for input
   - Response DTOs for output
   - MapStruct mappers for conversion
   - No entities exposed to controllers

9. **Testing**
   - Unit tests with mocked dependencies (90%+ coverage)
   - Integration tests with test containers
   - Test all success and failure paths
   - Test transaction rollback scenarios

10. **Performance**
    - Batch operations where applicable
    - Query optimization
    - Caching for frequently accessed data
    - Async processing for non-blocking operations

## Business Rules to Preserve

All business rules from legacy Listener classes must be preserved:
- [List specific business rules from legacy code]
- [Include validation rules]
- [Include calculation formulas]
- [Include state machine rules]

## Technical Implementation

### Service Class
```java
package com.hospital.module.service;

import com.hospital.common.audit.AuditLogger;
import com.hospital.common.event.EventPublisher;
import com.hospital.common.exception.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.validation.annotation.Validated;

@Slf4j
@Service
@Transactional(
    isolation = Isolation.READ_COMMITTED,
    timeout = 30,
    rollbackFor = Exception.class
)
@RequiredArgsConstructor
@Validated
public class ServiceService {

    private final EntityRepository repository;
    private final EntityValidator validator;
    private final EntityMapper mapper;
    private final AuditLogger auditLogger;
    private final EventPublisher eventPublisher;

    public EntityDTO execute(RequestDTO request, String performedBy) {
        log.debug("Executing Service Layer Integration Tests for: {}", request);

        // Validate
        validator.validate(request);

        // Execute business logic
        Entity entity = processBusinessLogic(request);

        // Save
        Entity saved = repository.save(entity);

        // Audit
        auditLogger.logOperation("OPERATION", saved.getId(), performedBy);

        // Publish event
        eventPublisher.publish(new EntityEvent(saved));

        log.info("Service Layer Integration Tests completed: {}", saved.getId());

        return mapper.toDTO(saved);
    }

    private Entity processBusinessLogic(RequestDTO request) {
        // Business logic implementation
        return new Entity();
    }

    private void validateBusinessRules(RequestDTO request) {
        // Business rule validations
        if (/* rule violated */) {
            throw new BusinessRuleViolationException("Rule message");
        }
    }
}
```

### Custom Exceptions
```java
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String resource, String field, Object value) {
        super(String.format("%s not found with %s: %s", resource, field, value));
    }
}

public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String resource, String field, Object value) {
        super(String.format("%s already exists with %s: %s", resource, field, value));
    }
}

public class BusinessRuleViolationException extends RuntimeException {
    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
```

### Event Publishing
```java
@Component
@RequiredArgsConstructor
public class ApplicationEventPublisher {

    private final org.springframework.context.ApplicationEventPublisher publisher;

    public void publish(DomainEvent event) {
        publisher.publishEvent(event);
    }
}

public record EntityCreatedEvent(Long entityId, String createdBy, LocalDateTime timestamp) implements DomainEvent {}
```

## Testing Requirements

### Unit Tests
```java
@ExtendWith(MockitoExtension.class)
class ServiceServiceTest {

    @Mock private EntityRepository repository;
    @Mock private EntityValidator validator;
    @Mock private EntityMapper mapper;
    @Mock private AuditLogger auditLogger;
    @Mock private EventPublisher eventPublisher;

    @InjectMocks
    private ServiceService service;

    @Test
    void execute_WithValidRequest_ShouldSucceed() {
        // Arrange
        RequestDTO request = createValidRequest();
        Entity entity = new Entity();
        EntityDTO dto = new EntityDTO();

        when(repository.save(any())).thenReturn(entity);
        when(mapper.toDTO(entity)).thenReturn(dto);

        // Act
        EntityDTO result = service.execute(request, "testUser");

        // Assert
        assertThat(result).isNotNull();
        verify(repository).save(any());
        verify(auditLogger).logOperation(anyString(), anyLong(), eq("testUser"));
        verify(eventPublisher).publish(any());
    }

    @Test
    void execute_WithInvalidRequest_ShouldThrowException() {
        // Arrange
        RequestDTO request = createInvalidRequest();
        doThrow(new ValidationException("Invalid")).when(validator).validate(request);

        // Act & Assert
        assertThatThrownBy(() -> service.execute(request, "testUser"))
            .isInstanceOf(ValidationException.class)
            .hasMessageContaining("Invalid");

        verify(repository, never()).save(any());
    }
}
```

### Integration Tests
```java
@SpringBootTest
@Transactional
class ServiceServiceIntegrationTest {

    @Autowired
    private ServiceService service;

    @Autowired
    private EntityRepository repository;

    @Test
    void execute_EndToEnd_ShouldPersistToDatabase() {
        // Arrange
        RequestDTO request = createValidRequest();

        // Act
        EntityDTO result = service.execute(request, "testUser");

        // Assert
        assertThat(result.getId()).isNotNull();

        Entity persisted = repository.findById(result.getId()).orElseThrow();
        assertThat(persisted).isNotNull();
    }

    @Test
    void execute_WithConstraintViolation_ShouldRollback() {
        // Test transaction rollback
    }
}
```

## Definition of Done

- [ ] Service class created with @Service, @Transactional, @RequiredArgsConstructor
- [ ] All business logic extracted from legacy Listener
- [ ] No servlet API dependencies
- [ ] Input validation implemented
- [ ] Business rule validation implemented
- [ ] Custom exceptions defined
- [ ] Audit logging integrated
- [ ] Domain events published
- [ ] DTOs and mappers created
- [ ] Unit tests written (90%+ coverage)
- [ ] Unit tests passing
- [ ] Integration tests written and passing
- [ ] Transaction rollback tested
- [ ] Error handling tested
- [ ] Code review approved
- [ ] Performance benchmarks met
- [ ] Documentation updated
