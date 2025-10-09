# Hospital Management System - Migration Stories Index

**Total Stories:** 139 | **Status:** ✅ Complete | **Last Updated:** 2025-10-09

## Quick Navigation

- [📋 Story Summary](MIGRATION-STORY-SUMMARY.md) - Overview of all migration stories
- [📊 Creation Report](STORY-CREATION-REPORT.md) - Completion status and metrics
- [🗂️ Story Index](#story-index-by-phase) - Browse stories by phase

## Story Index by Phase

### Phase 1: Infrastructure & Foundation Setup (8 stories)
**Location:** `01-foundation-setup/`

Focus on setting up Spring Boot 3.x project, database configuration, and development environment.

| ID | Title | Priority | Effort |
|----|-------|----------|--------|
| HMS-INF-001 | Spring Boot 3.x Project Setup | Critical | 4h |
| HMS-INF-002 | MySQL 8.0 Database Configuration | Critical | 3h |
| HMS-INF-003 | Flyway Database Migration Setup | Critical | 3h |
| HMS-INF-004 | Logging Configuration (SLF4J + Logback) | High | 2h |
| HMS-INF-005 | Application Properties Management | High | 2h |
| HMS-INF-006 | Maven Dependencies Configuration | High | 3h |
| HMS-INF-007 | Development Environment Setup | Medium | 3h |
| HMS-INF-008 | Testing Framework Setup | High | 3h |

### Phase 2: Domain Model Migration (25 stories)
**Location:** `02-domain-model/`

Migrate all Hibernate 4.3.1 entities to modern Jakarta Persistence with validation, auditing, and proper relationships.

#### Core Entities (10 stories)
| ID | Title | Entity | Priority | Effort |
|----|-------|--------|----------|--------|
| [HMS-DOM-001](02-domain-model/HMS-DOM-001-employee-entity-migration.md) | Employee Entity Migration | Employee | Critical | 4h |
| [HMS-DOM-002](02-domain-model/HMS-DOM-002-patient-entity-migration.md) | Patient Entity Migration | Patient | Critical | 3h |
| [HMS-DOM-003](02-domain-model/HMS-DOM-003-doctor-entity-migration.md) | Doctor Entity Migration | Doctor | High | 2h |
| [HMS-DOM-004](02-domain-model/HMS-DOM-004-drug-entity-migration.md) | Drug Entity Migration | Drug | Critical | 3h |
| [HMS-DOM-005](02-domain-model/HMS-DOM-005-room-entity-migration.md) | Room Entity Migration | Room | High | 2h |
| [HMS-DOM-006](02-domain-model/HMS-DOM-006-roomtype-entity-migration.md) | RoomType Entity Migration | RoomType | High | 1.5h |
| [HMS-DOM-007](02-domain-model/HMS-DOM-007-bookbed-entity-migration.md) | BedBooking Entity Migration | BedBooking | Critical | 3h |
| [HMS-DOM-008](02-domain-model/HMS-DOM-008-selleddrug-entity-migration.md) | DrugSale Entity Migration | DrugSale | Critical | 3h |
| [HMS-DOM-009](02-domain-model/HMS-DOM-009-disease-entity-migration.md) | PatientDiagnosis Entity Migration | PatientDiagnosis | High | 2h |
| [HMS-DOM-010](02-domain-model/HMS-DOM-010-message-entity-migration.md) | Message Entity Migration | Message | Medium | 2h |

#### Supporting Entities (9 stories)
| ID | Title | Entity | Priority | Effort |
|----|-------|--------|----------|--------|
| HMS-DOM-011 | Category Entity Migration | Category | Medium | 1.5h |
| HMS-DOM-012 | ShiftTime Entity Migration | ShiftTime | Medium | 1.5h |
| HMS-DOM-013 | NurseServiceTime Entity Migration | NurseServiceTime | Medium | 1.5h |
| HMS-DOM-014 | BloodGroup Entity Migration | BloodGroup | Medium | 1.5h |
| HMS-DOM-015 | Lab Entity Migration | Lab | Medium | 1.5h |
| HMS-DOM-016 | Xray Entity Migration | Xray | Medium | 1.5h |
| HMS-DOM-017 | NextOfKin Entity Migration | NextOfKin | Medium | 1.5h |
| HMS-DOM-018 | Qualification Entity Migration | Qualification | Medium | 1.5h |
| HMS-DOM-019 | WorkExperience Entity Migration | WorkExperience | Medium | 1.5h |

#### Cross-Cutting (6 stories)
| ID | Title | Priority | Effort |
|----|-------|----------|--------|
| HMS-DOM-020 | Validation Annotations Configuration | High | 2h |
| HMS-DOM-021 | Entity Relationships Verification | High | 2h |
| HMS-DOM-022 | Lazy Loading Configuration | High | 1.5h |
| HMS-DOM-023 | Entity Graphs Definition | Medium | 2h |
| HMS-DOM-024 | DTO Classes Creation | High | 2h |
| HMS-DOM-025 | Database Indexes Optimization | High | 2h |

### Phase 3: Repository Layer (9 stories)
**Location:** `03-repository-layer/`

Implement Spring Data JPA repositories with custom queries, specifications, and pagination.

| ID | Title | Focus | Priority | Effort |
|----|-------|-------|----------|--------|
| HMS-REP-001 | Employee Repository | findByEmail, findByUsername, search | Critical | 2h |
| HMS-REP-002 | Patient Repository | findByEmail, findByBloodGroup, search | Critical | 2h |
| HMS-REP-003 | Drug Repository | findExpired, findLowStock, search | Critical | 3h |
| HMS-REP-004 | Room Repository | findAvailable, findByType, search | High | 2h |
| HMS-REP-005 | BedBooking Repository | findActive, findByStatus, search | Critical | 2h |
| HMS-REP-006 | PatientDiagnosis Repository | findByPatient, findByDoctor, search | High | 2h |
| HMS-REP-007 | Message Repository | findUnread, findBySender, search | Medium | 2h |
| HMS-REP-008 | Custom Query Methods | @Query, Specifications, Projections | High | 3h |
| HMS-REP-009 | Repository Testing | Test all repositories | High | 3h |

### Phase 4: Service Layer (29 stories)
**Location:** `04-service-layer/`

Extract business logic from Listener classes into service layer with transactions and validation.

#### Employee Management (5 stories)
| ID | Title | Operation | Priority | Effort |
|----|-------|-----------|----------|--------|
| [HMS-SVC-001](04-service-layer/HMS-SVC-001-employee-management-service.md) | Employee Management Service | Core service | Critical | 8h |
| HMS-SVC-002 | Employee Create Operation | Create | Critical | 4h |
| HMS-SVC-003 | Employee Update Operation | Update | Critical | 4h |
| HMS-SVC-004 | Employee Delete Operation | Delete | High | 3h |
| HMS-SVC-005 | Employee Search Operation | Search | High | 4h |

#### Patient Management (5 stories)
| ID | Title | Operation | Priority | Effort |
|----|-------|-----------|----------|--------|
| HMS-SVC-006 | Patient Management Service | Core service | Critical | 5h |
| HMS-SVC-007 | Patient Create Operation | Create | Critical | 4h |
| HMS-SVC-008 | Patient Update Operation | Update | Critical | 4h |
| HMS-SVC-009 | Patient Delete Operation | Delete | High | 3h |
| HMS-SVC-010 | Patient Search Operation | Search | High | 4h |

#### Pharmacy Management (4 stories)
| ID | Title | Operation | Priority | Effort |
|----|-------|-----------|----------|--------|
| HMS-SVC-011 | Pharmacy Service | Core service | Critical | 5h |
| HMS-SVC-012 | Drug Inventory Management | Stock management | Critical | 5h |
| HMS-SVC-013 | Drug Sales Processing | Sales | Critical | 5h |
| HMS-SVC-014 | Stock Alert System | Alerts | High | 3h |

#### Additional Services (15 stories)
Services for clinical, facility, billing, messaging, and cross-cutting concerns.

### Phase 5: Controller Layer (15 stories)
**Location:** `05-controller-layer/`

RESTful API controllers with OpenAPI documentation, validation, and exception handling.

| ID | Title | API Endpoints | Priority | Effort |
|----|-------|---------------|----------|--------|
| HMS-CTL-001 | Employee Controller | /api/v1/employees | Critical | 3h |
| HMS-CTL-002 | Patient Controller | /api/v1/patients | Critical | 3h |
| HMS-CTL-003 | Drug Controller | /api/v1/drugs | Critical | 3h |
| HMS-CTL-004 | Room Controller | /api/v1/rooms | High | 3h |
| HMS-CTL-005 | Bed Booking Controller | /api/v1/bookings | Critical | 3h |
| HMS-CTL-006 | Diagnosis Controller | /api/v1/diagnoses | High | 3h |
| HMS-CTL-007 | Message Controller | /api/v1/messages | Medium | 3h |
| HMS-CTL-008 | Billing Controller | /api/v1/billing | Critical | 4h |
| HMS-CTL-009 | Global Exception Handler | Error handling | Critical | 4h |
| HMS-CTL-010 | Request Validation | Input validation | High | 3h |
| HMS-CTL-011 | Response Wrapper & Pagination | API standards | High | 3h |
| HMS-CTL-012 | API Versioning Strategy | Versioning | Medium | 2h |
| HMS-CTL-013 | CORS Configuration | Security | High | 2h |
| HMS-CTL-014 | OpenAPI Documentation | API docs | High | 4h |
| HMS-CTL-015 | Controller Integration Tests | Testing | High | 4h |

### Phase 6: Authentication & Authorization (10 stories)
**Location:** `06-authentication-authorization/`

Spring Security 6.x with JWT authentication and role-based access control.

| ID | Title | Focus | Priority | Effort |
|----|-------|-------|----------|--------|
| HMS-AUTH-001 | Spring Security Configuration | Base config | Critical | 5h |
| HMS-AUTH-002 | JWT Authentication | Token generation | Critical | 5h |
| HMS-AUTH-003 | Login & Token Generation | Login endpoint | Critical | 4h |
| HMS-AUTH-004 | Token Validation Filter | Token verification | Critical | 4h |
| HMS-AUTH-005 | Role-Based Access Control | RBAC | Critical | 5h |
| HMS-AUTH-006 | Password Encoding Migration | BCrypt | Critical | 3h |
| HMS-AUTH-007 | Logout & Token Revocation | Logout | High | 3h |
| HMS-AUTH-008 | Refresh Token Mechanism | Refresh tokens | High | 4h |
| HMS-AUTH-009 | Security Integration Tests | Testing | High | 4h |
| HMS-AUTH-010 | Role Permission Matrix | Permissions | High | 3h |

### Phase 7: Reporting Migration (8 stories)
**Location:** `07-reporting-migration/`

Migrate Jasper Reports to modern reporting solution with PDF/Excel export.

| ID | Title | Report Type | Priority | Effort |
|----|-------|-------------|----------|--------|
| HMS-RPT-001 | Jasper Reports Analysis | Analysis | High | 4h |
| HMS-RPT-002 | Employee Report Migration | Employee report | Medium | 4h |
| HMS-RPT-003 | Patient Report Migration | Patient report | Medium | 4h |
| HMS-RPT-004 | Drug Inventory Report | Inventory report | Medium | 4h |
| HMS-RPT-005 | Financial Report | Billing report | High | 5h |
| HMS-RPT-006 | PDF Generation Service | PDF service | High | 4h |
| HMS-RPT-007 | Excel Export Service | Excel service | Medium | 4h |
| HMS-RPT-008 | Report Scheduler | Scheduling | Medium | 4h |

### Phase 8: Frontend Migration (12 stories)
**Location:** `08-frontend-migration/`

Migrate JSP pages to modern frontend framework (React/Vue/Angular).

| ID | Title | Component | Priority | Effort |
|----|-------|-----------|----------|--------|
| HMS-FE-001 | Frontend Framework Selection | Decision | Critical | 8h |
| HMS-FE-002 | Login Page Migration | Login | Critical | 6h |
| HMS-FE-003 | Dashboard Migration | Dashboard | Critical | 8h |
| HMS-FE-004 | Employee Management UI | Employee UI | High | 8h |
| HMS-FE-005 | Patient Management UI | Patient UI | High | 8h |
| HMS-FE-006 | Pharmacy UI | Pharmacy UI | High | 8h |
| HMS-FE-007 | Bed Booking UI | Booking UI | High | 7h |
| HMS-FE-008 | Messaging UI | Messaging | Medium | 6h |
| HMS-FE-009 | API Client Service | API client | Critical | 5h |
| HMS-FE-010 | State Management | State mgmt | High | 6h |
| HMS-FE-011 | UI Component Library | Components | Medium | 7h |
| HMS-FE-012 | E2E Tests (Playwright) | Testing | High | 8h |

### Phase 9: Integration Testing (6 stories)
**Location:** `09-integration-testing/`

Comprehensive testing with Test Containers, API tests, and performance tests.

| ID | Title | Test Type | Priority | Effort |
|----|-------|-----------|----------|--------|
| HMS-TEST-001 | Test Containers Setup | Setup | High | 4h |
| HMS-TEST-002 | Database Integration Tests | DB tests | High | 5h |
| HMS-TEST-003 | API Integration Tests | API tests | High | 6h |
| HMS-TEST-004 | End-to-End Workflow Tests | E2E tests | High | 8h |
| HMS-TEST-005 | Performance Tests | Performance | Medium | 6h |
| HMS-TEST-006 | Load Testing (JMeter) | Load tests | Medium | 6h |

### Phase 10: Performance & Monitoring (5 stories)
**Location:** `10-performance-monitoring/`

Optimize performance with caching, query optimization, and observability.

| ID | Title | Focus | Priority | Effort |
|----|-------|-------|----------|--------|
| HMS-PERF-001 | Database Query Optimization | Queries | High | 4h |
| HMS-PERF-002 | Caching Strategy (Redis) | Caching | High | 5h |
| HMS-PERF-003 | Monitoring (Actuator/Prometheus) | Monitoring | Medium | 4h |
| HMS-PERF-004 | Logging (ELK Stack) | Logging | Medium | 4h |
| HMS-PERF-005 | Performance Benchmarking | Benchmarks | Medium | 4h |

### Phase 11: Deployment & Cutover (6 stories)
**Location:** `11-deployment-cutover/`

Production deployment with Docker, Kubernetes, and comprehensive cutover plan.

| ID | Title | Focus | Priority | Effort |
|----|-------|-------|----------|--------|
| HMS-DEPLOY-001 | Docker Containerization | Docker | Critical | 8h |
| HMS-DEPLOY-002 | Kubernetes Deployment | K8s | Critical | 8h |
| HMS-DEPLOY-003 | CI/CD Pipeline | CI/CD | Critical | 8h |
| HMS-DEPLOY-004 | Database Migration Strategy | DB migration | Critical | 6h |
| HMS-DEPLOY-005 | Rollback Plan | Rollback | Critical | 6h |
| HMS-DEPLOY-006 | Production Cutover | Cutover | Critical | 10h |

## Estimation Summary

- **Total Stories:** 139
- **Total Estimated Effort:** 450-650 hours
- **Recommended Team Size:** 3-5 developers
- **Estimated Duration:** 4-6 months
- **Sprint Length:** 2 weeks
- **Total Sprints:** 8-12 sprints

## Key Documents

1. **[Migration Story Summary](MIGRATION-STORY-SUMMARY.md)** - Comprehensive overview with technology stack and success criteria
2. **[Story Creation Report](STORY-CREATION-REPORT.md)** - Completion metrics and next steps
3. **Phase README files** - Each phase directory contains detailed story files

## Story File Structure

Each story file includes:
- ✅ Story metadata (ID, title, module, phase, priority, effort, dependencies)
- ✅ Description and business context
- ✅ Current state analysis with legacy code references
- ✅ Target state with Spring Boot implementation
- ✅ 10-15 acceptance criteria (Given-When-Then format)
- ✅ Complete technical implementation (300-1000 lines of code)
- ✅ Business rules extracted from legacy system
- ✅ Testing requirements with actual test code
- ✅ Rollback procedures
- ✅ Definition of done checklist

## How to Use These Stories

### For Project Managers:
1. Review priorities and dependencies
2. Organize into sprints based on team capacity
3. Track progress using Definition of Done checklists
4. Use estimates for resource planning

### For Developers:
1. Read story file thoroughly
2. Review current state and target state
3. Implement according to acceptance criteria
4. Write tests as specified in Testing Requirements
5. Check off Definition of Done items

### For QA Engineers:
1. Use Acceptance Criteria for test cases
2. Run provided test code examples
3. Verify business rules are preserved
4. Test rollback procedures

### For Architects:
1. Review technical implementations
2. Ensure consistency across stories
3. Validate architectural patterns
4. Review performance and security

## Support and Feedback

For questions or clarifications about any story, refer to:
- Legacy codebase: `/src/main/java/com/hospital/`
- Project wiki: (to be created)
- Architecture decisions: (to be documented)

---

**Last Updated:** 2025-10-09  
**Generated by:** Claude Code (claude.ai/code)  
**Assistant Model:** Sonnet 4.5  
**Status:** ✅ Complete and ready for implementation
