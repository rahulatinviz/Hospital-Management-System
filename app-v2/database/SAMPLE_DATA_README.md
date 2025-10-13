# Sample Data for Hospital Management System

This directory contains scripts to populate the database with sample data for testing the application end-to-end.

## Overview

The sample data includes:
- **8 Employee Categories/Roles**: Admin, Doctor, Nurse, Pharmacist, Receptionist, Accountant, Lab Technician, X-ray Technician
- **8 Blood Groups**: A+, A-, B+, B-, AB+, AB-, O+, O-
- **3 Shift Times**: Morning, Afternoon, Night
- **5 Room Types**: General Ward, Semi-Private, Private, ICU, Emergency
- **10 Rooms**: Various room numbers with different types
- **10 Employees**: One of each role with credentials
- **5 Patients**: With medical history and next of kin
- **5 Diseases**: Diagnosed conditions linked to patients and doctors
- **10 Drugs**: Pharmacy inventory with pricing and expiry dates
- **7 Drug Sales**: Transaction records
- **3 Bed Bookings**: Room reservations (1 active, 2 discharged)
- **4 Messages**: Inter-employee communications

## Prerequisites

Before loading sample data:

1. **MySQL Server Running**: Ensure MySQL is running on `localhost:3306`
2. **Database Created**: The database `hospital_v2_db` should exist
3. **Schema Created**: Run the Spring Boot application at least once so Hibernate creates all tables
4. **Database Credentials**: Verify credentials in `application.properties`

## How to Load Sample Data

### Method 1: Using the Shell Script (Recommended)

```bash
# From the project root directory
./scripts/load-sample-data.sh
```

The script will:
- Verify database connection
- Check if schema exists
- Ask for confirmation
- Load all sample data
- Display summary and login credentials

### Method 2: Using MySQL Command Line

```bash
# Navigate to the project root
cd /path/to/Hospital-Management-System/app-v2

# Load the SQL file
mysql -h localhost -P 3306 -u hospital_user -p hospital_v2_db < database/init/02-sample-data.sql
# Enter password when prompted: hospital_password
```

### Method 3: Using Docker

If using Docker Compose:

```bash
# Copy the SQL file into the running container
docker cp database/init/02-sample-data.sql hospital-db:/tmp/

# Execute the SQL file
docker exec -i hospital-db mysql -u hospital_user -p hospital_v2_db < /tmp/02-sample-data.sql
```

## Login Credentials

All employees use the password: **`password123`**

### Admin
- **Username**: `admin`
- **Email**: `admin@hospital.com`
- **Role**: Administrator with full access

### Doctors
1. **Dr. Sarah Johnson** (Cardiologist)
   - Username: `dr.sarah`
   - Email: `sarah.johnson@hospital.com`

2. **Dr. Michael Smith** (Pediatrician)
   - Username: `dr.michael`
   - Email: `michael.smith@hospital.com`

### Nurses
1. **Emily Brown**
   - Username: `nurse.emily`
   - Email: `emily.brown@hospital.com`
   - Shift: Morning (6 AM - 2 PM)

2. **Jessica Williams**
   - Username: `nurse.jessica`
   - Email: `jessica.williams@hospital.com`
   - Shift: Afternoon (2 PM - 10 PM)

### Pharmacist
- **Robert Davis**
  - Username: `pharm.robert`
  - Email: `robert.davis@hospital.com`

### Receptionist
- **Lisa Wilson**
  - Username: `recep.lisa`
  - Email: `lisa.wilson@hospital.com`

### Accountant
- **Daniel Martinez**
  - Username: `acc.daniel`
  - Email: `daniel.martinez@hospital.com`

### Lab Technician
- **Amanda Garcia**
  - Username: `lab.amanda`
  - Email: `amanda.garcia@hospital.com`

### X-ray Technician
- **Christopher Rodriguez**
  - Username: `xray.chris`
  - Email: `chris.rodriguez@hospital.com`

## Sample Patients

1. **David Thompson** (Male, A+)
   - Has Hypertension (under treatment by Dr. Sarah)
   - Previous ICU stay (discharged)

2. **Jennifer Anderson** (Female, B+)
   - Recovered from Common Cold (treated by Dr. Michael)

3. **James Taylor** (Male, O+)
   - Coronary Artery Disease (under treatment by Dr. Sarah)
   - Currently admitted in Private Room 301

4. **Patricia Moore** (Female, A-)
   - Type 2 Diabetes (under treatment by Dr. Michael)
   - Previous Semi-Private room stay (discharged)

5. **Robert Jackson** (Male, AB+)
   - Asthma (under treatment by Dr. Sarah)

## Testing Scenarios

### 1. Patient Management
- Login as **Receptionist** (recep.lisa)
- View existing patients
- Register a new patient
- Update patient information

### 2. Doctor Workflow
- Login as **Doctor** (dr.sarah)
- View assigned patients
- Add new disease diagnosis
- Review patient medical history

### 3. Pharmacy Operations
- Login as **Pharmacist** (pharm.robert)
- View drug inventory
- Check low stock items
- Process drug sales
- View sales history

### 4. Room Management
- Login as **Admin** or **Receptionist**
- View available rooms
- Book a bed for a patient
- Check bed occupancy
- Discharge a patient

### 5. Messaging System
- Login as any employee
- View received messages
- Compose new messages
- Send messages to other employees

### 6. Admin Functions
- Login as **Admin** (admin)
- View all employees
- Add new employee
- Manage employee roles
- View system reports

## Database Configuration

The sample data script uses these default settings:

```properties
DB_HOST=localhost
DB_PORT=3306
DB_NAME=hospital_v2_db
DB_USER=hospital_user
DB_PASSWORD=hospital_password
```

You can override these by setting environment variables:

```bash
export DB_HOST=your_host
export DB_PORT=your_port
export DB_NAME=your_database
export DB_USER=your_username
export DB_PASSWORD=your_password

./scripts/load-sample-data.sh
```

## Clearing Sample Data

To remove all sample data and start fresh:

```sql
-- Connect to MySQL
mysql -h localhost -u hospital_user -p hospital_v2_db

-- Disable foreign key checks
SET FOREIGN_KEY_CHECKS = 0;

-- Truncate all tables
TRUNCATE TABLE message;
TRUNCATE TABLE book_bed;
TRUNCATE TABLE selled_drug;
TRUNCATE TABLE drug;
TRUNCATE TABLE disease;
TRUNCATE TABLE patient;
TRUNCATE TABLE next_of_kin;
TRUNCATE TABLE work_experience;
TRUNCATE TABLE qualification;
TRUNCATE TABLE nurse_service_time;
TRUNCATE TABLE xray_technician;
TRUNCATE TABLE lab_technician;
TRUNCATE TABLE accountant;
TRUNCATE TABLE receptionist;
TRUNCATE TABLE pharmacist;
TRUNCATE TABLE nurse;
TRUNCATE TABLE doctor;
TRUNCATE TABLE employee;
TRUNCATE TABLE room;
TRUNCATE TABLE room_type;
TRUNCATE TABLE shift_time;
TRUNCATE TABLE blood_group;
TRUNCATE TABLE category;
TRUNCATE TABLE refresh_token;

-- Re-enable foreign key checks
SET FOREIGN_KEY_CHECKS = 1;
```

## Notes

- **Passwords**: All employee passwords are BCrypt hashed. The plaintext password is `password123`
- **IDs**: The sample data uses specific IDs for easy reference. These may conflict if you've already added data manually
- **Relationships**: All foreign key relationships are properly maintained
- **Timestamps**: All records use `NOW()` for created_at and updated_at fields
- **Data Integrity**: The script includes proper data to test all relationships and business logic

## Support

If you encounter any issues:

1. Verify MySQL server is running
2. Check database credentials in `application.properties`
3. Ensure the application has run at least once (to create schema)
4. Check MySQL error logs
5. Verify SQL syntax compatibility with your MySQL version (8.0+ recommended)

## File Structure

```
database/
├── init/
│   ├── 01-init.sql           # Initial database and user setup
│   └── 02-sample-data.sql    # Sample data (this file)
└── SAMPLE_DATA_README.md     # This documentation

scripts/
└── load-sample-data.sh       # Helper script to load data
```
