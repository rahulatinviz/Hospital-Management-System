-- Simple sample data that matches the actual schema
USE hospital_v2_db;

-- Clear existing data
SET FOREIGN_KEY_CHECKS = 0;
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
SET FOREIGN_KEY_CHECKS = 1;

-- Categories
INSERT INTO category (id, category_name, created_date, last_modified_date, deleted) VALUES
(1, 'Admin', NOW(), NOW(), 0),
(2, 'Doctor', NOW(), NOW(), 0),
(3, 'Nurse', NOW(), NOW(), 0),
(4, 'Pharmacist', NOW(), NOW(), 0),
(5, 'Receptionist', NOW(), NOW(), 0);

-- Blood Groups
INSERT INTO blood_group (id, blood_group_name, created_date, last_modified_date, deleted) VALUES
(1, 'A+', NOW(), NOW(), 0),
(2, 'O+', NOW(), NOW(), 0),
(3, 'B+', NOW(), NOW(), 0);

-- Shift Times
INSERT INTO shift_time (id, shift_name, start_time, end_time, created_date, last_modified_date, deleted) VALUES
(1, 'Morning', '08:00:00', '16:00:00', NOW(), NOW(), 0),
(2, 'Evening', '16:00:00', '00:00:00', NOW(), NOW(), 0);

-- Room Types
INSERT INTO room_type (id, type_of_room, room_cost, created_date, last_modified_date, deleted) VALUES
(1, 'General Ward', 500.00, NOW(), NOW(), 0),
(2, 'Private Room', 2000.00, NOW(), NOW(), 0);

-- Rooms
INSERT INTO room (id, room_number, number_of_beds, number_of_available_beds, room_type_id, created_date, last_modified_date, deleted) VALUES
(1, 101, 4, 4, 1, NOW(), NOW(), 0),
(2, 201, 1, 1, 2, NOW(), NOW(), 0);

-- Employees (password123)
-- BCrypt hash generated with strength 12: $2a$12$5x6s6MkwFaeKPMb2v8rNtOA4gnDrjLaJQCb7WtNd8KPel5EyY21Em
INSERT INTO employee (id, first_name, father_name, family_name, username, email, password, address, gender, phone, join_date, date_of_birth, category_id, created_date, last_modified_date, deleted) VALUES
(1, 'Admin', 'User', 'System', 'admin', 'admin@hospital.com', '$2a$12$5x6s6MkwFaeKPMb2v8rNtOA4gnDrjLaJQCb7WtNd8KPel5EyY21Em', '123 Admin St', 'Male', '+1234567890', NOW(), '1980-01-01', 1, NOW(), NOW(), 0),
(2, 'Sarah', 'William', 'Doctor', 'dr.sarah', 'sarah@hospital.com', '$2a$12$5x6s6MkwFaeKPMb2v8rNtOA4gnDrjLaJQCb7WtNd8KPel5EyY21Em', '456 Doctor St', 'Female', '+1234567891', NOW(), '1985-05-15', 2, NOW(), NOW(), 0),
(3, 'Emily', 'David', 'Nurse', 'nurse.emily', 'emily@hospital.com', '$2a$12$5x6s6MkwFaeKPMb2v8rNtOA4gnDrjLaJQCb7WtNd8KPel5EyY21Em', '789 Nurse Ave', 'Female', '+1234567892', NOW(), '1990-03-20', 3, NOW(), NOW(), 0),
(4, 'Robert', 'Charles', 'Pharmacist', 'pharm.robert', 'robert@hospital.com', '$2a$12$5x6s6MkwFaeKPMb2v8rNtOA4gnDrjLaJQCb7WtNd8KPel5EyY21Em', '321 Pharm Rd', 'Male', '+1234567893', NOW(), '1988-07-10', 4, NOW(), NOW(), 0),
(5, 'Lisa', 'Mark', 'Receptionist', 'recep.lisa', 'lisa@hospital.com', '$2a$12$5x6s6MkwFaeKPMb2v8rNtOA4gnDrjLaJQCb7WtNd8KPel5EyY21Em', '654 Front Desk Ln', 'Female', '+1234567894', NOW(), '1992-11-25', 5, NOW(), NOW(), 0);

-- Doctors
INSERT INTO doctor (employee_id) VALUES (2);

-- Nurses
INSERT INTO nurse (employee_id) VALUES (3);

-- Pharmacists
INSERT INTO pharmacist (employee_id) VALUES (4);

-- Receptionists
INSERT INTO receptionist (employee_id) VALUES (5);

-- Next of Kin
INSERT INTO next_of_kin (id, full_name, relationship, phone, address, created_date, last_modified_date, deleted) VALUES
(1, 'John Thompson', 'Father', '+1555123456', '111 Family St', NOW(), NOW(), 0),
(2, 'Mary Anderson', 'Mother', '+1555123457', '222 Relative Ave', NOW(), NOW(), 0);

-- Patients
INSERT INTO patient (id, name, father_name, family_name, email, address, gender, phone, date_of_birth, joining_date, blood_group_id, next_of_kin_id, created_date, last_modified_date, deleted) VALUES
(1, 'David', 'Richard', 'Thompson', 'david@email.com', '111 Patient St', 'Male', '+1555234567', '1975-04-15', NOW(), 1, 1, NOW(), NOW(), 0),
(2, 'Jennifer', 'Steven', 'Anderson', 'jennifer@email.com', '222 Patient Ave', 'Female', '+1555234568', '1990-08-22', NOW(), 2, 2, NOW(), NOW(), 0);

-- Drugs
INSERT INTO drug (id, name, cost, quantity, start_date, expiry_date, employee_id, created_date, last_modified_date, deleted) VALUES
(1, 'Paracetamol 500mg', 5.00, 1000, '2024-01-01', '2026-01-01', 4, NOW(), NOW(), 0),
(2, 'Amoxicillin 250mg', 15.00, 500, '2024-02-01', '2025-12-01', 4, NOW(), NOW(), 0);

-- Diseases (using employee_id not doctor_id)
INSERT INTO disease (id, patient_id, employee_id, disease_name, note, disease_date, created_date, last_modified_date, deleted) VALUES
(1, 1, 2, 'Hypertension', 'High blood pressure requiring medication', '2024-01-15', NOW(), NOW(), 0),
(2, 2, 2, 'Common Cold', 'Viral infection with mild symptoms', '2024-09-20', NOW(), NOW(), 0);

-- ✅ Data loaded successfully!
-- 
-- Login Credentials (password: password123):
-- Admin: admin / admin@hospital.com
-- Doctor: dr.sarah / sarah@hospital.com
-- Nurse: nurse.emily / emily@hospital.com  
-- Pharmacist: pharm.robert / robert@hospital.com
-- Receptionist: recep.lisa / lisa@hospital.com
