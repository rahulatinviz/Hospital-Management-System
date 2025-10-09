# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Java EE web application for hospital management using JSP, Servlets, Hibernate ORM, and MySQL Database. The system supports multiple user roles (Admin, Doctor, Receptionist, Pharmacist, Accountant, Nurse) with role-specific dashboards and functionality.

**Demo:** https://mboot.herokuapp.com

## Technology Stack

- Java 8
- Java EE 7 (Servlets, JSP)
- Hibernate 4.3.1 (ORM)
- MySQL 8.0+ (Primary database)
- MySQL Connector/J 8.0.33 (JDBC driver)
- Jasper Reports 6.2.0 (for PDF reports)
- Maven (dependency management)
- JSTL 1.2
- Gson 1.4 (JSON serialization)

## Development Commands

### Build the project
```bash
mvn clean install
```

### Build and package WAR file
```bash
mvn clean package
```

### Run tests
```bash
mvn test
```

### Deploy
Package the WAR file and deploy to Tomcat or JBoss:
- **Tomcat:** Copy WAR to `webapps/` folder, then run `startup.sh` or `startup.bat`
- **JBoss:** Copy WAR to `standalone/deployments/` folder, then run `standalone.sh` or `standalone.bat`

## Architecture

### Package Structure

- **`com.hospital.models`** - Hibernate entity classes (Employee, Patient, Doctor, Drug, Room, Disease, Message, etc.)
- **`com.hospital.entities`** - DAO interfaces (AdminDAO, DoctorDAO, PharmatiestDAO, etc.) and implementation (`HospitalService`)
- **`com.hospital.actions`** - Listener classes handling business logic for each role (AdminListener, DoctorListener, etc.)
- **`com.hospital.authentication`** - Login service and main request processor (`Process` servlet)
- **`com.hospital.DbConfig`** - Hibernate configuration and session management (`HibernateUtil`, `HibernateDriver`)
- **`com.hospital.utils`** - Utility classes (ActionType enum, Entity, FormateDate, PasswordEncryption)
- **`com.hospital.reports`** - Jasper Reports integration
- **`com.hospital.queries`** - Database connection testing

### Request Flow

1. HTTP requests route to `/Process` servlet (`com.hospital.authentication.Process`)
2. Servlet reads `action` parameter and delegates to role-specific Listeners (Singletons)
3. Listeners call `HospitalService` (Singleton implementing all DAO interfaces)
4. `HospitalService` extends `HibernateDriver` for session management and executes CRUD operations
5. Response forwards to appropriate JSP view

### Key Design Patterns

- **Singleton Pattern:** All Listener classes and `HospitalService` use singleton instances
- **Generic DAO:** `HospitalService` provides generic CRUD methods (`saveObject`, `updateObject`, `deleteObject`, `getObject`, `getListObjects`)
- **Session-per-request:** Hibernate sessions opened/closed in try-finally blocks per database operation

### Database Configuration

**Current Configuration: MySQL**

The application is configured to use MySQL database in `src/main/resources/hibernate.cfg.xml`:
- Database: `hospital_db`
- URL: `jdbc:mysql://localhost:3306/hospital_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true`
- Username: `root`
- Password: `12345678`
- Dialect: MySQL5Dialect
- Schema auto-update enabled: `hibernate.hbm2ddl.auto=update`

**Database Setup Instructions:**

1. Ensure MySQL server is installed and running on `localhost:3306`
2. Ensure MySQL root password is set to `12345678`
3. Run the database setup script:
   ```bash
   mysql -u root -p < database-setup.sql
   ```
   Enter password `12345678` when prompted

4. All tables will be automatically created by Hibernate on first application run

**Tables automatically created:**
Employee, Patient, Room, RoomType, BookBed, Drug, SelledDrug, Disease, Message, Category, ShiftTime, NurseServiceTime, BloodGroup, Lab, Xray, NextOfKin, Qualification, WorkExperince

### Web Application Structure

- **Role-based JSP directories:** `src/main/webapp/{admin,doctor,nurse,pharmacy,reception,accountant}/`
- **Shared templates:** `src/main/webapp/templates/`
- **Static assets:** `src/main/webapp/assets/{css,js,img,scss,sass}/`
- **Jasper report templates:** `src/main/webapp/WEB-INF/reports/`

### Action Types

All actions are defined in `com.hospital.utils.ActionType` enum. Examples:
- Employee management: `AddEmployee`, `UpdateEmployee`, `deleteEmployee`
- Patient management: `AddPatient`, `UpdatePatient`, `DeletePatient`, `BookBed`
- Drug management: `AddDrug`, `SellDrug`, `InvoiceDrug`
- Disease tracking: `AddDiesease`, `UpdateDiesease`, `DeleteDiesease`
- Messaging: `ComposeEmail`, `ViewMessage`
- Reports: `DownloadEmployeeReport`

## Important Notes

- All Listener instances must be accessed via `getInstance()` (singleton pattern)
- Database transactions managed by `HibernateDriver` base class - use `openSession()`, `closeSession()`, `roleBack()`
- File uploads supported via `@MultipartConfig` on Process servlet (max 50MB)
- Employee authentication checks both email and username fields
- Message system supports employee-to-employee and employee-to-patient communication
