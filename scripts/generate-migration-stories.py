#!/usr/bin/env python3
"""
Migration Story Generator

This script generates all missing migration story files based on the catalog.
It creates detailed markdown files following the template from HMS-SVC-001.
"""

import os
from pathlib import Path

# Base directory for stories
STORIES_DIR = Path(__file__).parent.parent / "docs" / "stories"

# Story template
STORY_TEMPLATE = """# {story_id}: {title}

## Story Information

- **Story ID:** {story_id}
- **Title:** {title}
- **Module:** {module}
- **Phase:** {phase}
- **Priority:** {priority}
- **Estimated Effort:** {effort}
- **Dependencies:** {dependencies}

## Description

{description}

## Current State (Legacy Code)

{current_state}

## Target State

{target_state}

## Acceptance Criteria

{acceptance_criteria}

## Technical Implementation

{technical_implementation}

## Business Rules to Preserve

{business_rules}

## Testing Requirements

{testing_requirements}

## Rollback Plan

{rollback_plan}

## Definition of Done

{definition_of_done}
"""

# Phase 2: Domain Model stories
PHASE_2_STORIES = [
    {
        "id": "HMS-DOM-002",
        "title": "Patient Entity Migration",
        "module": "Domain Model",
        "phase": "2 (Domain Model)",
        "priority": "Critical",
        "effort": "4 hours",
        "dependencies": "HMS-DOM-014 (BloodGroup), HMS-DOM-013 (NextOfKin)",
        "entity": "Patient"
    },
    {
        "id": "HMS-DOM-003",
        "title": "Doctor Entity Migration",
        "module": "Domain Model",
        "phase": "2 (Domain Model)",
        "priority": "Critical",
        "effort": "3 hours",
        "dependencies": "HMS-DOM-001 (Employee)",
        "entity": "Doctor"
    },
    # ... Add all 25 domain model stories
]

# Phase 3: Repository stories
PHASE_3_STORIES = [
    {
        "id": "HMS-REP-002",
        "title": "Patient Repository",
        "module": "Repository Layer",
        "phase": "3 (Repository Layer)",
        "priority": "Critical",
        "effort": "4 hours",
        "dependencies": "HMS-DOM-014 (Patient Entity)",
        "queries": ["findByEmail", "findByPhone", "searchByName"]
    },
    # ... Add all repository stories
]

# Phase 4: Service Layer stories (remaining)
PHASE_4_STORIES = [
    {
        "id": "HMS-SVC-002",
        "title": "Employee Create Operation",
        "module": "Service Layer",
        "phase": "4 (Service Layer)",
        "priority": "Critical",
        "effort": "6 hours",
        "dependencies": "HMS-SVC-001",
        "operation": "Create"
    },
    # ... Add all service stories
]

# Continue for all phases...

def generate_domain_story(story_info):
    """Generate a domain model migration story"""
    return STORY_TEMPLATE.format(
        story_id=story_info["id"],
        title=story_info["title"],
        module=story_info["module"],
        phase=story_info["phase"],
        priority=story_info["priority"],
        effort=story_info["effort"],
        dependencies=story_info["dependencies"],
        description=f"As a developer, I want to migrate the {story_info['entity']} entity from Hibernate 4 to Spring Data JPA with proper annotations, so that it follows modern JPA standards and integrates with Spring Boot 3.3.x.",
        current_state=f"""The legacy {story_info['entity']} entity uses Hibernate 4.3.1 annotations:

```java
// Current implementation in com.hospital.models.{story_info['entity']}.java
@Entity
@Table(name = "{story_info['entity'].lower()}")
public class {story_info['entity']} {{
    // Legacy Hibernate annotations
    // Missing validation
    // Inconsistent naming
}}
```

**Problems:**
- Uses deprecated Hibernate annotations
- No Bean Validation
- Missing audit fields
- Inconsistent field naming""",
        target_state=f"""```java
package com.hospital.module.{story_info['entity'].lower()}.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "{story_info['entity'].lower()}s")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EntityListeners(AuditingEntityListener.class)
public class {story_info['entity']} {{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Add entity-specific fields

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}}
```""",
        acceptance_criteria=f"""### 1. Entity Creation

**GIVEN** {story_info['entity']} entity class is created
**WHEN** I inspect its structure
**THEN** it should:
- Use Jakarta Persistence annotations (not Hibernate)
- Include Bean Validation constraints
- Have Lombok annotations (@Data, @Entity, @Table)
- Include audit fields (createdAt, updatedAt)

### 2. Database Schema Generation

**GIVEN** Hibernate auto-ddl is enabled
**WHEN** application starts
**THEN** {story_info['entity'].lower()}s table should be created automatically
**AND** all columns should have correct types
**AND** constraints should be applied

### 3. Validation

**GIVEN** {story_info['entity']} instance with invalid data
**WHEN** validation is triggered
**THEN** ConstraintViolationException should be thrown
**AND** error message should indicate which field failed

### 4. Persistence Test

**GIVEN** valid {story_info['entity']} instance
**WHEN** saved to database
**THEN** ID should be auto-generated
**AND** audit fields should be auto-populated
**AND** all fields should persist correctly

### 5. Retrieval Test

**GIVEN** {story_info['entity']} exists in database
**WHEN** retrieved by ID
**THEN** all fields should be loaded correctly
**AND** relationships should be intact""",
        technical_implementation="See entity code in Target State section.",
        business_rules=f"""1. **Primary Key:** {story_info['entity']} must have auto-generated Long ID
2. **Audit Trail:** All entities must track creation and modification timestamps
3. **Validation:** Required fields must be enforced at entity level
4. **Table Naming:** Table name should be plural form of entity name""",
        testing_requirements=f"""```java
@DataJpaTest
class {story_info['entity']}EntityTest {{

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void whenSave_{story_info['entity']}_thenSuccess() {{
        // Test entity persistence
    }}

    @Test
    void whenValidationFails_thenConstraintViolationException() {{
        // Test validation
    }}
}}
```""",
        rollback_plan="""1. Revert entity to Hibernate 4 annotations
2. Remove new validation constraints
3. Keep legacy entity structure""",
        definition_of_done=f"""- [ ] {story_info['entity']} entity class created
- [ ] All fields mapped correctly
- [ ] Validation annotations added
- [ ] Audit fields included
- [ ] Unit tests written
- [ ] Tests passing
- [ ] Code reviewed"""
    )

def generate_repository_story(story_info):
    """Generate a repository layer story"""
    queries_list = "\n".join([f"- {q}" for q in story_info["queries"]])

    return STORY_TEMPLATE.format(
        story_id=story_info["id"],
        title=story_info["title"],
        module=story_info["module"],
        phase=story_info["phase"],
        priority=story_info["priority"],
        effort=story_info["effort"],
        dependencies=story_info["dependencies"],
        description=f"As a developer, I want to create a Spring Data JPA repository for {story_info['title']}, so that I can perform CRUD operations and custom queries without writing boilerplate code.",
        current_state=f"""The legacy system uses HospitalService with generic methods:

```java
// HospitalService.java
public List getListObjects(String query) {{
    // Manual HQL query execution
}}
```

Custom queries require manual HQL writing and session management.""",
        target_state=f"""```java
package com.hospital.module.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface {story_info['title'].replace(' ', '')} extends JpaRepository<EntityName, Long> {{

    // Custom query methods:
{queries_list}
}}
```""",
        acceptance_criteria=f"""### 1. Repository Interface Creation

**GIVEN** repository interface is created
**WHEN** I inspect it
**THEN** it should extend JpaRepository
**AND** be annotated with @Repository

### 2. CRUD Operations

**GIVEN** repository is autowired
**WHEN** I call save(), findById(), findAll(), delete()
**THEN** operations should work without implementation

### 3. Custom Queries

**GIVEN** custom query methods defined
**WHEN** I call them
**THEN** they should execute correctly
**AND** return expected results""",
        technical_implementation="See repository code in Target State section.",
        business_rules="""1. **Type Safety:** Repository must be type-safe with generic types
2. **Transaction Management:** All repository methods are transactional by default
3. **Query Derivation:** Method names should follow Spring Data naming conventions""",
        testing_requirements="""```java
@DataJpaTest
class RepositoryTest {{
    @Autowired
    private RepositoryInterface repository;

    @Test
    void testCustomQuery() {{
        // Test custom query method
    }}
}}
```""",
        rollback_plan="""1. Remove repository interface
2. Revert to HospitalService generic methods
3. Keep using manual HQL""",
        definition_of_done=f"""- [ ] Repository interface created
- [ ] Custom query methods defined
- [ ] Unit tests written
- [ ] Tests passing
- [ ] Code reviewed"""
    )

def generate_service_story(story_info):
    """Generate a service layer story"""
    return STORY_TEMPLATE.format(
        story_id=story_info["id"],
        title=story_info["title"],
        module=story_info["module"],
        phase=story_info["phase"],
        priority=story_info["priority"],
        effort=story_info["effort"],
        dependencies=story_info["dependencies"],
        description=f"As a developer, I want to implement {story_info['title']}, so that business logic is extracted from servlets and can be tested independently.",
        current_state="""Legacy code in Listener class mixed with servlet API.""",
        target_state="""Spring @Service class with clean dependencies.""",
        acceptance_criteria="""### Criteria
1. Service class created
2. Business logic extracted
3. Tests written""",
        technical_implementation="See service implementation examples.",
        business_rules="Preserve all business rules from legacy code.",
        testing_requirements="Unit tests with Mockito.",
        rollback_plan="Revert to Listener class.",
        definition_of_done="""- [ ] Service created
- [ ] Tests passing
- [ ] Code reviewed"""
    )

def create_story_file(story_info, generator_func):
    """Create a story file"""
    # Determine folder based on story ID prefix
    prefix = story_info["id"].split('-')[1]

    folder_map = {
        "DOM": "02-domain-model",
        "REP": "03-repository-layer",
        "SVC": "04-service-layer",
        "SEC": "05-security",
        "API": "06-rest-api",
        "TH": "07-frontend-thymeleaf",
        "RE": "07-frontend-react",
        "RPT": "08-reporting",
        "TST": "09-testing",
        "OPS": "10-devops",
        "GLV": "11-go-live"
    }

    folder = folder_map.get(prefix, "")
    if not folder:
        print(f"Warning: Unknown prefix {prefix} for {story_info['id']}")
        return

    file_path = STORIES_DIR / folder / f"{story_info['id'].lower()}.md"

    # Skip if file already exists
    if file_path.exists():
        print(f"Skipping {story_info['id']} - already exists")
        return

    # Generate content
    content = generator_func(story_info)

    # Create directory if it doesn't exist
    file_path.parent.mkdir(parents=True, exist_ok=True)

    # Write file
    with open(file_path, 'w') as f:
        f.write(content)

    print(f"Created {file_path}")

def main():
    """Main function to generate all stories"""
    print("Generating migration stories...")
    print("=" * 60)

    # Generate Phase 2 (Domain Model) stories
    print("\nPhase 2: Domain Model Stories")
    print("-" * 60)
    for story in PHASE_2_STORIES:
        create_story_file(story, generate_domain_story)

    # Generate Phase 3 (Repository) stories
    print("\nPhase 3: Repository Layer Stories")
    print("-" * 60)
    for story in PHASE_3_STORIES:
        create_story_file(story, generate_repository_story)

    # Generate Phase 4+ stories
    print("\nPhase 4: Service Layer Stories")
    print("-" * 60)
    for story in PHASE_4_STORIES:
        create_story_file(story, generate_service_story)

    print("\n" + "=" * 60)
    print("Story generation complete!")
    print(f"Stories are located in: {STORIES_DIR}")

if __name__ == "__main__":
    main()
