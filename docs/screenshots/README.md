# Hospital Management System - Application Screenshots

This directory contains screenshots of the Hospital Management System application captured on January 13, 2025. These screenshots document the current state of the application to aid in planning and executing the migration to a modern technology stack.

## Screenshot Index

### Public Pages

#### 01-homepage.png
**Landing Page / Index**
- Public-facing landing page with carousel
- Navigation menu with Employee Login and Patient Registration options
- About, Services, and Contact sections
- Material Dashboard typography examples

#### 02-login-modal.png
**Employee Login Modal**
- Modal dialog for employee authentication
- Username and password fields
- Login form overlay on homepage

---

### Admin Dashboard & Navigation

#### 03-admin-dashboard.png
**Admin Dashboard (Home)**
- Overview of employee count by role
  - Admin (1), Doctor (3), Nurse (3), Pharmacist (2)
  - Accountant (1), Receptionist (2), Lab (1), Xray (1)
- Employee statistics cards
- Download Employee Report links for each role
- Left sidebar navigation menu:
  - Compose
  - Home
  - Manage Employee
  - Manage Room
  - Nurse Service Time
  - Inbox
  - Sent Mails
  - Change Password
  - Log out

---

### Employee Management

#### 04-employee-management.png
**Employee Management Screen**
- Multi-step wizard form for adding new employees
  - About (Basic Info)
  - Qualification
  - Work Experience
- Employee form fields:
  - Profile picture upload
  - Name fields (First, Father, Family)
  - Address, Email, Password
  - Date of Birth (with date picker)
  - Phone, Gender (Male/Female radio buttons)
  - Category dropdown (Administrator, Chief Accountant, Head Nurse, etc.)
  - Employee Job dropdown (Admin, Doctor, Nurse, Lab, Xray, Pharmacist, Receptionist, Accountant)
  - Username
- Employee list table showing:
  - Name
  - Job
  - Category
  - Edit/Delete actions
- Current employees displayed:
  - Amanda Richard Wilson (Staff Nurse)
  - Ashley Andrew Moore (Receptionist)
  - Carlos Jose Martinez (Senior Pharmacist)
  - Daniel Kevin Jackson (Lab Technician)
  - Emily William Johnson (Senior Consultant/Doctor)
  - Jennifer James Davis (Head Nurse)
  - Jessica Mark Thomas (Receptionist)
  - Lisa Charles Taylor (Staff Nurse)
  - Maria Luis Garcia (Senior Pharmacist)
  - Michael David Williams (Senior Consultant/Doctor)
- Pagination controls (showing 1-10 of 13 entries)

---

### Room Management

#### 05-room-management.png
**Room Management Screen**
- Room list table displaying:
  - Room Type
  - Room Number
  - Number of beds
  - Number of available beds
  - Room Cost
  - Edit/Delete actions
- Room types in system:
  - ICU (Rooms 101-103): 1 bed each, cost 15000.0
  - Private Ward
  - General Ward (Rooms 301-303): 4-6 beds, cost 3000.0
  - VIP Suite
  - Maternity Ward (Rooms 501-502): 2-3 beds, cost 5000.0
  - Pediatric Ward (Room 601): 4 beds, cost 4000.0
  - Emergency Room (Room 701): 2 beds, cost 10000.0
- Add Room form:
  - Room Type dropdown
  - Room Number input
  - Number Of Beds input
- Shows bed availability tracking
- Pagination (showing 1-10 of 16 entries)

---

### Nurse Service Time

#### 06-nurse-service-time.png
**Nurse Service Time Management**
- Schedule table showing:
  - Nurse Name
  - Service Date
  - Shift Time
  - Department
  - Edit/Delete actions
- Shift times available:
  - 06:00 AM - 02:00 PM
  - 02:00 PM - 10:00 PM
  - 10:00 PM - 06:00 AM
  - 08:00 AM - 04:00 PM
  - 12:00 PM - 08:00 PM
- Sample schedule entries:
  - Amanda Richard Wilson: Multiple shifts in General Ward, ICU, Pediatric Ward (March 18-24, 2024)
  - Jennifer James Davis: Multiple shifts in ICU (March 18-20, 2024)
- Add Service Time form:
  - Nurse dropdown (Jennifer James Davis, Amanda Richard Wilson, Lisa Charles Taylor)
  - Shift Time dropdown
  - Service Date input
  - Department textbox
- Pagination (showing 1-10 of 20 entries)

---

### Messaging System

#### 07-compose-message.png
**Compose New Mail**
- Compose mail form:
  - TO dropdown with options:
    - All Receptionist
    - Individual employees by role (Doctor, Nurse, Pharmacist, Accountant, Receptionist, Lab, Xray)
  - Patient dropdown with patient names (John Peter Kamau, Mary Joseph Wanjiru, etc.)
  - Subject textbox
  - Body textarea
  - Send button
- Internal messaging system for employee-to-employee and employee-to-patient communication

#### 08-inbox.png
**Inbox / Received Mails**
- Inbox table (currently empty: "No data available in table")
- Shows all received emails from employees
- Search and pagination controls
- Status: "Showing 0 to 0 of 0 entries"

---

### Profile & Settings

#### 09-employee-profile.png
**Employee Profile Page**
- Profile page with error loading (500 error noted in console)
- Intended to display current employee information

#### 10-change-password.png
**Change Password Screen**
- Password change form:
  - Current Password field
  - New Password field
  - Confirm Password field
  - Change button
- Validation note: "Must at least 3 character's"

---

## Technical Notes

### Screenshots Captured From:
- **Application URL**: http://localhost:8080/HospitalSystemV2-1.0-SNAPSHOT/
- **Login Credentials Used**: admin@hospital.com / password123
- **User Session**: John Smith (Admin role)
- **Date Captured**: January 13, 2025

### Browser Environment:
- Playwright browser automation
- Full page screenshots captured where applicable

### Observed Issues:
1. Employee profile page returns 500 error
2. Some JavaScript errors in console (jQuery undefined, missing resources)
3. 404 errors for some static resources

---

## Migration Context

These screenshots represent the **current state** of the Hospital Management System as of January 2025. The application is built using:

- Java 8
- Java EE 7 (Servlets, JSP)
- Hibernate 4.3.1 (ORM)
- MySQL 8.0+
- JSP/JSTL for views
- Bootstrap Material Dashboard UI

The screenshots will be used to:
1. Document existing functionality
2. Identify UI/UX patterns to preserve
3. Plan modern equivalent components
4. Ensure feature parity during migration
5. Create acceptance criteria for migration user stories

---

## Directory Structure

```
docs/screenshots/
├── README.md                      # This file
├── 01-homepage.png                # Public landing page
├── 02-login-modal.png             # Login dialog
├── 03-admin-dashboard.png         # Admin home dashboard
├── 04-employee-management.png     # Employee CRUD screen
├── 05-room-management.png         # Room CRUD screen
├── 06-nurse-service-time.png      # Nurse scheduling
├── 07-compose-message.png         # Internal messaging
├── 08-inbox.png                   # Message inbox
├── 09-employee-profile.png        # Employee profile
└── 10-change-password.png         # Password change form
```

---

## Additional Screens Not Captured

The following screens exist but were not captured in this session:
- Patient Management (reception role)
- Book Bed functionality
- Drug/Pharmacy Management (pharmacist role)
- Disease Management (doctor role)
- Lab/Xray Management
- Accountant views
- Sent Mails view
- Employee update forms
- Employee qualification/work experience tabs
- Jasper Reports output
- Various error/success notification states

These may be captured in future documentation sessions or during role-specific analysis.
