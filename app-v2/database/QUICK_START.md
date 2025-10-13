# Quick Start - Sample Data

## Load Sample Data in 3 Steps

### Step 1: Start the Application
```bash
./mvnw-java17.sh spring-boot:run
```
Wait for the application to start and create the database schema.

### Step 2: Load Sample Data
```bash
./scripts/load-sample-data.sh
```
Press 'y' when prompted to confirm.

### Step 3: Login and Test
Open browser: http://localhost:8080

---

## 🔐 Quick Login Credentials

**Password for ALL accounts: `password123`**

| Role | Username | Email |
|------|----------|-------|
| 👨‍💼 Admin | `admin` | admin@hospital.com |
| 👨‍⚕️ Doctor (Cardiology) | `dr.sarah` | sarah.johnson@hospital.com |
| 👨‍⚕️ Doctor (Pediatrics) | `dr.michael` | michael.smith@hospital.com |
| 👩‍⚕️ Nurse (Morning) | `nurse.emily` | emily.brown@hospital.com |
| 👩‍⚕️ Nurse (Afternoon) | `nurse.jessica` | jessica.williams@hospital.com |
| 💊 Pharmacist | `pharm.robert` | robert.davis@hospital.com |
| 📋 Receptionist | `recep.lisa` | lisa.wilson@hospital.com |
| 💰 Accountant | `acc.daniel` | daniel.martinez@hospital.com |
| 🔬 Lab Technician | `lab.amanda` | amanda.garcia@hospital.com |
| 📷 X-ray Technician | `xray.chris` | chris.rodriguez@hospital.com |

---

## 📊 What's Included

✅ **10 Employees** across all roles
✅ **5 Patients** with medical records
✅ **5 Diagnosed Diseases**
✅ **10 Drugs** in pharmacy inventory
✅ **10 Hospital Rooms** (5 types)
✅ **3 Bed Bookings** (1 active admission)
✅ **7 Drug Sales** transactions
✅ **4 Messages** between staff

---

## 🧪 Test Scenarios

### 1️⃣ Admin Dashboard
Login: `admin / password123`
- View all employees
- View system statistics
- Manage hospital operations

### 2️⃣ Doctor Workflow
Login: `dr.sarah / password123`
- View assigned patients (David, James, Robert)
- Review disease diagnoses
- Check patient medical history

### 3️⃣ Pharmacy Management
Login: `pharm.robert / password123`
- Check drug inventory (10 items)
- View low stock alerts
- Process drug sales
- Review sales history (7 transactions)

### 4️⃣ Patient Registration
Login: `recep.lisa / password123`
- View existing patients (5 total)
- Register new patient
- Book hospital bed
- View room availability

### 5️⃣ Nurse Duties
Login: `nurse.emily / password123`
- View assigned shift (Morning 6AM-2PM)
- Check patient assignments
- Access patient records

---

## ⚡ Quick Commands

```bash
# Start application
./mvnw-java17.sh spring-boot:run

# Load sample data
./scripts/load-sample-data.sh

# Check database
mysql -u hospital_user -p hospital_v2_db
# Password: hospital_password

# View loaded data
mysql -u hospital_user -p hospital_v2_db -e "SELECT COUNT(*) FROM employee;"
mysql -u hospital_user -p hospital_v2_db -e "SELECT COUNT(*) FROM patient;"
mysql -u hospital_user -p hospital_v2_db -e "SELECT COUNT(*) FROM drug;"
```

---

## 🔄 Reset Data

To clear all sample data and reload:

```bash
# Stop the application first
# Then connect to MySQL and run:

mysql -u hospital_user -p hospital_v2_db

# In MySQL prompt:
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE message;
TRUNCATE TABLE book_bed;
TRUNCATE TABLE selled_drug;
TRUNCATE TABLE drug;
TRUNCATE TABLE disease;
TRUNCATE TABLE patient;
TRUNCATE TABLE employee;
TRUNCATE TABLE room;
TRUNCATE TABLE category;
TRUNCATE TABLE blood_group;
SET FOREIGN_KEY_CHECKS = 1;

# Exit MySQL and reload:
./scripts/load-sample-data.sh
```

---

## 📖 Full Documentation

For detailed information, see [SAMPLE_DATA_README.md](./SAMPLE_DATA_README.md)
