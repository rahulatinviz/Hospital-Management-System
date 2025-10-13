# End-to-End Testing Checklist

Use this checklist to test the Hospital Management System with the sample data.

## Pre-Testing Setup

- [ ] MySQL server is running
- [ ] Application started successfully (`./mvnw-java17.sh spring-boot:run`)
- [ ] Sample data loaded (`./scripts/load-sample-data.sh`)
- [ ] Application accessible at http://localhost:8080

---

## 🏠 Home Page & Authentication

### Public Access
- [ ] Home page loads without authentication (http://localhost:8080/)
- [ ] Login page accessible (http://localhost:8080/login)
- [ ] No authentication required for public pages

### Login Tests
- [ ] Login with Admin: `admin / password123`
- [ ] Login with Doctor: `dr.sarah / password123`
- [ ] Login with Nurse: `nurse.emily / password123`
- [ ] Login with Pharmacist: `pharm.robert / password123`
- [ ] Login with Receptionist: `recep.lisa / password123`
- [ ] Invalid credentials show error message
- [ ] Successful login redirects to role-specific dashboard

### Logout Tests
- [ ] Logout functionality works
- [ ] After logout, redirected to login page
- [ ] Cannot access protected pages after logout

---

## 👨‍💼 Admin Dashboard Tests

**Login as:** `admin / password123`

### Dashboard Overview
- [ ] Dashboard loads successfully
- [ ] Statistics displayed correctly:
  - Total Employees: 10
  - Total Patients: 5
  - Total Rooms: 10
  - Available Rooms: 9

### Employee Management
- [ ] View all employees (should see 10 employees)
- [ ] Filter employees by category/role
- [ ] View employee details (qualifications, work experience)
- [ ] Add new employee
- [ ] Update employee information
- [ ] Search employee by name/email
- [ ] Delete employee (test on newly created one)

### System Reports
- [ ] Generate employee report
- [ ] Generate patient report
- [ ] Generate financial report
- [ ] Export reports to PDF/Excel

### Settings & Configuration
- [ ] View system settings
- [ ] Update hospital information
- [ ] Manage user roles and permissions

---

## 👨‍⚕️ Doctor Dashboard Tests

**Login as:** `dr.sarah / password123` (Cardiologist)

### Patient Management
- [ ] View assigned patients:
  - David Thompson (Hypertension)
  - James Taylor (Coronary Artery Disease)
  - Robert Jackson (Asthma)
- [ ] View patient medical history
- [ ] View patient contact information
- [ ] View patient blood group and next of kin

### Disease Management
- [ ] View diagnosed diseases (3 patients)
- [ ] Add new disease diagnosis
- [ ] Update disease status (Under Treatment/Recovered)
- [ ] Add disease description and notes
- [ ] View disease history by patient

### Prescriptions
- [ ] View prescribed medications
- [ ] Create new prescription
- [ ] View prescription history

### Appointments
- [ ] View scheduled appointments
- [ ] Create new appointment
- [ ] Update appointment status

### Reports
- [ ] Generate patient treatment report
- [ ] View disease statistics

---

## 👩‍⚕️ Nurse Dashboard Tests

**Login as:** `nurse.emily / password123`

### Shift Information
- [ ] View assigned shift (Morning: 6 AM - 2 PM)
- [ ] View shift schedule

### Patient Care
- [ ] View patients under care
- [ ] Access patient vital signs
- [ ] Update patient notes
- [ ] View medication schedule

### Room Management
- [ ] View occupied rooms
- [ ] Check patient room assignments
- [ ] View room availability

### Tasks
- [ ] View assigned tasks
- [ ] Mark tasks as complete
- [ ] Add new task notes

---

## 💊 Pharmacist Dashboard Tests

**Login as:** `pharm.robert / password123`

### Drug Inventory
- [ ] View all drugs (should see 10 drugs)
- [ ] Check drug details:
  - Name, Cost, Quantity
  - Start Date, Expiry Date
- [ ] Search drugs by name
- [ ] Filter drugs by availability
- [ ] View low stock alerts

### Drug Management
- [ ] Add new drug to inventory
- [ ] Update drug quantity
- [ ] Update drug pricing
- [ ] Delete/Archive expired drugs

### Drug Sales
- [ ] View sales history (7 transactions)
- [ ] Process new drug sale:
  - Select patient
  - Select drug
  - Enter quantity
  - Calculate total cost
- [ ] View sales by date range
- [ ] View sales by patient
- [ ] Generate sales invoice

### Reports
- [ ] Generate inventory report
- [ ] Generate sales report
- [ ] Generate expired drugs report
- [ ] Generate low stock report

---

## 📋 Receptionist Dashboard Tests

**Login as:** `recep.lisa / password123`

### Patient Registration
- [ ] View all patients (5 total)
- [ ] Register new patient:
  - Personal information
  - Contact details
  - Blood group
  - Next of kin information
- [ ] Update patient information
- [ ] Search patient by name/phone/email
- [ ] View patient history

### Appointment Scheduling
- [ ] View appointment calendar
- [ ] Schedule new appointment with doctor
- [ ] Update appointment time
- [ ] Cancel appointment
- [ ] Send appointment confirmation

### Room/Bed Booking
- [ ] View room availability (9 available, 1 occupied)
- [ ] Book bed for patient:
  - Select room type
  - Select available room
  - Set admission date
- [ ] View active bookings (1 active: James Taylor in Room 301)
- [ ] View booking history (2 discharged)
- [ ] Process patient discharge
- [ ] Calculate room charges

### Front Desk Operations
- [ ] Patient check-in
- [ ] Patient check-out
- [ ] Manage visitor information
- [ ] Generate patient reports

---

## 💰 Accountant Dashboard Tests

**Login as:** `acc.daniel / password123`

### Financial Overview
- [ ] View financial dashboard
- [ ] View total revenue
- [ ] View expenses
- [ ] View profit/loss statement

### Billing Management
- [ ] View patient bills
- [ ] Generate bill for:
  - Room charges
  - Drug costs
  - Treatment fees
- [ ] Process payments
- [ ] View payment history
- [ ] Generate invoices

### Reports
- [ ] Generate daily financial report
- [ ] Generate monthly revenue report
- [ ] Generate expense report
- [ ] Generate drug sales revenue report
- [ ] Generate room booking revenue report
- [ ] Export financial reports

### Employee Payroll
- [ ] View employee salary information
- [ ] Generate payroll report

---

## 🔬 Lab Technician Dashboard Tests

**Login as:** `lab.amanda / password123`

### Lab Test Management
- [ ] View pending lab tests
- [ ] Record lab test results
- [ ] View lab test history
- [ ] Update test status

### Sample Management
- [ ] Register new samples
- [ ] Track sample status
- [ ] Generate lab reports

---

## 📷 X-ray Technician Dashboard Tests

**Login as:** `xray.chris / password123`

### X-ray Management
- [ ] View pending x-ray requests
- [ ] Record x-ray results
- [ ] Upload x-ray images
- [ ] View x-ray history
- [ ] Generate x-ray reports

---

## 📧 Messaging System Tests

**Test with any role:**

### Inbox
- [ ] View received messages
- [ ] Mark messages as read/unread
- [ ] Delete messages
- [ ] Search messages

### Compose Message
- [ ] Compose new message
- [ ] Select recipient (employee)
- [ ] Add subject and body
- [ ] Send message
- [ ] Verify message received by recipient

### Test Existing Messages
Login as different users to verify:
- [ ] Admin sees message from Pharmacist about inventory
- [ ] Dr. Michael sees message from Dr. Sarah about patient case
- [ ] Nurse Emily sees message from Receptionist about schedule

---

## 🏥 Room Management Tests

**Login as Admin or Receptionist:**

### Room Overview
- [ ] View all rooms (10 total)
- [ ] View room types:
  - General Ward (Rooms 101-103)
  - Semi-Private (Rooms 201-202)
  - Private (Rooms 301-302)
  - ICU (Rooms 401-402)
  - Emergency (Room ER-01)
- [ ] View room availability status
- [ ] View room pricing

### Room Booking
- [ ] Check Room 301 is occupied (James Taylor)
- [ ] Check other rooms are available
- [ ] Book a new room
- [ ] Update booking dates
- [ ] Calculate total cost based on days

### Discharge
- [ ] Process patient discharge
- [ ] Room becomes available after discharge
- [ ] Generate discharge summary

---

## 🩺 Disease Tracking Tests

**Login as Doctor:**

### View Diseases
- [ ] View all diagnosed diseases (5 total):
  1. David - Hypertension (Dr. Sarah)
  2. Jennifer - Common Cold (Dr. Michael) - Recovered
  3. James - Coronary Artery Disease (Dr. Sarah)
  4. Patricia - Type 2 Diabetes (Dr. Michael)
  5. Robert - Asthma (Dr. Sarah)

### Disease Management
- [ ] Add new disease diagnosis
- [ ] Update disease status
- [ ] Add treatment notes
- [ ] Link disease to patient and doctor
- [ ] View disease timeline

---

## 📊 Reports & Analytics

**Login as Admin or Accountant:**

### System Reports
- [ ] Patient demographics report
- [ ] Disease statistics report
- [ ] Drug inventory report
- [ ] Drug sales report
- [ ] Room occupancy report
- [ ] Revenue report
- [ ] Employee report

### Export Options
- [ ] Export reports to PDF
- [ ] Export reports to Excel
- [ ] Export reports to CSV
- [ ] Print reports

---

## 🔒 Security Tests

### Authentication
- [ ] Cannot access protected pages without login
- [ ] Session timeout works correctly
- [ ] Password change functionality
- [ ] Account lockout after failed attempts

### Authorization
- [ ] Doctors cannot access pharmacy functions
- [ ] Nurses cannot access admin functions
- [ ] Pharmacists cannot modify employee data
- [ ] Receptionists cannot access financial reports
- [ ] Each role has appropriate access level

### Data Security
- [ ] Passwords are encrypted (BCrypt)
- [ ] Sensitive data is protected
- [ ] Audit logs track user actions

---

## 🔍 Search & Filter Tests

### Patient Search
- [ ] Search by name
- [ ] Search by phone
- [ ] Search by email
- [ ] Search by blood group
- [ ] Filter by date of registration

### Employee Search
- [ ] Search by name
- [ ] Search by email
- [ ] Filter by category/role
- [ ] Filter by department

### Drug Search
- [ ] Search by drug name
- [ ] Filter by availability
- [ ] Filter by expiry date
- [ ] Filter by price range

---

## 🐛 Error Handling Tests

### Validation
- [ ] Empty form submission shows validation errors
- [ ] Invalid email format rejected
- [ ] Invalid phone format rejected
- [ ] Past dates validated correctly
- [ ] Required fields enforced

### Database Errors
- [ ] Duplicate email/username shows error
- [ ] Foreign key constraints work
- [ ] Transaction rollback on error

### System Errors
- [ ] 404 page for invalid URLs
- [ ] 500 error page for server errors
- [ ] Graceful error messages

---

## 📱 UI/UX Tests

### Responsive Design
- [ ] Desktop view (1920x1080)
- [ ] Laptop view (1366x768)
- [ ] Tablet view (768x1024)
- [ ] Mobile view (375x667)

### Navigation
- [ ] All menu items work
- [ ] Breadcrumb navigation works
- [ ] Back button works correctly

### Forms
- [ ] All input fields work
- [ ] Dropdowns populate correctly
- [ ] Date pickers work
- [ ] Form validation displays properly

---

## ⚡ Performance Tests

- [ ] Dashboard loads in < 2 seconds
- [ ] Patient list loads in < 2 seconds
- [ ] Search results appear instantly
- [ ] Large reports generate within 5 seconds
- [ ] No memory leaks during extended use

---

## 📝 Data Integrity Tests

### Relationships
- [ ] Employee -> Category relationship works
- [ ] Patient -> Blood Group relationship works
- [ ] Disease -> Patient + Doctor relationship works
- [ ] Drug Sale -> Patient + Pharmacist relationship works
- [ ] Bed Booking -> Patient + Room relationship works

### Cascade Operations
- [ ] Deleting employee doesn't break related data
- [ ] Deleting patient handles related records appropriately
- [ ] Foreign key constraints enforced

---

## ✅ Test Summary

Total Tests: ____ / ____
Passed: ____
Failed: ____
Skipped: ____

### Critical Issues Found:
1.
2.
3.

### Minor Issues Found:
1.
2.
3.

### Notes:
