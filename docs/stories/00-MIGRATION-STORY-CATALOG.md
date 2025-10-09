# Hospital Management System - Migration Story Catalog

## Executive Summary

This document provides a comprehensive catalog of all user stories required to migrate the Hospital Management System from Java EE 7 monolith to Spring Boot 3.3.x Modular Monolith architecture.

### Migration Overview

- **Current System:** Java 8, Java EE 7, Hibernate 4.3.1, JSP, 51 Java files, 45 JSP files
- **Target System:** Java 21, Spring Boot 3.3.x, Spring Data JPA, Thymeleaf/React
- **Total Stories:** 150+ stories across 11 phases
- **Estimated Duration:** 30-36 weeks
- **Target Test Coverage:** 70%+

### Key Metrics

| Metric | Current | Target |
|--------|---------|--------|
| **Lines of Code** | ~15,000 | ~18,000 (with tests) |
| **Test Coverage** | 0% | 70%+ |
| **Entities** | 25 | 25 (migrated to JPA) |
| **Action Types** | 32 | 32 (REST endpoints) |
| **User Roles** | 6 | 6 (Spring Security) |
| **JSP Pages** | 45 | 0 (replaced with Thymeleaf/React) |

## Business Rules Inventory

### Critical Business Rules to Preserve

1. **Employee Management**
   - Email must be unique across all employees
   - Password must be encrypted (BCrypt)
   - Employee type determines role (Doctor, Nurse, Pharmacist, etc.)
   - Cascade delete qualifications and work experiences
   - Photo stored as Base64 encoded string

2. **Patient Management**
   - Patient registration requires next of kin information
   - Blood group is required
   - Phone number must be unique
   - Patient deletion must cascade to messages and diseases

3. **Pharmacy Management**
   - Drug quantity sold must be less than available stock
   - Stock level alert when quantity <= 50 units
   - Drug expiry date must be in the future
   - Invoice generation deletes sold drug records (business rule!)

4. **Room Management**
   - Available beds = Total beds - Booked beds
   - Cannot delete room with active bookings
   - Booking status tracks payment (true = paid, false = unpaid)

5. **Clinical Management**
   - Disease records linked to doctor (employee) and patient
   - Disease date automatically set to current date
   - Doctor must be authenticated to add/update diseases

6. **Billing/Accounting**
   - Checking patient fees toggles payment status
   - Payment releases bed (increments available beds)

7. **Messaging System**
   - Messages can be sent to individual employees or all employees of a role
   - Message status tracks read/unread
   - Unread messages count displayed

8. **Authentication**
   - Login checks both email and username fields
   - Password change requires current password verification
   - Session-based authentication (to be replaced with JWT)

## Migration Phases

### Phase 1: Foundation & Setup (2 weeks)

**Goal:** Establish Spring Boot project with core infrastructure

| Story ID | Title | Priority | Effort |
|----------|-------|----------|--------|
| HMS-INF-001 | Spring Boot Project Setup | Critical | 4h |
| HMS-INF-002 | Database Configuration & Connection Pooling | Critical | 3h |
| HMS-INF-003 | Global Exception Handling Framework | High | 4h |
| HMS-INF-004 | Centralized Logging Configuration | Medium | 3h |
| HMS-INF-005 | API Versioning Strategy | Medium | 2h |
| HMS-INF-006 | DTO Mapper Configuration (MapStruct) | High | 4h |
| HMS-INF-007 | Validation Framework Setup | High | 3h |
| HMS-INF-008 | Development & Testing Profiles | Medium | 2h |

**Phase 1 Total:** 8 stories, 25 hours

### Phase 2: Domain Model Migration (2 weeks)

**Goal:** Migrate all 25 entity classes from Hibernate 4 to modern JPA with proper relationships

#### Core Entities (Week 1)

| Story ID | Title | Entity | Dependencies | Priority | Effort |
|----------|-------|--------|--------------|----------|--------|
| HMS-DOM-001 | Employee Entity Migration | Employee | None | Critical | 4h |
| HMS-DOM-002 | Category Entity Migration | Category | None | Critical | 2h |
| HMS-DOM-003 | Qualification Entity Migration | Qualification | Employee | Critical | 3h |
| HMS-DOM-004 | WorkExperience Entity Migration | WorkExperience | Employee | Critical | 3h |
| HMS-DOM-005 | Doctor Entity Migration | Doctor | Employee | Critical | 3h |
| HMS-DOM-006 | Nurse Entity Migration | Nurse | Employee | Critical | 3h |
| HMS-DOM-007 | Pharmacist Entity Migration | Pharmacist | Employee | Critical | 3h |
| HMS-DOM-008 | Receptionist Entity Migration | Receptionist | Employee | Critical | 3h |
| HMS-DOM-009 | Accountant Entity Migration | Accountant | Employee | Critical | 3h |
| HMS-DOM-010 | Lab Entity Migration | Lab | Employee | Critical | 3h |
| HMS-DOM-011 | Xray Entity Migration | Xray | Employee | Critical | 3h |

#### Patient & Clinical Entities (Week 2)

| Story ID | Title | Entity | Dependencies | Priority | Effort |
|----------|-------|--------|--------------|----------|--------|
| HMS-DOM-012 | BloodGroup Entity Migration | BloodGroup | None | Critical | 2h |
| HMS-DOM-013 | NextOfKin Entity Migration | NextOfKin | None | Critical | 2h |
| HMS-DOM-014 | Patient Entity Migration | Patient | BloodGroup, NextOfKin | Critical | 4h |
| HMS-DOM-015 | Disease Entity Migration | Disease | Patient, Employee | Critical | 3h |
| HMS-DOM-016 | RoomType Entity Migration | RoomType | None | Critical | 2h |
| HMS-DOM-017 | Room Entity Migration | Room | RoomType | Critical | 3h |
| HMS-DOM-018 | BookBed Entity Migration | BookBed | Patient, Room | Critical | 4h |
| HMS-DOM-019 | Drug Entity Migration | Drug | Employee | Critical | 3h |
| HMS-DOM-020 | SelledDrug Entity Migration | SelledDrug | Drug, Patient, Pharmacist | Critical | 4h |
| HMS-DOM-021 | PatientDrugInvoice Entity Migration | PatientDrugInvoice | SelledDrug | High | 3h |
| HMS-DOM-022 | Message Entity Migration | Message | Employee, Patient | Critical | 4h |
| HMS-DOM-023 | ShiftTime Entity Migration | ShiftTime | None | Medium | 2h |
| HMS-DOM-024 | NurseServiceTime Entity Migration | NurseServiceTime | Nurse, ShiftTime | Medium | 3h |
| HMS-DOM-025 | Entity Relationship Validation | All | All | Critical | 4h |

**Phase 2 Total:** 25 stories, 75 hours

### Phase 3: Repository Layer (2 weeks)

**Goal:** Create Spring Data JPA repositories with custom query methods

| Story ID | Title | Repository | Custom Queries | Priority | Effort |
|----------|-------|------------|----------------|----------|--------|
| HMS-REP-001 | Employee Repository | EmployeeRepository | findByEmail, findByUsername, findByCategory | Critical | 4h |
| HMS-REP-002 | Patient Repository | PatientRepository | findByEmail, findByPhone, searchByName | Critical | 4h |
| HMS-REP-003 | Drug Repository | DrugRepository | findByNameContaining, findByQuantityLessThan, findExpiredDrugs | Critical | 4h |
| HMS-REP-004 | Room Repository | RoomRepository | findAvailableRooms, findByRoomType | Critical | 3h |
| HMS-REP-005 | Disease Repository | DiseaseRepository | findByPatient, findByEmployee, findByDateRange | High | 3h |
| HMS-REP-006 | Message Repository | MessageRepository | findUnreadMessages, findByToEmployee, findByFromEmployee | High | 4h |
| HMS-REP-007 | SelledDrug Repository | SelledDrugRepository | findByPatient, findByPharmatiest, calculateTotalSales | High | 4h |
| HMS-REP-008 | BookBed Repository | BookBedRepository | findByPatient, findByRoom, findUnpaidBookings | High | 3h |
| HMS-REP-009 | Repository Integration Tests | All | N/A | Critical | 6h |

**Phase 3 Total:** 9 stories, 35 hours

### Phase 4: Service Layer (4 weeks)

**Goal:** Extract business logic from Listener classes into Spring @Service components

#### Week 1: Employee Management Module

| Story ID | Title | From | Business Logic | Priority | Effort |
|----------|-------|------|----------------|----------|--------|
| HMS-SVC-001 | Employee Management Service | AdminListener.addEmployee | Create employee with photo, qualifications, work experience | Critical | 8h |
| HMS-SVC-002 | Employee Update Service | AdminListener.updateEmployee | Update employee, handle photo, cascade qualifications | Critical | 8h |
| HMS-SVC-003 | Employee Delete Service | AdminListener.deleteEmployee | Delete employee, cascade delete messages | Critical | 6h |
| HMS-SVC-004 | Employee Search Service | HospitalService.getEmployees | Search employees by role, name, category | High | 6h |
| HMS-SVC-005 | Password Management Service | UserListener.changePassword | Change password with current password verification | High | 4h |

#### Week 2: Patient Management Module

| Story ID | Title | From | Business Logic | Priority | Effort |
|----------|-------|------|----------------|----------|--------|
| HMS-SVC-006 | Patient Management Service | ReceptioniestListener.addpatient | Create patient with next of kin, blood group | Critical | 6h |
| HMS-SVC-007 | Patient Update Service | ReceptioniestListener.updatePatient | Update patient and next of kin | Critical | 6h |
| HMS-SVC-008 | Patient Delete Service | ReceptioniestListener.deletePatient | Delete patient, cascade messages | Critical | 4h |
| HMS-SVC-009 | Bed Booking Service | ReceptioniestListener.bookBed | Book bed, decrement available beds | Critical | 8h |
| HMS-SVC-010 | Bed Booking Update Service | ReceptioniestListener.updateBookedBed | Update bed booking | High | 6h |
| HMS-SVC-011 | Bed Booking Delete Service | ReceptioniestListener.deleteBookedBed | Delete booking, increment available beds | High | 6h |

#### Week 3: Pharmacy Management Module

| Story ID | Title | From | Business Logic | Priority | Effort |
|----------|-------|------|----------------|----------|--------|
| HMS-SVC-012 | Drug Management Service | PharmatiestListener.addDrug | Add drug with expiry validation | Critical | 6h |
| HMS-SVC-013 | Drug Update Service | PharmatiestListener.updateDrug | Update drug details | Critical | 6h |
| HMS-SVC-014 | Drug Delete Service | PharmatiestListener.deleteDrug | Delete drug (check no active sales) | High | 4h |
| HMS-SVC-015 | Drug Sale Service | PharmatiestListener.sellDrug | Sell drug, validate stock, decrement quantity, alert if low stock | Critical | 10h |
| HMS-SVC-016 | Drug Sale Update Service | PharmatiestListener.updateSellDrug | Update sold drug record | High | 6h |
| HMS-SVC-017 | Drug Sale Delete Service | PharmatiestListener.deleteSellDrug | Reverse drug sale (refund scenario) | Medium | 4h |
| HMS-SVC-018 | Drug Invoice Service | PharmatiestListener.getDrugInvoice | Generate invoice, delete sold records | Critical | 8h |

#### Week 4: Clinical, Messaging, Room, Billing Modules

| Story ID | Title | From | Business Logic | Priority | Effort |
|----------|-------|------|----------------|----------|--------|
| HMS-SVC-019 | Disease Management Service | DoctorListener.addDiesease | Add disease record for patient | Critical | 6h |
| HMS-SVC-020 | Disease Update Service | DoctorListener.updateDiesease | Update disease record | High | 4h |
| HMS-SVC-021 | Disease Delete Service | DoctorListener.deleteDiesease | Delete disease record | High | 4h |
| HMS-SVC-022 | Room Management Service | AdminListener.addRoom | Add room with available beds tracking | High | 6h |
| HMS-SVC-023 | Room Update Service | AdminListener.updateRoom | Update room details | High | 4h |
| HMS-SVC-024 | Room Delete Service | AdminListener.deleteRoom | Delete room, cascade bookings | High | 4h |
| HMS-SVC-025 | Message Compose Service | UserListener.composeEmail | Compose message to employee or all of role | High | 8h |
| HMS-SVC-026 | Message View Service | UserListener.viewMessage | View message, mark as read | Medium | 4h |
| HMS-SVC-027 | Billing Service | AccountancyListener.checkedPatientFees | Toggle payment status, release bed | Critical | 6h |
| HMS-SVC-028 | Nurse Service Time Management | AdminListener.addServiceTime | Add nurse shift assignment | Medium | 6h |
| HMS-SVC-029 | Service Time Update/Delete | AdminListener.updateServiceTime, deleteServiceTime | Update/delete shift | Medium | 4h |

**Phase 4 Total:** 29 stories, 178 hours

### Phase 5: Security Implementation (2 weeks)

**Goal:** Implement Spring Security with JWT authentication and role-based access control

| Story ID | Title | Description | Priority | Effort |
|----------|-------|-------------|----------|--------|
| HMS-SEC-001 | Spring Security Configuration | Configure security filter chain | Critical | 6h |
| HMS-SEC-002 | JWT Token Provider | Generate and validate JWT tokens | Critical | 8h |
| HMS-SEC-003 | JWT Authentication Filter | Extract and validate token from requests | Critical | 6h |
| HMS-SEC-004 | UserDetailsService Implementation | Load user by username/email | Critical | 4h |
| HMS-SEC-005 | Role-Based Authorization | Configure role hierarchy (Admin > Doctor > Nurse, etc.) | Critical | 6h |
| HMS-SEC-006 | Login Endpoint | POST /api/auth/login (replace servlet login) | Critical | 6h |
| HMS-SEC-007 | Password Encryption Migration | BCrypt password encoding | Critical | 4h |
| HMS-SEC-008 | Method-Level Security | @PreAuthorize annotations for services | High | 6h |
| HMS-SEC-009 | CORS Configuration | Allow frontend requests | High | 3h |
| HMS-SEC-010 | Security Integration Tests | Test authentication and authorization | Critical | 8h |

**Phase 5 Total:** 10 stories, 57 hours

### Phase 6: REST API Development (4 weeks)

**Goal:** Create RESTful endpoints for all 32 action types

#### Week 1: Employee API

| Story ID | Title | Endpoint | Method | Priority | Effort |
|----------|-------|----------|--------|----------|--------|
| HMS-API-001 | Create Employee API | POST /api/employees | POST | Critical | 6h |
| HMS-API-002 | Update Employee API | PUT /api/employees/{id} | PUT | Critical | 6h |
| HMS-API-003 | Delete Employee API | DELETE /api/employees/{id} | DELETE | Critical | 4h |
| HMS-API-004 | Get Employee API | GET /api/employees/{id} | GET | Critical | 3h |
| HMS-API-005 | List Employees API | GET /api/employees | GET | Critical | 4h |
| HMS-API-006 | Search Employees API | GET /api/employees/search?q={query} | GET | High | 4h |
| HMS-API-007 | Change Password API | POST /api/employees/{id}/password | POST | High | 4h |

#### Week 2: Patient API

| Story ID | Title | Endpoint | Method | Priority | Effort |
|----------|-------|----------|--------|----------|--------|
| HMS-API-008 | Create Patient API | POST /api/patients | POST | Critical | 6h |
| HMS-API-009 | Update Patient API | PUT /api/patients/{id} | PUT | Critical | 6h |
| HMS-API-010 | Delete Patient API | DELETE /api/patients/{id} | DELETE | Critical | 4h |
| HMS-API-011 | Get Patient API | GET /api/patients/{id} | GET | Critical | 3h |
| HMS-API-012 | List Patients API | GET /api/patients | GET | Critical | 4h |
| HMS-API-013 | Search Patients API | GET /api/patients/search?q={query} | GET | High | 4h |

#### Week 3: Pharmacy API

| Story ID | Title | Endpoint | Method | Priority | Effort |
|----------|-------|----------|--------|----------|--------|
| HMS-API-014 | Create Drug API | POST /api/drugs | POST | Critical | 6h |
| HMS-API-015 | Update Drug API | PUT /api/drugs/{id} | PUT | Critical | 6h |
| HMS-API-016 | Delete Drug API | DELETE /api/drugs/{id} | DELETE | Critical | 4h |
| HMS-API-017 | List Drugs API | GET /api/drugs | GET | Critical | 4h |
| HMS-API-018 | Sell Drug API | POST /api/drugs/sales | POST | Critical | 8h |
| HMS-API-019 | Update Drug Sale API | PUT /api/drugs/sales/{id} | PUT | High | 6h |
| HMS-API-020 | Delete Drug Sale API | DELETE /api/drugs/sales/{id} | DELETE | Medium | 4h |
| HMS-API-021 | Generate Drug Invoice API | POST /api/drugs/invoice | POST | Critical | 6h |

#### Week 4: Room, Disease, Message, Billing APIs

| Story ID | Title | Endpoint | Method | Priority | Effort |
|----------|-------|----------|--------|----------|--------|
| HMS-API-022 | Create Room API | POST /api/rooms | POST | High | 4h |
| HMS-API-023 | Update Room API | PUT /api/rooms/{id} | PUT | High | 4h |
| HMS-API-024 | Delete Room API | DELETE /api/rooms/{id} | DELETE | High | 3h |
| HMS-API-025 | List Rooms API | GET /api/rooms | GET | High | 3h |
| HMS-API-026 | Book Bed API | POST /api/bookings | POST | Critical | 6h |
| HMS-API-027 | Update Booking API | PUT /api/bookings/{id} | PUT | High | 4h |
| HMS-API-028 | Delete Booking API | DELETE /api/bookings/{id} | DELETE | High | 4h |
| HMS-API-029 | Create Disease Record API | POST /api/diseases | POST | Critical | 6h |
| HMS-API-030 | Update Disease Record API | PUT /api/diseases/{id} | PUT | High | 4h |
| HMS-API-031 | Delete Disease Record API | DELETE /api/diseases/{id} | DELETE | High | 3h |
| HMS-API-032 | Compose Message API | POST /api/messages | POST | High | 6h |
| HMS-API-033 | View Message API | GET /api/messages/{id} | GET | High | 3h |
| HMS-API-034 | List Messages API | GET /api/messages | GET | High | 4h |
| HMS-API-035 | Check Patient Fees API | POST /api/billing/fees/{bookingId} | POST | Critical | 4h |
| HMS-API-036 | Nurse Service Time APIs | POST/PUT/DELETE /api/service-times | Multiple | Medium | 6h |
| HMS-API-037 | API Documentation (Swagger/OpenAPI) | /api/docs | GET | High | 4h |

**Phase 6 Total:** 37 stories, 170 hours

### Phase 7A: Frontend Migration - Thymeleaf Option (4 weeks)

**Goal:** Replace JSP pages with Thymeleaf templates

| Story ID | Title | Views | Priority | Effort |
|----------|-------|-------|----------|--------|
| HMS-FE-TH-001 | Thymeleaf Configuration | layout.html, fragments | Critical | 4h |
| HMS-FE-TH-002 | Login Page | login.html | Critical | 6h |
| HMS-FE-TH-003 | Admin Dashboard | admin/dashboard.html | Critical | 8h |
| HMS-FE-TH-004 | Employee Management UI | admin/employees/*.html | Critical | 12h |
| HMS-FE-TH-005 | Patient Management UI | reception/patients/*.html | Critical | 12h |
| HMS-FE-TH-006 | Drug Management UI | pharmacy/drugs/*.html | Critical | 12h |
| HMS-FE-TH-007 | Sell Drug UI | pharmacy/sell-drug.html | Critical | 10h |
| HMS-FE-TH-008 | Room Management UI | admin/rooms/*.html | High | 10h |
| HMS-FE-TH-009 | Bed Booking UI | reception/bookings/*.html | Critical | 10h |
| HMS-FE-TH-010 | Disease Management UI | doctor/diseases/*.html | High | 8h |
| HMS-FE-TH-011 | Messaging UI | messaging/*.html | High | 10h |
| HMS-FE-TH-012 | Billing UI | accountant/billing.html | High | 8h |
| HMS-FE-TH-013 | Reports UI | reports/*.html | Medium | 6h |
| HMS-FE-TH-014 | Frontend Validation | JavaScript validation | High | 8h |
| HMS-FE-TH-015 | Responsive Design | CSS/Bootstrap | Medium | 10h |

**Phase 7A Total:** 15 stories, 134 hours

### Phase 7B: Frontend Migration - React Option (8 weeks)

**Goal:** Build modern React SPA with TypeScript

#### Weeks 1-2: Project Setup & Authentication

| Story ID | Title | Components | Priority | Effort |
|----------|-------|------------|----------|--------|
| HMS-FE-RE-001 | React Project Setup (Vite/Create React App) | Config | Critical | 8h |
| HMS-FE-RE-002 | TypeScript Configuration | tsconfig.json | Critical | 4h |
| HMS-FE-RE-003 | React Router Setup | App routing | Critical | 4h |
| HMS-FE-RE-004 | Axios HTTP Client Configuration | API service | Critical | 4h |
| HMS-FE-RE-005 | Redux Toolkit State Management | Store setup | High | 8h |
| HMS-FE-RE-006 | Authentication Context | AuthProvider, ProtectedRoute | Critical | 8h |
| HMS-FE-RE-007 | Login Page Component | LoginForm.tsx | Critical | 8h |
| HMS-FE-RE-008 | JWT Token Management | Token storage, refresh | Critical | 6h |

#### Weeks 3-4: Core Components & Layout

| Story ID | Title | Components | Priority | Effort |
|----------|-------|------------|----------|--------|
| HMS-FE-RE-009 | Main Layout Component | Layout.tsx, Sidebar, Header | Critical | 10h |
| HMS-FE-RE-010 | Dashboard Components | Dashboard by role | Critical | 12h |
| HMS-FE-RE-011 | Common UI Components | Button, Input, Modal, Table | High | 12h |
| HMS-FE-RE-012 | Form Validation (React Hook Form) | Validation hooks | High | 8h |
| HMS-FE-RE-013 | Error Boundary Component | ErrorBoundary.tsx | High | 4h |
| HMS-FE-RE-014 | Loading & Spinner Components | Loader.tsx, Spinner | Medium | 4h |

#### Weeks 5-6: Feature Modules

| Story ID | Title | Components | Priority | Effort |
|----------|-------|------------|----------|--------|
| HMS-FE-RE-015 | Employee Management Module | EmployeeList, EmployeeForm, EmployeeDetails | Critical | 16h |
| HMS-FE-RE-016 | Patient Management Module | PatientList, PatientForm, PatientDetails | Critical | 16h |
| HMS-FE-RE-017 | Drug Management Module | DrugList, DrugForm | Critical | 12h |
| HMS-FE-RE-018 | Drug Sales Module | SellDrugForm, SalesList | Critical | 14h |
| HMS-FE-RE-019 | Room Management Module | RoomList, RoomForm | High | 10h |
| HMS-FE-RE-020 | Bed Booking Module | BookingForm, BookingList | Critical | 14h |
| HMS-FE-RE-021 | Disease Management Module | DiseaseList, DiseaseForm | High | 10h |
| HMS-FE-RE-022 | Messaging Module | MessageList, ComposeMessage, MessageView | High | 14h |
| HMS-FE-RE-023 | Billing Module | BillingList, FeeCalculation | High | 10h |

#### Weeks 7-8: Testing & Polish

| Story ID | Title | Components | Priority | Effort |
|----------|-------|------------|----------|--------|
| HMS-FE-RE-024 | Unit Tests (Jest + React Testing Library) | Test all components | Critical | 20h |
| HMS-FE-RE-025 | Integration Tests | Test user workflows | High | 12h |
| HMS-FE-RE-026 | Responsive Design (Tailwind CSS) | Mobile/tablet/desktop | High | 12h |
| HMS-FE-RE-027 | Accessibility (WCAG 2.1) | ARIA labels, keyboard nav | Medium | 8h |
| HMS-FE-RE-028 | Performance Optimization | Code splitting, lazy loading | Medium | 8h |
| HMS-FE-RE-029 | Build & Bundle Optimization | Webpack/Vite config | Medium | 6h |

**Phase 7B Total:** 29 stories, 302 hours

### Phase 8: Reporting Integration (1 week)

**Goal:** Integrate JasperReports with Spring Boot

| Story ID | Title | Report | Priority | Effort |
|----------|-------|--------|----------|--------|
| HMS-RPT-001 | JasperReports Spring Boot Integration | Configuration | Critical | 6h |
| HMS-RPT-002 | Employee Report Service | employeeReport.jrxml | High | 8h |
| HMS-RPT-003 | Drug Invoice Report Service | invoice.jrxml | Critical | 8h |
| HMS-RPT-004 | Patient Report Service | patientReport.jrxml | Medium | 6h |
| HMS-RPT-005 | Financial Report Service | financialReport.jrxml | Medium | 8h |
| HMS-RPT-006 | Report Download API | GET /api/reports/{type} | High | 4h |

**Phase 8 Total:** 6 stories, 40 hours

### Phase 9: Testing Infrastructure (3 weeks)

**Goal:** Achieve 70%+ test coverage

#### Week 1: Unit Tests

| Story ID | Title | Coverage | Priority | Effort |
|----------|-------|----------|----------|--------|
| HMS-TST-001 | Unit Test Framework Setup | JUnit 5, Mockito, AssertJ | Critical | 4h |
| HMS-TST-002 | Service Layer Unit Tests | All service classes | Critical | 24h |
| HMS-TST-003 | Repository Tests | All repositories | Critical | 16h |
| HMS-TST-004 | Controller Unit Tests | All REST controllers | Critical | 20h |
| HMS-TST-005 | Security Tests | Authentication, authorization | Critical | 12h |

#### Week 2: Integration Tests

| Story ID | Title | Coverage | Priority | Effort |
|----------|-------|----------|----------|--------|
| HMS-TST-006 | Integration Test Configuration | @SpringBootTest, TestContainers | Critical | 8h |
| HMS-TST-007 | API Integration Tests | End-to-end API tests | Critical | 24h |
| HMS-TST-008 | Database Integration Tests | Repository + DB | Critical | 16h |
| HMS-TST-009 | Security Integration Tests | Login, JWT, roles | Critical | 12h |

#### Week 3: E2E & Performance Tests

| Story ID | Title | Coverage | Priority | Effort |
|----------|-------|----------|----------|--------|
| HMS-TST-010 | E2E Test Setup (Selenium/Playwright) | Browser automation | High | 8h |
| HMS-TST-011 | Critical User Journey E2E Tests | Login, create employee, patient | High | 16h |
| HMS-TST-012 | Performance Tests (JMeter/Gatling) | Load testing | Medium | 12h |
| HMS-TST-013 | Code Coverage Report | Jacoco integration | High | 4h |
| HMS-TST-014 | Test Documentation | Test strategy, test cases | Medium | 6h |

**Phase 9 Total:** 14 stories, 182 hours

### Phase 10: DevOps & Containerization (2 weeks)

**Goal:** Containerize application and setup CI/CD

| Story ID | Title | Description | Priority | Effort |
|----------|-------|-------------|----------|--------|
| HMS-OPS-001 | Dockerfile Creation | Multi-stage Docker build | Critical | 6h |
| HMS-OPS-002 | Docker Compose Configuration | MySQL + Application | Critical | 4h |
| HMS-OPS-003 | Environment Configuration | Dev, staging, prod profiles | Critical | 4h |
| HMS-OPS-004 | CI/CD Pipeline (GitHub Actions) | Build, test, deploy | Critical | 10h |
| HMS-OPS-005 | Database Migration Scripts | Flyway/Liquibase | Critical | 8h |
| HMS-OPS-006 | Health Check Endpoints | /actuator/health | High | 3h |
| HMS-OPS-007 | Monitoring Setup (Prometheus + Grafana) | Metrics collection | Medium | 8h |
| HMS-OPS-008 | Log Aggregation (ELK Stack) | Centralized logging | Medium | 8h |
| HMS-OPS-009 | Backup & Restore Scripts | Database backup automation | High | 6h |
| HMS-OPS-010 | Deployment Documentation | Deployment guide | High | 4h |

**Phase 10 Total:** 10 stories, 61 hours

### Phase 11: UAT & Go-Live (2 weeks)

**Goal:** User acceptance testing and production deployment

| Story ID | Title | Description | Priority | Effort |
|----------|-------|-------------|----------|--------|
| HMS-GLV-001 | UAT Test Plan Creation | Test scenarios, test data | Critical | 8h |
| HMS-GLV-002 | UAT Execution - Admin Functions | Employee mgmt, room mgmt | Critical | 16h |
| HMS-GLV-003 | UAT Execution - Receptionist Functions | Patient mgmt, bed booking | Critical | 12h |
| HMS-GLV-004 | UAT Execution - Doctor Functions | Disease management | Critical | 8h |
| HMS-GLV-005 | UAT Execution - Pharmacist Functions | Drug mgmt, sales, invoices | Critical | 12h |
| HMS-GLV-006 | UAT Execution - Accountant Functions | Billing, fees | Critical | 8h |
| HMS-GLV-007 | UAT Execution - Messaging & Reporting | Messages, reports | High | 8h |
| HMS-GLV-008 | Bug Fixes from UAT | Fix identified issues | Critical | 24h |
| HMS-GLV-009 | Performance Testing | Load test with production data | High | 8h |
| HMS-GLV-010 | Security Audit | Penetration testing, vulnerability scan | Critical | 12h |
| HMS-GLV-011 | Data Migration Strategy | Migrate existing production data | Critical | 16h |
| HMS-GLV-012 | Rollback Plan Documentation | Emergency rollback procedure | Critical | 6h |
| HMS-GLV-013 | Production Deployment | Deploy to production | Critical | 8h |
| HMS-GLV-014 | Post-Deployment Monitoring | Monitor first 48 hours | Critical | 16h |
| HMS-GLV-015 | User Training | Train end users | High | 16h |
| HMS-GLV-016 | Go-Live Support | 2 weeks post-launch support | Critical | 40h |

**Phase 11 Total:** 16 stories, 218 hours

## Summary Statistics

| Phase | Stories | Estimated Hours | Weeks |
|-------|---------|-----------------|-------|
| 1. Foundation & Setup | 8 | 25 | 2 |
| 2. Domain Model Migration | 25 | 75 | 2 |
| 3. Repository Layer | 9 | 35 | 2 |
| 4. Service Layer | 29 | 178 | 4 |
| 5. Security Implementation | 10 | 57 | 2 |
| 6. REST API Development | 37 | 170 | 4 |
| 7A. Frontend (Thymeleaf) | 15 | 134 | 4 |
| 7B. Frontend (React) | 29 | 302 | 8 |
| 8. Reporting Integration | 6 | 40 | 1 |
| 9. Testing Infrastructure | 14 | 182 | 3 |
| 10. DevOps & Containerization | 10 | 61 | 2 |
| 11. UAT & Go-Live | 16 | 218 | 2 |
| **TOTAL (Thymeleaf path)** | **179** | **1,175 hours** | **30 weeks** |
| **TOTAL (React path)** | **193** | **1,343 hours** | **34 weeks** |

## Risk Assessment

### High-Risk Areas

1. **Drug Invoice Generation (HMS-SVC-018)**
   - **Risk:** Current implementation deletes sold drug records after invoice
   - **Impact:** Data loss if invoice fails or needs regeneration
   - **Mitigation:** Implement "invoice generated" flag instead of deletion

2. **Bed Booking Concurrency (HMS-SVC-009)**
   - **Risk:** Race condition when multiple users book last available bed
   - **Impact:** Overbooking of rooms
   - **Mitigation:** Use database locks or optimistic locking with @Version

3. **Password Migration (HMS-SEC-007)**
   - **Risk:** Existing passwords need re-encryption from old format to BCrypt
   - **Impact:** Users cannot login after migration
   - **Mitigation:** Dual-password validation during transition period

4. **Session to JWT Migration (HMS-SEC-001-006)**
   - **Risk:** Breaking change requiring all users to re-login
   - **Impact:** User disruption
   - **Mitigation:** Gradual rollout, clear communication, temporary dual-support

5. **Zero Downtime Deployment**
   - **Risk:** Database schema changes incompatible with old version
   - **Impact:** Downtime required
   - **Mitigation:** Backward-compatible migrations, blue-green deployment

### Mitigation Strategies

1. **Parallel Running:** Run old and new systems side-by-side for critical functions
2. **Feature Flags:** Toggle new features on/off without redeployment
3. **Database Versioning:** Use Flyway for controlled schema migrations
4. **Comprehensive Testing:** 70%+ test coverage before go-live
5. **Rollback Plan:** Document and test rollback procedures for each phase

## Verification Matrix

| Business Rule | Current Location | New Location | Verification Test |
|---------------|------------------|--------------|-------------------|
| Email must be unique | AdminListener.addEmployee | EmployeeService.createEmployee | Test duplicate email returns 409 |
| Password must be encrypted | AdminListener.addEmployee | EmployeeService.createEmployee | Test password stored as BCrypt hash |
| Drug quantity validation | PharmatiestListener.sellDrug | DrugSaleService.sellDrug | Test selling more than available returns 400 |
| Stock level alert (<=50) | PharmatiestListener.sellDrug | DrugSaleService.sellDrug | Test warning logged when stock <=50 |
| Bed availability tracking | ReceptioniestListener.bookBed | BedBookingService.bookBed | Test available beds decremented |
| Payment status toggle | AccountancyListener.checkedPatientFees | BillingService.checkFees | Test status toggled and bed released |
| Cascade delete messages | AdminListener.deleteEmployee | EmployeeService.deleteEmployee | Test messages deleted with employee |
| Next of kin required | ReceptioniestListener.addpatient | PatientService.createPatient | Test patient creation fails without next of kin |
| Disease date auto-set | DoctorListener.addDiesease | DiseaseService.createDisease | Test disease date equals today |
| Message unread count | UserListener.viewMessage | MessageService.viewMessage | Test unread count decrements after view |

## Recommended Migration Order

### Critical Path (Must Complete in Order)

1. **Phase 1 (Foundation)** → Enables all subsequent work
2. **Phase 2 (Domain Model)** → Required for Phase 3
3. **Phase 3 (Repository)** → Required for Phase 4
4. **Phase 4 (Service Layer)** → Core business logic extraction
5. **Phase 5 (Security)** → Required for Phase 6
6. **Phase 6 (REST API)** → Required for Phase 7

### Parallel Work Opportunities

- **Phases 7A and 7B** can be developed in parallel by different teams
- **Phase 8 (Reporting)** can be developed alongside Phase 6
- **Phase 9 (Testing)** should progress incrementally with each phase
- **Phase 10 (DevOps)** can start early for infrastructure preparation

### Incremental Delivery Strategy

1. **Sprint 1-2:** Foundation + Domain Model (Phases 1-2)
2. **Sprint 3-4:** Repository + Start Service Layer (Phases 3-4)
3. **Sprint 5-6:** Complete Service Layer + Security (Phases 4-5)
4. **Sprint 7-10:** REST API Development (Phase 6)
5. **Sprint 11-14:** Frontend Development (Phase 7)
6. **Sprint 15:** Reporting + Testing Catchup (Phases 8-9)
7. **Sprint 16:** DevOps (Phase 10)
8. **Sprint 17-18:** UAT & Go-Live (Phase 11)

## Success Criteria

### Technical Success

- [ ] All 25 entities migrated with relationships preserved
- [ ] All 32 action types implemented as REST endpoints
- [ ] 70%+ test coverage achieved
- [ ] Zero critical bugs in production
- [ ] <2 second response time for 95% of requests
- [ ] Successful deployment to production

### Business Success

- [ ] All 6 user roles functional with correct permissions
- [ ] All legacy features available in new system
- [ ] No data loss during migration
- [ ] User acceptance achieved (UAT sign-off)
- [ ] Training completed for all user groups
- [ ] Legacy system successfully decommissioned

## Next Steps

1. **Review and Approve:** Technical lead and stakeholders review this catalog
2. **Story Refinement:** Create detailed story files for each story ID
3. **Sprint Planning:** Organize stories into 2-week sprints
4. **Team Assignment:** Assign stories to development team members
5. **Environment Setup:** Prepare development, staging, and production environments
6. **Begin Phase 1:** Start with HMS-INF-001 (Spring Boot Project Setup)

---

**Document Version:** 1.0
**Last Updated:** 2025-10-09
**Author:** Claude Code Migration Architect
**Status:** Ready for Review
