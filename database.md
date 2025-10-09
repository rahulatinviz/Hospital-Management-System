# Hospital Management System - Database Schema

## Database Information

**Database Name:** `hospital_db`
**Database Type:** MySQL 8.0+
**JDBC URL:** `jdbc:mysql://localhost:3306/hospital_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true`
**ORM Framework:** Hibernate 4.3.1
**Schema Management:** Auto-update enabled (`hibernate.hbm2ddl.auto=update`)

---

## Tables Overview

The database consists of 16 tables that manage hospital operations including employee management, patient records, room allocation, drug inventory, disease tracking, and internal messaging.

---

## Table Definitions

### 1. Employee

Stores all employee information using Single Table Inheritance strategy. Different employee types (Admin, Doctor, Nurse, Pharmacist, Accountant, Receptionist, Lab, Xray) are stored in the same table and distinguished by the `type` discriminator column.

**Table Name:** `Employee`

| Column Name   | Data Type      | Constraints                    | Description                                    |
|---------------|----------------|--------------------------------|------------------------------------------------|
| employeeId    | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for employee                 |
| type          | VARCHAR(255)   | NOT NULL                       | Discriminator column (Admin/Doctor/Nurse/etc.) |
| address       | VARCHAR(255)   |                                | Employee address                               |
| dob           | DATE           |                                | Date of birth                                  |
| email         | VARCHAR(255)   | UNIQUE                         | Employee email address                         |
| firstName     | VARCHAR(255)   |                                | Employee first name                            |
| fatherName    | VARCHAR(255)   |                                | Father's name                                  |
| familyName    | VARCHAR(255)   |                                | Family/last name                               |
| gender        | VARCHAR(255)   |                                | Gender                                         |
| joinDate      | DATE           |                                | Date joined hospital                           |
| password      | VARCHAR(255)   |                                | Encrypted password                             |
| username      | VARCHAR(255)   |                                | Login username                                 |
| photo         | LONGTEXT       |                                | Employee photo (Base64/URL)                    |
| phone         | VARCHAR(255)   |                                | Contact phone number                           |
| CATEGORY_ID   | INTEGER        | FOREIGN KEY                    | References Categories.categoryId               |

**Foreign Key Constraints:**
- `FK_Employee_Category`: CATEGORY_ID → Categories(categoryId) [ON DELETE CASCADE]

**Note:** Employee types are distinguished by the `type` column:
- Admin
- Doctor
- Nurse
- pharmacist (Pharmacist)
- Accountant
- Receptionist
- Lab
- Xray

---

### 2. Categories

Stores employee category/position classifications.

**Table Name:** `Categories`

| Column Name   | Data Type      | Constraints                    | Description                    |
|---------------|----------------|--------------------------------|--------------------------------|
| categoryId    | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for category |
| categoryName  | VARCHAR(255)   | UNIQUE                         | Category name                  |

---

### 3. Qualifications

Stores employee educational qualifications (One-to-Many relationship with Employee).

**Table Name:** `Qualifications`

| Column Name        | Data Type      | Constraints                    | Description                           |
|--------------------|----------------|--------------------------------|---------------------------------------|
| qualId             | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for qualification   |
| instituteName      | VARCHAR(255)   |                                | Name of educational institution       |
| qualificationDate  | VARCHAR(255)   |                                | Date of qualification                 |
| qualificationName  | VARCHAR(255)   |                                | Name/title of qualification           |
| degree             | VARCHAR(255)   |                                | Degree type                           |
| employee_id        | INTEGER        | FOREIGN KEY                    | References Employee.employeeId        |

**Foreign Key Constraints:**
- `FK_Qualification_Employee`: employee_id → Employee(employeeId) [ON DELETE CASCADE]

---

### 4. WorkExperiences

Stores employee work experience history (One-to-Many relationship with Employee).

**Table Name:** `WorkExperinces`

| Column Name         | Data Type      | Constraints                    | Description                          |
|---------------------|----------------|--------------------------------|--------------------------------------|
| workExperienceId    | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for work experience|
| nameOfOrganization  | VARCHAR(255)   |                                | Organization name                    |
| position            | VARCHAR(255)   |                                | Job position/title                   |
| startDate           | VARCHAR(255)   |                                | Start date of employment             |
| endDate             | VARCHAR(255)   |                                | End date of employment               |
| employee_id         | INTEGER        | FOREIGN KEY                    | References Employee.employeeId       |

**Foreign Key Constraints:**
- `FK_WorkExperience_Employee`: employee_id → Employee(employeeId) [ON DELETE CASCADE]

---

### 5. Patients

Stores patient information and medical records.

**Table Name:** `Patients`

| Column Name    | Data Type      | Constraints                    | Description                        |
|----------------|----------------|--------------------------------|------------------------------------|
| patientId      | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for patient      |
| address        | VARCHAR(255)   |                                | Patient address                    |
| dob            | DATE           |                                | Date of birth                      |
| email          | VARCHAR(255)   |                                | Email address                      |
| familyName     | VARCHAR(255)   |                                | Family/last name                   |
| fatherName     | VARCHAR(255)   |                                | Father's name                      |
| gender         | VARCHAR(255)   |                                | Gender                             |
| joiningDate    | DATETIME       |                                | Date registered in hospital        |
| name           | VARCHAR(255)   |                                | Patient name                       |
| phone          | BIGINT         |                                | Contact phone number               |
| bloodGroup_id  | INTEGER        | FOREIGN KEY                    | References BloodGroups.bloodGroupId|
| nextOfKin_id   | INTEGER        | FOREIGN KEY                    | References NextOfKin.nextOfKinId   |

**Foreign Key Constraints:**
- `FK_Patient_BloodGroup`: bloodGroup_id → BloodGroups(bloodGroupId) [ON DELETE CASCADE]
- `FK_Patient_NextOfKin`: nextOfKin_id → NextOfKin(nextOfKinId) [ON DELETE CASCADE]

---

### 6. BloodGroups

Stores blood group types.

**Table Name:** `BloodGroups`

| Column Name     | Data Type      | Constraints                    | Description                    |
|-----------------|----------------|--------------------------------|--------------------------------|
| bloodGroupId    | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for blood group |
| bloodGroupName  | VARCHAR(255)   |                                | Blood group name (A+, B-, O+, etc.) |

---

### 7. NextOfKin

Stores emergency contact/next of kin information for patients.

**Table Name:** `NextOfKin`

| Column Name   | Data Type      | Constraints                    | Description                      |
|---------------|----------------|--------------------------------|----------------------------------|
| nextOfKinId   | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for next of kin|
| address       | VARCHAR(255)   |                                | Next of kin address              |
| fullName      | VARCHAR(255)   |                                | Full name                        |
| phone         | VARCHAR(255)   |                                | Contact phone number             |
| relationship  | VARCHAR(255)   |                                | Relationship to patient          |

---

### 8. RoomTypes

Stores different types of hospital rooms (ICU, General Ward, Private, etc.).

**Table Name:** `RoomTypes`

| Column Name   | Data Type      | Constraints                    | Description                    |
|---------------|----------------|--------------------------------|--------------------------------|
| roomTypeId    | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for room type|
| typeOfroom    | VARCHAR(255)   |                                | Room type name                 |
| roomCost      | DOUBLE         |                                | Cost per day/usage             |

---

### 9. Rooms

Stores hospital room information and bed availability.

**Table Name:** `Rooms`

| Column Name            | Data Type      | Constraints                    | Description                       |
|------------------------|----------------|--------------------------------|-----------------------------------|
| roomId                 | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for room        |
| roomNumber             | INTEGER        |                                | Room number                       |
| numberOfBeds           | INTEGER        |                                | Total beds in room                |
| numberOfAvailableBeds  | INTEGER        |                                | Currently available beds          |
| roomType_id            | INTEGER        | FOREIGN KEY                    | References RoomTypes.roomTypeId   |

**Foreign Key Constraints:**
- `FK_Room_RoomType`: roomType_id → RoomTypes(roomTypeId) [ON DELETE CASCADE]

---

### 10. BookBeds

Stores bed booking/allocation information for patients.

**Table Name:** `BookBeds`

| Column Name   | Data Type      | Constraints                    | Description                          |
|---------------|----------------|--------------------------------|--------------------------------------|
| bedId         | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for bed booking    |
| datePlaced    | DATETIME       |                                | Date booking was made                |
| departement   | VARCHAR(255)   |                                | Department name                      |
| status        | BOOLEAN        |                                | Booking status (active/inactive)     |
| patient_id    | INTEGER        | FOREIGN KEY                    | References Patients.patientId        |
| room_id       | INTEGER        | FOREIGN KEY                    | References Rooms.roomId              |

**Foreign Key Constraints:**
- `FK_BookBed_Patient`: patient_id → Patients(patientId) [ON DELETE CASCADE]
- `FK_BookBed_Room`: room_id → Rooms(roomId) [ON DELETE CASCADE]

---

### 11. Drugs

Stores drug/medication inventory information.

**Table Name:** `Drugs`

| Column Name    | Data Type      | Constraints                    | Description                       |
|----------------|----------------|--------------------------------|-----------------------------------|
| drugId         | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for drug        |
| cost           | DOUBLE         |                                | Unit cost of drug                 |
| name           | VARCHAR(255)   |                                | Drug name                         |
| quantity       | INTEGER        |                                | Available quantity in stock       |
| drug_expired   | DATETIME       |                                | Expiration date                   |
| startDate      | DATETIME       |                                | Date added to inventory           |
| employee_id    | INTEGER        | FOREIGN KEY                    | References Employee.employeeId    |

**Foreign Key Constraints:**
- `FK_Drug_Employee`: employee_id → Employee(employeeId) [ON DELETE CASCADE]

---

### 12. SelledDrugs

Stores records of drugs sold/dispensed to patients.

**Table Name:** `SelledDrugs`

| Column Name      | Data Type      | Constraints                    | Description                          |
|------------------|----------------|--------------------------------|--------------------------------------|
| selledDrugID     | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for sale record    |
| startDate        | DATE           |                                | Treatment start date                 |
| endDate          | DATE           |                                | Treatment end date                   |
| unitPerDay       | VARCHAR(255)   |                                | Dosage per day                       |
| quantity         | INTEGER        |                                | Quantity sold                        |
| selledDate       | DATE           |                                | Date of sale                         |
| Drug_ID          | INTEGER        | FOREIGN KEY                    | References Drugs.drugId              |
| pharmatiest_ID   | INTEGER        | FOREIGN KEY                    | References Employee.employeeId       |
| patient_ID       | INTEGER        | FOREIGN KEY                    | References Patients.patientId        |

**Foreign Key Constraints:**
- `FK_SelledDrug_Drug`: Drug_ID → Drugs(drugId) [ON DELETE CASCADE]
- `FK_SelledDrug_Pharmacist`: pharmatiest_ID → Employee(employeeId) [ON DELETE CASCADE]
- `FK_SelledDrug_Patient`: patient_ID → Patients(patientId) [ON DELETE CASCADE]

---

### 13. Diseases

Stores patient disease/diagnosis records.

**Table Name:** `Diseases`

| Column Name   | Data Type      | Constraints                    | Description                          |
|---------------|----------------|--------------------------------|--------------------------------------|
| diseaseId     | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for disease record |
| disease       | VARCHAR(255)   |                                | Disease name/diagnosis               |
| note          | VARCHAR(255)   |                                | Additional notes                     |
| diseaseDate   | DATETIME       |                                | Date of diagnosis                    |
| employee_id   | INTEGER        | FOREIGN KEY                    | References Employee.employeeId       |
| patient_id    | INTEGER        | FOREIGN KEY                    | References Patients.patientId        |

**Foreign Key Constraints:**
- `FK_Disease_Employee`: employee_id → Employee(employeeId) [ON DELETE CASCADE]
- `FK_Disease_Patient`: patient_id → Patients(patientId) [ON DELETE CASCADE]

---

### 14. Messages

Stores internal messaging between employees and patients.

**Table Name:** `Messages`

| Column Name       | Data Type      | Constraints                    | Description                            |
|-------------------|----------------|--------------------------------|----------------------------------------|
| messageId         | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for message          |
| messageBody       | VARCHAR(255)   |                                | Message content                        |
| subject           | VARCHAR(255)   |                                | Message subject                        |
| messageStatus     | BOOLEAN        |                                | Read/unread status                     |
| messageDate       | DATE           |                                | Date message was sent                  |
| from_employee_id  | INTEGER        | FOREIGN KEY                    | References Employee.employeeId (sender)|
| fto_employee_id   | INTEGER        | FOREIGN KEY                    | References Employee.employeeId (recipient)|
| patient_id        | INTEGER        | FOREIGN KEY                    | References Patients.patientId          |

**Foreign Key Constraints:**
- `FK_Message_FromEmployee`: from_employee_id → Employee(employeeId) [ON DELETE CASCADE]
- `FK_Message_ToEmployee`: fto_employee_id → Employee(employeeId) [ON DELETE CASCADE]
- `FK_Message_Patient`: patient_id → Patients(patientId) [ON DELETE CASCADE]

**Note:** Messages can be sent between employees (both from_employee_id and fto_employee_id populated) or from employee to patient (patient_id populated).

---

### 15. ShiftTimes

Stores shift timing templates for hospital staff.

**Table Name:** `ShiftTimes`

| Column Name   | Data Type      | Constraints                    | Description                    |
|---------------|----------------|--------------------------------|--------------------------------|
| shiftTimeID   | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for shift time |
| fromTime      | VARCHAR(255)   |                                | Shift start time               |
| toTime        | VARCHAR(255)   |                                | Shift end time                 |

---

### 16. NursesServiceTimes

Stores nurse shift assignments and schedules.

**Table Name:** `NursesServiceTimes`

| Column Name         | Data Type      | Constraints                    | Description                          |
|---------------------|----------------|--------------------------------|--------------------------------------|
| nurseServiceTimeID  | INTEGER        | PRIMARY KEY, AUTO_INCREMENT    | Unique identifier for service record |
| serviceDate         | DATETIME       |                                | Date of service                      |
| department          | VARCHAR(255)   |                                | Department assigned to               |
| shiftTime_id        | INTEGER        | FOREIGN KEY                    | References ShiftTimes.shiftTimeID    |
| nurse_id            | INTEGER        | FOREIGN KEY                    | References Employee.employeeId       |

**Foreign Key Constraints:**
- `FK_NurseServiceTime_ShiftTime`: shiftTime_id → ShiftTimes(shiftTimeID) [ON DELETE CASCADE]
- `FK_NurseServiceTime_Nurse`: nurse_id → Employee(employeeId) [ON DELETE CASCADE]

---

## Entity Relationships Summary

### One-to-One Relationships
- Employee → Category
- Patient → BloodGroup
- Patient → NextOfKin
- Room → RoomType
- BookBed → Patient
- BookBed → Room
- Drug → Employee
- SelledDrug → Drug
- SelledDrug → Pharmacist (Employee)
- SelledDrug → Patient
- Disease → Employee
- Disease → Patient
- Message → FromEmployee (Employee)
- Message → ToEmployee (Employee)
- Message → Patient
- NurseServiceTime → ShiftTime
- NurseServiceTime → Nurse (Employee)

### One-to-Many Relationships
- Employee → Qualifications (One employee can have multiple qualifications)
- Employee → WorkExperiences (One employee can have multiple work experiences)

### Inheritance Hierarchy
- Employee (parent) uses Single Table Inheritance
  - Admin
  - Doctor
  - Nurse
  - Pharmacist
  - Accountant
  - Receptionist
  - Lab
  - Xray

---

## Foreign Key Constraints Summary

| Table Name          | Column Name       | References Table → Column      | Delete Action |
|---------------------|-------------------|--------------------------------|---------------|
| Employee            | CATEGORY_ID       | Categories → categoryId        | CASCADE       |
| Qualifications      | employee_id       | Employee → employeeId          | CASCADE       |
| WorkExperinces      | employee_id       | Employee → employeeId          | CASCADE       |
| Patients            | bloodGroup_id     | BloodGroups → bloodGroupId     | CASCADE       |
| Patients            | nextOfKin_id      | NextOfKin → nextOfKinId        | CASCADE       |
| Rooms               | roomType_id       | RoomTypes → roomTypeId         | CASCADE       |
| BookBeds            | patient_id        | Patients → patientId           | CASCADE       |
| BookBeds            | room_id           | Rooms → roomId                 | CASCADE       |
| Drugs               | employee_id       | Employee → employeeId          | CASCADE       |
| SelledDrugs         | Drug_ID           | Drugs → drugId                 | CASCADE       |
| SelledDrugs         | pharmatiest_ID    | Employee → employeeId          | CASCADE       |
| SelledDrugs         | patient_ID        | Patients → patientId           | CASCADE       |
| Diseases            | employee_id       | Employee → employeeId          | CASCADE       |
| Diseases            | patient_id        | Patients → patientId           | CASCADE       |
| Messages            | from_employee_id  | Employee → employeeId          | CASCADE       |
| Messages            | fto_employee_id   | Employee → employeeId          | CASCADE       |
| Messages            | patient_id        | Patients → patientId           | CASCADE       |
| NursesServiceTimes  | shiftTime_id      | ShiftTimes → shiftTimeID       | CASCADE       |
| NursesServiceTimes  | nurse_id          | Employee → employeeId          | CASCADE       |

**Total Foreign Key Constraints:** 20

---

## Database Setup Instructions

### Prerequisites
- MySQL Server 8.0+ installed and running on `localhost:3306`
- MySQL root password set to `12345678`

### Setup Steps

1. **Create Database:**
   ```bash
   mysql -u root -p < database-setup.sql
   ```
   Enter password: `12345678`

2. **Automatic Table Creation:**
   All tables will be automatically created by Hibernate when the application runs for the first time due to the `hibernate.hbm2ddl.auto=update` configuration.

3. **Verification:**
   ```sql
   USE hospital_db;
   SHOW TABLES;
   ```

### Expected Tables
```
Employee
Categories
Qualifications
WorkExperinces
Patients
BloodGroups
NextOfKin
RoomTypes
Rooms
BookBeds
Drugs
SelledDrugs
Diseases
Messages
ShiftTimes
NursesServiceTimes
```

---

## Notes

1. **Cascade Delete:** All foreign key relationships use `CascadeType.ALL`, meaning deleting a parent record will automatically delete all associated child records.

2. **Auto-increment:** All primary keys use `GenerationType.AUTO` for automatic ID generation.

3. **Unique Constraints:**
   - Employee.email
   - Categories.categoryName

4. **Single Table Inheritance:** The Employee table uses a discriminator column (`type`) to distinguish between different employee types, avoiding the need for separate tables for each employee role.

5. **LOB Fields:** Employee.photo is stored as LONGTEXT for storing Base64 encoded images or URLs.

6. **Non-Entity Classes:** `PatientDrugInvoice` and `EmployeeStatatistic` are DTO classes used for reporting and do not create database tables.
