-- ============================================================================
-- Hospital Management System - Sample Test Data Script
-- ============================================================================
-- This script populates all tables with sample testing data
-- All foreign key constraints are honored by inserting data in correct order
-- ============================================================================

USE hospital_db;

-- Disable foreign key checks temporarily for clean slate
SET FOREIGN_KEY_CHECKS = 0;

-- Clean existing data (optional - comment out if you want to preserve existing data)
TRUNCATE TABLE NursesServiceTimes;
TRUNCATE TABLE Messages;
TRUNCATE TABLE Diseases;
TRUNCATE TABLE SelledDrugs;
TRUNCATE TABLE Drugs;
TRUNCATE TABLE BookBeds;
TRUNCATE TABLE Rooms;
TRUNCATE TABLE RoomTypes;
TRUNCATE TABLE Patients;
TRUNCATE TABLE WorkExperinces;
TRUNCATE TABLE Qualifications;
TRUNCATE TABLE Employee;
TRUNCATE TABLE Categories;
TRUNCATE TABLE BloodGroups;
TRUNCATE TABLE NextOfKin;
TRUNCATE TABLE ShiftTimes;

-- Re-enable foreign key checks
SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================================
-- 1. Categories (No dependencies)
-- ============================================================================
INSERT INTO Categories (categoryId, categoryName) VALUES
(1, 'Senior Consultant'),
(2, 'Junior Doctor'),
(3, 'Head Nurse'),
(4, 'Staff Nurse'),
(5, 'Senior Pharmacist'),
(6, 'Chief Accountant'),
(7, 'Receptionist'),
(8, 'Lab Technician'),
(9, 'Radiologist'),
(10, 'Administrator');

-- ============================================================================
-- 2. BloodGroups (No dependencies)
-- ============================================================================
INSERT INTO BloodGroups (bloodGroupId, bloodGroupName) VALUES
(1, 'A+'),
(2, 'A-'),
(3, 'B+'),
(4, 'B-'),
(5, 'O+'),
(6, 'O-'),
(7, 'AB+'),
(8, 'AB-');

-- ============================================================================
-- 3. NextOfKin (No dependencies)
-- ============================================================================
INSERT INTO NextOfKin (nextOfKinId, address, fullName, phone, relationship) VALUES
(1, '123 Main Street, Nairobi', 'Mary Johnson', '+254722111222', 'Spouse'),
(2, '456 Oak Avenue, Mombasa', 'James Wilson', '+254733222333', 'Son'),
(3, '789 Pine Road, Kisumu', 'Sarah Brown', '+254744333444', 'Daughter'),
(4, '321 Elm Street, Nakuru', 'David Martinez', '+254755444555', 'Brother'),
(5, '654 Cedar Lane, Eldoret', 'Jennifer Davis', '+254766555666', 'Sister'),
(6, '987 Birch Court, Thika', 'Michael Anderson', '+254777666777', 'Father'),
(7, '147 Maple Drive, Nyeri', 'Lisa Thompson', '+254788777888', 'Mother'),
(8, '258 Walnut Place, Kakamega', 'Robert Garcia', '+254799888999', 'Husband'),
(9, '369 Spruce Way, Machakos', 'Patricia Lee', '+254711999000', 'Wife'),
(10, '741 Ash Boulevard, Kitale', 'Christopher White', '+254722000111', 'Uncle');

-- ============================================================================
-- 4. ShiftTimes (No dependencies)
-- ============================================================================
INSERT INTO ShiftTimes (shiftTimeID, fromTime, toTime) VALUES
(1, '06:00 AM', '02:00 PM'),
(2, '02:00 PM', '10:00 PM'),
(3, '10:00 PM', '06:00 AM'),
(4, '08:00 AM', '04:00 PM'),
(5, '12:00 PM', '08:00 PM');

-- ============================================================================
-- 5. RoomTypes (No dependencies)
-- ============================================================================
INSERT INTO RoomTypes (roomTypeId, typeOfroom, roomCost) VALUES
(1, 'ICU', 15000.00),
(2, 'Private Ward', 8000.00),
(3, 'General Ward', 3000.00),
(4, 'VIP Suite', 25000.00),
(5, 'Maternity Ward', 5000.00),
(6, 'Pediatric Ward', 4000.00),
(7, 'Emergency Room', 10000.00);

-- ============================================================================
-- 6. Employee (Depends on Categories)
-- ============================================================================
-- Note: Password is 'password123' for all test accounts (MD5 + Base64 encrypted: SCyBHaXVtLxtSX/6mEkeOA==)
INSERT INTO Employee (employeeId, type, address, dob, email, firstName, fatherName, familyName, gender, joinDate, password, username, photo, phone, CATEGORY_ID) VALUES
-- Admin
(1, 'Admin', '100 Admin Street, Nairobi', '1975-05-15', 'admin@hospital.com', 'John', 'Robert', 'Smith', 'Male', '2015-01-10', 'SCyBHaXVtLxtSX/6mEkeOA==', 'admin', '/images/admin.jpg', '+254700111222', 10),

-- Doctors
(2, 'Doctor', '200 Medical Lane, Nairobi', '1980-03-20', 'dr.johnson@hospital.com', 'Emily', 'William', 'Johnson', 'Female', '2016-06-15', 'SCyBHaXVtLxtSX/6mEkeOA==', 'dr.johnson', '/images/dr_johnson.jpg', '+254700222333', 1),
(3, 'Doctor', '300 Healthcare Ave, Mombasa', '1985-07-12', 'dr.williams@hospital.com', 'Michael', 'David', 'Williams', 'Male', '2017-03-20', 'SCyBHaXVtLxtSX/6mEkeOA==', 'dr.williams', '/images/dr_williams.jpg', '+254700333444', 1),
(4, 'Doctor', '400 Clinic Road, Kisumu', '1982-11-08', 'dr.brown@hospital.com', 'Sarah', 'Thomas', 'Brown', 'Female', '2018-09-10', 'SCyBHaXVtLxtSX/6mEkeOA==', 'dr.brown', '/images/dr_brown.jpg', '+254700444555', 2),

-- Nurses
(5, 'Nurse', '500 Care Street, Nakuru', '1988-02-14', 'nurse.davis@hospital.com', 'Jennifer', 'James', 'Davis', 'Female', '2017-05-12', 'SCyBHaXVtLxtSX/6mEkeOA==', 'nurse.davis', '/images/nurse_davis.jpg', '+254700555666', 3),
(6, 'Nurse', '600 Health Plaza, Eldoret', '1990-09-25', 'nurse.wilson@hospital.com', 'Amanda', 'Richard', 'Wilson', 'Female', '2018-02-20', 'SCyBHaXVtLxtSX/6mEkeOA==', 'nurse.wilson', '/images/nurse_wilson.jpg', '+254700666777', 4),
(7, 'Nurse', '700 Medical Court, Thika', '1992-12-30', 'nurse.taylor@hospital.com', 'Lisa', 'Charles', 'Taylor', 'Female', '2019-07-15', 'SCyBHaXVtLxtSX/6mEkeOA==', 'nurse.taylor', '/images/nurse_taylor.jpg', '+254700777888', 4),

-- Pharmacists
(8, 'pharmacist', '800 Pharmacy Lane, Nyeri', '1986-06-18', 'pharm.martinez@hospital.com', 'Carlos', 'Jose', 'Martinez', 'Male', '2016-11-05', 'SCyBHaXVtLxtSX/6mEkeOA==', 'pharm.martinez', '/images/pharm_martinez.jpg', '+254700888999', 5),
(9, 'pharmacist', '900 Drug Street, Kakamega', '1989-04-22', 'pharm.garcia@hospital.com', 'Maria', 'Luis', 'Garcia', 'Female', '2018-08-10', 'SCyBHaXVtLxtSX/6mEkeOA==', 'pharm.garcia', '/images/pharm_garcia.jpg', '+254700999000', 5),

-- Accountants
(10, 'Accountant', '1000 Finance Road, Machakos', '1983-08-05', 'acc.anderson@hospital.com', 'Robert', 'Paul', 'Anderson', 'Male', '2016-04-18', 'SCyBHaXVtLxtSX/6mEkeOA==', 'acc.anderson', '/images/acc_anderson.jpg', '+254711000111', 6),

-- Receptionists
(11, 'Receptionist', '1100 Front Desk Ave, Kitale', '1991-01-20', 'rec.thomas@hospital.com', 'Jessica', 'Mark', 'Thomas', 'Female', '2018-10-22', 'SCyBHaXVtLxtSX/6mEkeOA==', 'rec.thomas', '/images/rec_thomas.jpg', '+254711111222', 7),
(12, 'Receptionist', '1200 Reception Plaza, Nairobi', '1993-05-16', 'rec.moore@hospital.com', 'Ashley', 'Andrew', 'Moore', 'Female', '2019-03-14', 'SCyBHaXVtLxtSX/6mEkeOA==', 'rec.moore', '/images/rec_moore.jpg', '+254711222333', 7),

-- Lab Technicians
(13, 'Lab', '1300 Laboratory Street, Mombasa', '1987-10-11', 'lab.jackson@hospital.com', 'Daniel', 'Kevin', 'Jackson', 'Male', '2017-08-25', 'SCyBHaXVtLxtSX/6mEkeOA==', 'lab.jackson', '/images/lab_jackson.jpg', '+254711333444', 8),

-- X-ray Technicians
(14, 'Xray', '1400 Radiology Lane, Kisumu', '1984-03-28', 'xray.white@hospital.com', 'Steven', 'Brian', 'White', 'Male', '2016-12-05', 'SCyBHaXVtLxtSX/6mEkeOA==', 'xray.white', '/images/xray_white.jpg', '+254711444555', 9);

-- ============================================================================
-- 7. Qualifications (Depends on Employee)
-- ============================================================================
INSERT INTO Qualifications (qualId, instituteName, qualificationDate, qualificationName, degree, employee_id) VALUES
-- Admin Qualifications
(1, 'University of Nairobi', '2000-06-15', 'MBA in Healthcare Management', 'Masters', 1),
(2, 'Kenyatta University', '1997-12-10', 'Bachelor of Business Administration', 'Bachelor', 1),

-- Doctor Qualifications
(3, 'University of Nairobi Medical School', '2005-11-20', 'Doctor of Medicine', 'MD', 2),
(4, 'Royal College of Physicians', '2008-06-15', 'Cardiology Specialization', 'Fellowship', 2),
(5, 'Moi University', '2010-08-22', 'Doctor of Medicine', 'MD', 3),
(6, 'Jomo Kenyatta University', '2007-05-18', 'Doctor of Medicine', 'MD', 4),
(7, 'University of Nairobi', '2010-12-12', 'Pediatrics Specialization', 'Diploma', 4),

-- Nurse Qualifications
(8, 'Kenya Medical Training College', '2010-09-14', 'Bachelor of Science in Nursing', 'Bachelor', 5),
(9, 'Kenya Medical Training College', '2012-07-20', 'Diploma in Nursing', 'Diploma', 6),
(10, 'Nairobi University', '2014-11-30', 'Bachelor of Science in Nursing', 'Bachelor', 7),

-- Pharmacist Qualifications
(11, 'University of Nairobi', '2009-08-15', 'Bachelor of Pharmacy', 'Bachelor', 8),
(12, 'Strathmore University', '2012-06-10', 'Master of Pharmacy', 'Masters', 8),
(13, 'Moi University', '2011-09-25', 'Bachelor of Pharmacy', 'Bachelor', 9),

-- Accountant Qualifications
(14, 'Kenyatta University', '2006-12-05', 'Bachelor of Commerce', 'Bachelor', 10),
(15, 'CPA Kenya', '2008-11-20', 'Certified Public Accountant', 'CPA', 10),

-- Lab Technician Qualifications
(16, 'Kenya Medical Training College', '2010-06-30', 'Diploma in Medical Laboratory Technology', 'Diploma', 13),

-- X-ray Technician Qualifications
(17, 'Kenya Medical Training College', '2009-08-18', 'Diploma in Radiography', 'Diploma', 14);

-- ============================================================================
-- 8. WorkExperiences (Depends on Employee)
-- ============================================================================
INSERT INTO WorkExperinces (workExperienceId, nameOfOrganization, position, startDate, endDate, employee_id) VALUES
-- Admin Work Experience
(1, 'Aga Khan Hospital', 'Hospital Administrator', '2010-01-15', '2014-12-31', 1),
(2, 'Nairobi Hospital', 'Assistant Administrator', '2005-06-01', '2009-12-31', 1),

-- Doctor Work Experience
(3, 'Kenyatta National Hospital', 'Cardiologist', '2009-07-01', '2016-05-31', 2),
(4, 'Mombasa Hospital', 'General Practitioner', '2012-03-15', '2017-02-28', 3),
(5, 'Kisumu Medical Center', 'Pediatrician', '2011-09-01', '2018-08-31', 4),

-- Nurse Work Experience
(6, 'Aga Khan Hospital', 'Staff Nurse', '2012-06-01', '2017-04-30', 5),
(7, 'Nakuru General Hospital', 'Junior Nurse', '2013-08-15', '2018-01-31', 6),

-- Pharmacist Work Experience
(8, 'Goodlife Pharmacy', 'Pharmacist', '2010-10-01', '2016-10-31', 8),
(9, 'Haltons Pharmacy', 'Assistant Pharmacist', '2013-01-15', '2018-07-31', 9),

-- Accountant Work Experience
(10, 'Nairobi Women\'s Hospital', 'Senior Accountant', '2009-05-01', '2016-03-31', 10),

-- Lab Technician Work Experience
(11, 'Lancet Laboratories', 'Laboratory Technician', '2011-09-01', '2017-07-31', 13);

-- ============================================================================
-- 9. Patients (Depends on BloodGroups, NextOfKin)
-- ============================================================================
INSERT INTO Patients (patientId, address, dob, email, familyName, fatherName, gender, joiningDate, name, phone, bloodGroup_id, nextOfKin_id) VALUES
(1, '50 Patient Street, Nairobi', '1990-05-12', 'john.kamau@email.com', 'Kamau', 'Peter Kamau', 'Male', '2024-01-15 09:30:00', 'John', 254722111222, 1, 1),
(2, '75 Health Road, Mombasa', '1985-08-20', 'mary.wanjiru@email.com', 'Wanjiru', 'Joseph Wanjiru', 'Female', '2024-01-20 10:15:00', 'Mary', 254733222333, 2, 2),
(3, '100 Care Lane, Kisumu', '1978-11-30', 'james.otieno@email.com', 'Otieno', 'Samuel Otieno', 'Male', '2024-02-05 14:20:00', 'James', 254744333444, 3, 3),
(4, '125 Medical Ave, Nakuru', '1995-03-18', 'grace.njeri@email.com', 'Njeri', 'Francis Njeri', 'Female', '2024-02-10 11:45:00', 'Grace', 254755444555, 5, 4),
(5, '150 Wellness Street, Eldoret', '1982-07-22', 'david.kipchoge@email.com', 'Kipchoge', 'Daniel Kipchoge', 'Male', '2024-02-15 08:30:00', 'David', 254766555666, 4, 5),
(6, '175 Hospital Road, Thika', '1992-12-05', 'sarah.akinyi@email.com', 'Akinyi', 'George Akinyi', 'Female', '2024-03-01 13:10:00', 'Sarah', 254777666777, 7, 6),
(7, '200 Clinic Plaza, Nyeri', '1988-09-14', 'peter.mwangi@email.com', 'Mwangi', 'John Mwangi', 'Male', '2024-03-05 09:00:00', 'Peter', 254788777888, 6, 7),
(8, '225 Treatment Center, Kakamega', '1975-04-28', 'jane.mutua@email.com', 'Mutua', 'Patrick Mutua', 'Female', '2024-03-10 15:30:00', 'Jane', 254799888999, 1, 8),
(9, '250 Recovery Lane, Machakos', '1998-01-10', 'michael.ochieng@email.com', 'Ochieng', 'Robert Ochieng', 'Male', '2024-03-15 10:20:00', 'Michael', 254711999000, 5, 9),
(10, '275 Healing Street, Kitale', '1991-06-25', 'anne.chebet@email.com', 'Chebet', 'William Chebet', 'Female', '2024-03-20 12:00:00', 'Anne', 254722000111, 3, 10);

-- ============================================================================
-- 10. Rooms (Depends on RoomTypes)
-- ============================================================================
INSERT INTO Rooms (roomId, roomNumber, numberOfBeds, numberOfAvailableBeds, roomType_id) VALUES
-- ICU Rooms
(1, 101, 1, 0, 1),
(2, 102, 1, 1, 1),
(3, 103, 1, 0, 1),

-- Private Wards
(4, 201, 1, 1, 2),
(5, 202, 1, 0, 2),
(6, 203, 1, 1, 2),
(7, 204, 1, 1, 2),

-- General Wards
(8, 301, 4, 2, 3),
(9, 302, 4, 4, 3),
(10, 303, 6, 3, 3),

-- VIP Suites
(11, 401, 1, 1, 4),
(12, 402, 1, 0, 4),

-- Maternity Ward
(13, 501, 2, 1, 5),
(14, 502, 3, 2, 5),

-- Pediatric Ward
(15, 601, 4, 1, 6),

-- Emergency Room
(16, 701, 2, 2, 7);

-- ============================================================================
-- 11. BookBeds (Depends on Patients, Rooms)
-- ============================================================================
INSERT INTO BookBeds (bedId, datePlaced, departement, status, patient_id, room_id) VALUES
(1, '2024-01-15 10:00:00', 'Cardiology', 1, 1, 1),
(2, '2024-02-05 15:00:00', 'General Medicine', 1, 3, 3),
(3, '2024-02-10 12:00:00', 'Orthopedics', 1, 4, 5),
(4, '2024-03-01 14:00:00', 'Obstetrics', 1, 6, 12),
(5, '2024-03-10 16:00:00', 'General Medicine', 1, 8, 8),
(6, '2024-03-15 11:00:00', 'Pediatrics', 1, 9, 8);

-- ============================================================================
-- 12. Drugs (Depends on Employee)
-- ============================================================================
INSERT INTO Drugs (drugId, cost, name, quantity, drug_expired, startDate, employee_id) VALUES
(1, 500.00, 'Paracetamol 500mg', 1000, '2025-12-31', '2024-01-10', 8),
(2, 1200.00, 'Amoxicillin 250mg', 500, '2025-10-31', '2024-01-10', 8),
(3, 2500.00, 'Metformin 500mg', 750, '2026-06-30', '2024-01-15', 8),
(4, 3500.00, 'Atorvastatin 20mg', 400, '2026-03-31', '2024-01-20', 9),
(5, 800.00, 'Ibuprofen 400mg', 1200, '2025-11-30', '2024-02-01', 9),
(6, 1500.00, 'Ciprofloxacin 500mg', 300, '2025-09-30', '2024-02-05', 8),
(7, 4500.00, 'Amlodipine 5mg', 600, '2026-08-31', '2024-02-10', 9),
(8, 2000.00, 'Omeprazole 20mg', 800, '2026-01-31', '2024-02-15', 8),
(9, 5500.00, 'Insulin Glargine', 150, '2025-07-31', '2024-03-01', 9),
(10, 3000.00, 'Azithromycin 500mg', 250, '2025-12-31', '2024-03-05', 8),
(11, 1800.00, 'Diclofenac 50mg', 900, '2026-02-28', '2024-03-10', 9),
(12, 6000.00, 'Levothyroxine 100mcg', 350, '2026-05-31', '2024-03-15', 8);

-- ============================================================================
-- 13. SelledDrugs (Depends on Drugs, Employee as Pharmacist, Patients)
-- ============================================================================
INSERT INTO SelledDrugs (selledDrugID, startDate, endDate, unitPerDay, quantity, selledDate, Drug_ID, pharmatiest_ID, patient_ID) VALUES
(1, '2024-01-16', '2024-01-23', '3 times', 21, '2024-01-16', 1, 8, 1),
(2, '2024-02-06', '2024-02-13', '2 times', 14, '2024-02-06', 2, 8, 3),
(3, '2024-02-11', '2024-03-11', '1 time', 30, '2024-02-11', 3, 9, 4),
(4, '2024-03-02', '2024-03-16', '2 times', 28, '2024-03-02', 5, 9, 6),
(5, '2024-03-06', '2024-03-13', '3 times', 21, '2024-03-06', 1, 8, 7),
(6, '2024-03-11', '2024-03-18', '2 times', 14, '2024-03-11', 6, 9, 8),
(7, '2024-03-16', '2024-04-16', '1 time', 30, '2024-03-16', 7, 8, 9),
(8, '2024-01-20', '2024-02-20', '2 times', 60, '2024-01-20', 4, 9, 1),
(9, '2024-02-15', '2024-03-15', '1 time', 30, '2024-02-15', 8, 8, 5),
(10, '2024-03-10', '2024-03-24', '2 times', 28, '2024-03-10', 11, 9, 8);

-- ============================================================================
-- 14. Diseases (Depends on Employee, Patients)
-- ============================================================================
INSERT INTO Diseases (diseaseId, disease, note, diseaseDate, employee_id, patient_id) VALUES
(1, 'Hypertension', 'Stage 2 hypertension, requires medication and lifestyle changes', '2024-01-15 11:00:00', 2, 1),
(2, 'Type 2 Diabetes', 'HbA1c at 7.5%, diet and medication prescribed', '2024-02-10 13:30:00', 3, 4),
(3, 'Upper Respiratory Infection', 'Viral infection, antibiotics prescribed as precaution', '2024-02-05 15:45:00', 3, 3),
(4, 'Pregnancy - 32 weeks', 'Normal pregnancy progression, regular checkups required', '2024-03-01 14:30:00', 4, 6),
(5, 'Gastritis', 'Chronic gastritis, prescribed PPI medication', '2024-02-15 10:20:00', 2, 5),
(6, 'Acute Bronchitis', 'Cough and fever, prescribed antibiotics and rest', '2024-03-06 09:15:00', 3, 7),
(7, 'Osteoarthritis', 'Knee joint pain, prescribed NSAIDs and physiotherapy', '2024-03-10 16:00:00', 2, 8),
(8, 'Asthma', 'Mild intermittent asthma, inhaler prescribed', '2024-03-15 11:30:00', 4, 9),
(9, 'Hyperlipidemia', 'High cholesterol levels, statin therapy initiated', '2024-01-20 14:45:00', 2, 1),
(10, 'Urinary Tract Infection', 'E.coli infection, antibiotics prescribed', '2024-03-02 12:00:00', 3, 6);

-- ============================================================================
-- 15. Messages (Depends on Employee, Patients)
-- ============================================================================
INSERT INTO Messages (messageId, messageBody, subject, messageStatus, messageDate, from_employee_id, fto_employee_id, patient_id) VALUES
-- Employee to Employee Messages
(1, 'Please review the lab results for patient in Room 101', 'Lab Results Review', 1, '2024-01-16', 13, 2, NULL),
(2, 'Patient medication needs to be adjusted based on latest vitals', 'Medication Adjustment', 1, '2024-02-06', 2, 8, NULL),
(3, 'Schedule X-ray for patient in Room 103 for tomorrow morning', 'X-ray Scheduling', 0, '2024-02-08', 3, 14, NULL),
(4, 'Patient discharge papers ready for processing', 'Discharge Processing', 1, '2024-02-20', 5, 10, NULL),
(5, 'Need consultation regarding pediatric patient in Ward 601', 'Consultation Request', 0, '2024-03-16', 6, 4, NULL),
(6, 'Monthly inventory count scheduled for next week', 'Pharmacy Inventory', 1, '2024-03-10', 8, 9, NULL),
(7, 'New admission protocol to be implemented from next month', 'Protocol Update', 0, '2024-03-18', 1, 11, NULL),

-- Employee to Patient Messages
(8, 'Your test results are ready. Please schedule a follow-up appointment.', 'Test Results Available', 0, '2024-01-18', 2, NULL, 1),
(9, 'Reminder: Take your medication twice daily as prescribed', 'Medication Reminder', 1, '2024-02-12', 8, NULL, 4),
(10, 'Your next appointment is scheduled for March 25th at 10:00 AM', 'Appointment Reminder', 0, '2024-03-20', 11, NULL, 10),
(11, 'Your baby is doing well. Continue with prenatal vitamins.', 'Prenatal Update', 1, '2024-03-05', 4, NULL, 6),
(12, 'Lab results show improvement. Continue current treatment.', 'Lab Results', 1, '2024-03-12', 13, NULL, 8);

-- ============================================================================
-- 16. NurseServiceTimes (Depends on ShiftTimes, Employee as Nurse)
-- ============================================================================
INSERT INTO NursesServiceTimes (nurseServiceTimeID, serviceDate, department, shiftTime_id, nurse_id) VALUES
-- Nurse 5 (Jennifer Davis) Schedule
(1, '2024-03-18', 'ICU', 1, 5),
(2, '2024-03-19', 'ICU', 1, 5),
(3, '2024-03-20', 'ICU', 1, 5),
(4, '2024-03-21', 'ICU', 2, 5),
(5, '2024-03-22', 'ICU', 2, 5),

-- Nurse 6 (Amanda Wilson) Schedule
(6, '2024-03-18', 'General Ward', 2, 6),
(7, '2024-03-19', 'General Ward', 2, 6),
(8, '2024-03-20', 'General Ward', 3, 6),
(9, '2024-03-21', 'General Ward', 3, 6),
(10, '2024-03-22', 'General Ward', 1, 6),

-- Nurse 7 (Lisa Taylor) Schedule
(11, '2024-03-18', 'Maternity Ward', 4, 7),
(12, '2024-03-19', 'Maternity Ward', 4, 7),
(13, '2024-03-20', 'Pediatric Ward', 4, 7),
(14, '2024-03-21', 'Pediatric Ward', 4, 7),
(15, '2024-03-22', 'Maternity Ward', 5, 7),

-- Night Shift Coverage
(16, '2024-03-18', 'Emergency Room', 3, 5),
(17, '2024-03-23', 'ICU', 3, 6),
(18, '2024-03-24', 'General Ward', 3, 7),

-- Weekend Coverage
(19, '2024-03-23', 'Maternity Ward', 1, 5),
(20, '2024-03-24', 'Pediatric Ward', 2, 6);

-- ============================================================================
-- Data Insertion Complete
-- ============================================================================

-- Verify data insertion
SELECT 'Categories' AS TableName, COUNT(*) AS RecordCount FROM Categories
UNION ALL
SELECT 'BloodGroups', COUNT(*) FROM BloodGroups
UNION ALL
SELECT 'NextOfKin', COUNT(*) FROM NextOfKin
UNION ALL
SELECT 'ShiftTimes', COUNT(*) FROM ShiftTimes
UNION ALL
SELECT 'RoomTypes', COUNT(*) FROM RoomTypes
UNION ALL
SELECT 'Employee', COUNT(*) FROM Employee
UNION ALL
SELECT 'Qualifications', COUNT(*) FROM Qualifications
UNION ALL
SELECT 'WorkExperiences', COUNT(*) FROM WorkExperinces
UNION ALL
SELECT 'Patients', COUNT(*) FROM Patients
UNION ALL
SELECT 'Rooms', COUNT(*) FROM Rooms
UNION ALL
SELECT 'BookBeds', COUNT(*) FROM BookBeds
UNION ALL
SELECT 'Drugs', COUNT(*) FROM Drugs
UNION ALL
SELECT 'SelledDrugs', COUNT(*) FROM SelledDrugs
UNION ALL
SELECT 'Diseases', COUNT(*) FROM Diseases
UNION ALL
SELECT 'Messages', COUNT(*) FROM Messages
UNION ALL
SELECT 'NurseServiceTimes', COUNT(*) FROM NursesServiceTimes;

-- ============================================================================
-- Summary Statistics
-- ============================================================================
SELECT '========================================' AS '';
SELECT 'SAMPLE DATA INSERTION SUMMARY' AS '';
SELECT '========================================' AS '';
SELECT CONCAT('Total Employees: ', COUNT(*), ' (Admin: ',
    SUM(CASE WHEN type = 'Admin' THEN 1 ELSE 0 END), ', Doctors: ',
    SUM(CASE WHEN type = 'Doctor' THEN 1 ELSE 0 END), ', Nurses: ',
    SUM(CASE WHEN type = 'Nurse' THEN 1 ELSE 0 END), ', Pharmacists: ',
    SUM(CASE WHEN type = 'pharmacist' THEN 1 ELSE 0 END), ')')
FROM Employee;

SELECT CONCAT('Total Patients: ', COUNT(*)) FROM Patients;
SELECT CONCAT('Total Rooms: ', COUNT(*), ' (Available Beds: ', SUM(numberOfAvailableBeds), ')') FROM Rooms;
SELECT CONCAT('Total Active Bed Bookings: ', COUNT(*)) FROM BookBeds WHERE status = 1;
SELECT CONCAT('Total Drugs in Inventory: ', COUNT(*), ' (Total Stock: ', SUM(quantity), ' units)') FROM Drugs;
SELECT CONCAT('Total Drug Sales: ', COUNT(*)) FROM SelledDrugs;
SELECT CONCAT('Total Disease Records: ', COUNT(*)) FROM Diseases;
SELECT CONCAT('Total Messages: ', COUNT(*)) FROM Messages;
SELECT '========================================' AS '';

-- ============================================================================
-- End of Script
-- ============================================================================
