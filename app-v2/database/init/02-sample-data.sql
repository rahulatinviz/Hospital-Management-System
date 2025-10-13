-- ========================================
-- Hospital Management System - Sample Data
-- ========================================
-- This script inserts sample data for testing the hospital management system end-to-end
-- Run this after the application has created the schema (Hibernate auto-creates tables)

USE hospital_v2_db;

-- ========================================
-- CLEAR EXISTING SAMPLE DATA (if any)
-- ========================================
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

-- ========================================
-- 1. CATEGORIES (Employee Roles)
-- ========================================
INSERT INTO category (id, category_name, created_date, last_modified_date, deleted) VALUES
(1, 'Admin', NOW(), NOW(), FALSE),
(2, 'Doctor', NOW(), NOW(), FALSE),
(3, 'Nurse', NOW(), NOW(), FALSE),
(4, 'Pharmacist', NOW(), NOW(), FALSE),
(5, 'Receptionist', NOW(), NOW(), FALSE),
(6, 'Accountant', NOW(), NOW(), FALSE),
(7, 'Lab Technician', NOW(), NOW(), FALSE),
(8, 'X-ray Technician', NOW(), NOW(), FALSE);

-- ========================================
-- 2. BLOOD GROUPS
-- ========================================
INSERT INTO blood_group (id, blood_group_name, created_date, last_modified_date, deleted) VALUES
(1, 'A+', NOW(), NOW(), FALSE),
(2, 'A-', NOW(), NOW(), FALSE),
(3, 'B+', NOW(), NOW(), FALSE),
(4, 'B-', NOW(), NOW(), FALSE),
(5, 'AB+', NOW(), NOW(), FALSE),
(6, 'AB-', NOW(), NOW(), FALSE),
(7, 'O+', NOW(), NOW(), FALSE),
(8, 'O-', NOW(), NOW(), FALSE);

-- ========================================
-- 3. SHIFT TIMES
-- ========================================
INSERT INTO shift_time (id, shift_name, start_time, end_time, created_date, last_modified_date, deleted) VALUES
(1, 'Morning Shift', '06:00:00', '14:00:00', NOW(), NOW(), FALSE),
(2, 'Afternoon Shift', '14:00:00', '22:00:00', NOW(), NOW(), FALSE),
(3, 'Night Shift', '22:00:00', '06:00:00', NOW(), NOW(), FALSE);

-- ========================================
-- 4. ROOM TYPES
-- ========================================
INSERT INTO room_type (id, type_of_room, room_cost, created_date, last_modified_date, deleted) VALUES
(1, 'General Ward', 500.00, NOW(), NOW(), FALSE),
(2, 'Semi-Private Room', 1500.00, NOW(), NOW(), FALSE),
(3, 'Private Room', 3000.00, NOW(), NOW(), FALSE),
(4, 'ICU', 5000.00, NOW(), NOW(), FALSE),
(5, 'Emergency Room', 2000.00, NOW(), NOW(), FALSE);

-- ========================================
-- 5. ROOMS
-- ========================================
INSERT INTO room (id, room_number, number_of_beds, number_of_available_beds, room_type_id, created_date, last_modified_date, deleted) VALUES
(1, 101, 4, 4, 1, NOW(), NOW(), FALSE),
(2, 102, 4, 4, 1, NOW(), NOW(), FALSE),
(3, 103, 4, 4, 1, NOW(), NOW(), FALSE),
(4, 201, 2, 2, 2, NOW(), NOW(), FALSE),
(5, 202, 2, 2, 2, NOW(), NOW(), FALSE),
(6, 301, 1, 0, 3, NOW(), NOW(), FALSE),
(7, 302, 1, 1, 3, NOW(), NOW(), FALSE),
(8, 401, 1, 1, 4, NOW(), NOW(), FALSE),
(9, 402, 1, 1, 4, NOW(), NOW(), FALSE),
(10, 999, 2, 2, 5, NOW(), NOW(), FALSE);

-- ========================================
-- 6. EMPLOYEES
-- Password for all employees: "password123" (BCrypt encoded)
-- ========================================

-- Admin Employee
INSERT INTO employee (id, first_name, father_name, family_name, username, email, password, address, gender, phone, join_date, date_of_birth, category_id, created_date, last_modified_date, deleted) VALUES
(1, 'John', 'Robert', 'Admin', 'admin', 'admin@hospital.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5lW7BcqUJpzDC', '123 Admin Street, City', 'Male', '+11234567890', NOW(), '1985-01-15', 1, NOW(), NOW(), FALSE);

-- Doctor Employees
INSERT INTO employee (id, first_name, father_name, family_name, username, email, password, address, gender, phone, join_date, date_of_birth, category_id, created_date, last_modified_date, deleted) VALUES
(2, 'Sarah', 'William', 'Johnson', 'dr.sarah', 'sarah.johnson@hospital.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5lW7BcqUJpzDC', '456 Oak Avenue, City', 'Female', '+11234567891', NOW(), '1980-05-20', 2, NOW(), NOW(), FALSE),
(3, 'Michael', 'James', 'Smith', 'dr.michael', 'michael.smith@hospital.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5lW7BcqUJpzDC', '789 Pine Road, City', 'Male', '+11234567892', NOW(), '1978-08-10', 2, NOW(), NOW(), FALSE);

-- Nurse Employees
INSERT INTO employee (id, first_name, father_name, family_name, username, email, password, address, gender, phone, join_date, date_of_birth, category_id, created_date, last_modified_date, deleted) VALUES
(4, 'Emily', 'David', 'Brown', 'nurse.emily', 'emily.brown@hospital.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5lW7BcqUJpzDC', '321 Maple Street, City', 'Female', '+11234567893', NOW(), '1990-03-25', 3, NOW(), NOW(), FALSE),
(5, 'Jessica', 'Thomas', 'Williams', 'nurse.jessica', 'jessica.williams@hospital.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5lW7BcqUJpzDC', '654 Elm Avenue, City', 'Female', '+11234567894', NOW(), '1992-07-12', 3, NOW(), NOW(), FALSE);

-- Pharmacist Employee
INSERT INTO employee (id, first_name, father_name, family_name, username, email, password, address, gender, phone, join_date, date_of_birth, category_id, created_date, last_modified_date, deleted) VALUES
(6, 'Robert', 'Charles', 'Davis', 'pharm.robert', 'robert.davis@hospital.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5lW7BcqUJpzDC', '987 Cedar Lane, City', 'Male', '+11234567895', NOW(), '1988-11-05', 4, NOW(), NOW(), FALSE);

-- Receptionist Employee
INSERT INTO employee (id, first_name, father_name, family_name, username, email, password, address, gender, phone, join_date, date_of_birth, category_id, created_date, last_modified_date, deleted) VALUES
(7, 'Lisa', 'Mark', 'Wilson', 'recep.lisa', 'lisa.wilson@hospital.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5lW7BcqUJpzDC', '147 Birch Street, City', 'Female', '+11234567896', NOW(), '1995-02-18', 5, NOW(), NOW(), FALSE);

-- Accountant Employee
INSERT INTO employee (id, first_name, father_name, family_name, username, email, password, address, gender, phone, join_date, date_of_birth, category_id, created_date, last_modified_date, deleted) VALUES
(8, 'Daniel', 'Andrew', 'Martinez', 'acc.daniel', 'daniel.martinez@hospital.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5lW7BcqUJpzDC', '258 Spruce Road, City', 'Male', '+11234567897', NOW(), '1987-09-30', 6, NOW(), NOW(), FALSE);

-- Lab Technician Employee
INSERT INTO employee (id, first_name, father_name, family_name, username, email, password, address, gender, phone, join_date, date_of_birth, category_id, created_date, last_modified_date, deleted) VALUES
(9, 'Amanda', 'Paul', 'Garcia', 'lab.amanda', 'amanda.garcia@hospital.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5lW7BcqUJpzDC', '369 Willow Avenue, City', 'Female', '+11234567898', NOW(), '1991-12-08', 7, NOW(), NOW(), FALSE);

-- X-ray Technician Employee
INSERT INTO employee (id, first_name, father_name, family_name, username, email, password, address, gender, phone, join_date, date_of_birth, category_id, created_date, last_modified_date, deleted) VALUES
(10, 'Christopher', 'Kevin', 'Rodriguez', 'xray.chris', 'chris.rodriguez@hospital.com', '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5lW7BcqUJpzDC', '741 Ash Street, City', 'Male', '+11234567899', NOW(), '1989-06-22', 8, NOW(), NOW(), FALSE);

-- ========================================
-- 7. DOCTOR SPECIFIC DATA
-- ========================================
INSERT INTO doctor (employee_id) VALUES (2), (3);

-- ========================================
-- 8. NURSE SPECIFIC DATA
-- ========================================
INSERT INTO nurse (employee_id) VALUES (4), (5);

-- Nurse Service Times
INSERT INTO nurse_service_time (id, nurse_id, shift_time_id, service_date, department, created_date, last_modified_date, deleted) VALUES
(1, 4, 1, '2024-10-13', 'General Ward', NOW(), NOW(), FALSE),
(2, 5, 2, '2024-10-13', 'ICU', NOW(), NOW(), FALSE);

-- ========================================
-- 9. PHARMACIST SPECIFIC DATA
-- ========================================
INSERT INTO pharmacist (employee_id) VALUES (6);

-- ========================================
-- 10. RECEPTIONIST SPECIFIC DATA
-- ========================================
INSERT INTO receptionist (employee_id) VALUES (7);

-- ========================================
-- 11. ACCOUNTANT SPECIFIC DATA
-- ========================================
INSERT INTO accountant (employee_id) VALUES (8);

-- ========================================
-- 12. LAB TECHNICIAN SPECIFIC DATA
-- ========================================
INSERT INTO lab_technician (employee_id) VALUES (9);

-- ========================================
-- 13. X-RAY TECHNICIAN SPECIFIC DATA
-- ========================================
INSERT INTO xray_technician (employee_id) VALUES (10);

-- ========================================
-- 14. QUALIFICATIONS
-- ========================================
INSERT INTO qualification (id, employee_id, qualification_name, degree, institute_name, qualification_date, created_date, last_modified_date, deleted) VALUES
(1, 2, 'Bachelor of Medicine', 'MBBS', 'Harvard Medical School', '2005-06-15', NOW(), NOW(), FALSE),
(2, 2, 'Doctor of Medicine - Cardiology', 'MD Cardiology', 'Johns Hopkins University', '2008-06-15', NOW(), NOW(), FALSE),
(3, 3, 'Bachelor of Medicine', 'MBBS', 'Stanford University', '2003-06-15', NOW(), NOW(), FALSE),
(4, 3, 'Doctor of Medicine - Pediatrics', 'MD Pediatrics', 'Yale University', '2006-06-15', NOW(), NOW(), FALSE),
(5, 4, 'Bachelor of Science in Nursing', 'BSc Nursing', 'University of California', '2012-05-20', NOW(), NOW(), FALSE),
(6, 5, 'Bachelor of Science in Nursing', 'BSc Nursing', 'Boston University', '2014-05-20', NOW(), NOW(), FALSE),
(7, 6, 'Doctor of Pharmacy', 'PharmD', 'University of Michigan', '2010-06-10', NOW(), NOW(), FALSE);

-- ========================================
-- 15. WORK EXPERIENCE
-- ========================================
INSERT INTO work_experience (id, employee_id, organization_name, position, start_date, end_date, created_date, last_modified_date, deleted) VALUES
(1, 2, 'City General Hospital', 'Cardiologist', '2008-06-01', '2015-05-31', NOW(), NOW(), FALSE),
(2, 3, 'Children Medical Center', 'Pediatrician', '2006-07-01', '2014-12-31', NOW(), NOW(), FALSE),
(3, 6, 'MedPlus Pharmacy', 'Senior Pharmacist', '2010-08-01', '2018-09-30', NOW(), NOW(), FALSE);

-- ========================================
-- 16. NEXT OF KIN
-- ========================================
INSERT INTO next_of_kin (id, name, relationship, phone, address, created_date, last_modified_date, deleted) VALUES
(1, 'Mary Johnson', 'Spouse', '+19876543210', '100 Family Road, City', NOW(), NOW(), FALSE),
(2, 'Peter Williams', 'Father', '+19876543211', '200 Guardian Street, City', NOW(), NOW(), FALSE),
(3, 'Susan Davis', 'Mother', '+19876543212', '300 Care Avenue, City', NOW(), NOW(), FALSE),
(4, 'Tom Brown', 'Brother', '+19876543213', '400 Sibling Lane, City', NOW(), NOW(), FALSE),
(5, 'Alice Wilson', 'Sister', '+19876543214', '500 Relative Road, City', NOW(), NOW(), FALSE);

-- ========================================
-- 17. PATIENTS
-- ========================================
INSERT INTO patient (id, name, father_name, family_name, email, address, gender, phone, date_of_birth, joining_date, blood_group_id, next_of_kin_id, created_date, last_modified_date, deleted) VALUES
(1, 'David', 'Richard', 'Thompson', 'david.thompson@email.com', '111 Patient Street, City', 'Male', '+15551234567', '1975-04-15', NOW(), 1, 1, NOW(), NOW(), FALSE),
(2, 'Jennifer', 'Steven', 'Anderson', 'jennifer.anderson@email.com', '222 Health Avenue, City', 'Female', '+15551234568', '1990-08-22', NOW(), 3, 2, NOW(), NOW(), FALSE),
(3, 'James', 'Edward', 'Taylor', 'james.taylor@email.com', '333 Medical Road, City', 'Male', '+15551234569', '1968-12-05', NOW(), 7, 3, NOW(), NOW(), FALSE),
(4, 'Patricia', 'George', 'Moore', 'patricia.moore@email.com', '444 Care Lane, City', 'Female', '+15551234570', '1982-03-18', NOW(), 2, 4, NOW(), NOW(), FALSE),
(5, 'Robert', 'Frank', 'Jackson', 'robert.jackson@email.com', '555 Wellness Street, City', 'Male', '+15551234571', '1995-07-30', NOW(), 5, 5, NOW(), NOW(), FALSE);

-- ========================================
-- 18. DISEASES
-- ========================================
INSERT INTO disease (id, patient_id, doctor_id, disease_name, description, diagnosed_date, status, created_date, last_modified_date, deleted) VALUES
(1, 1, 2, 'Hypertension', 'High blood pressure requiring medication', '2024-01-15', 'Under Treatment', NOW(), NOW(), FALSE),
(2, 2, 3, 'Common Cold', 'Viral infection with mild symptoms', '2024-09-20', 'Recovered', NOW(), NOW(), FALSE),
(3, 3, 2, 'Coronary Artery Disease', 'Blockage in heart arteries', '2023-06-10', 'Under Treatment', NOW(), NOW(), FALSE),
(4, 4, 3, 'Type 2 Diabetes', 'Elevated blood sugar levels', '2022-03-05', 'Under Treatment', NOW(), NOW(), FALSE),
(5, 5, 2, 'Asthma', 'Respiratory condition requiring inhaler', '2024-08-12', 'Under Treatment', NOW(), NOW(), FALSE);

-- ========================================
-- 19. DRUGS (Pharmacy Inventory)
-- ========================================
INSERT INTO drug (id, name, cost, quantity, start_date, expiry_date, employee_id, created_date, last_modified_date, deleted) VALUES
(1, 'Paracetamol 500mg', 5.00, 1000, '2024-01-01', '2026-01-01', 6, NOW(), NOW(), FALSE),
(2, 'Amoxicillin 250mg', 15.00, 500, '2024-02-01', '2025-12-01', 6, NOW(), NOW(), FALSE),
(3, 'Lisinopril 10mg', 20.00, 300, '2024-01-15', '2026-06-15', 6, NOW(), NOW(), FALSE),
(4, 'Metformin 500mg', 12.00, 800, '2024-03-01', '2027-03-01', 6, NOW(), NOW(), FALSE),
(5, 'Salbutamol Inhaler', 25.00, 150, '2024-04-01', '2025-10-01', 6, NOW(), NOW(), FALSE),
(6, 'Aspirin 100mg', 8.00, 600, '2024-01-10', '2026-05-10', 6, NOW(), NOW(), FALSE),
(7, 'Ibuprofen 400mg', 10.00, 750, '2024-02-15', '2026-08-15', 6, NOW(), NOW(), FALSE),
(8, 'Atorvastatin 20mg', 30.00, 400, '2024-03-20', '2027-01-20', 6, NOW(), NOW(), FALSE),
(9, 'Omeprazole 20mg', 18.00, 550, '2024-04-05', '2026-11-05', 6, NOW(), NOW(), FALSE),
(10, 'Amlodipine 5mg', 22.00, 350, '2024-05-10', '2027-02-10', 6, NOW(), NOW(), FALSE);

-- ========================================
-- 20. SOLD DRUGS
-- ========================================
INSERT INTO selled_drug (id, drug_id, patient_id, pharmacist_id, quantity_sold, total_cost, sale_date, created_date, last_modified_date, deleted) VALUES
(1, 1, 1, 6, 20, 100.00, '2024-09-15', NOW(), NOW(), FALSE),
(2, 3, 1, 6, 30, 600.00, '2024-09-15', NOW(), NOW(), FALSE),
(3, 2, 2, 6, 15, 225.00, '2024-09-20', NOW(), NOW(), FALSE),
(4, 4, 4, 6, 60, 720.00, '2024-09-22', NOW(), NOW(), FALSE),
(5, 5, 5, 6, 2, 50.00, '2024-09-25', NOW(), NOW(), FALSE),
(6, 6, 3, 6, 30, 240.00, '2024-09-28', NOW(), NOW(), FALSE),
(7, 7, 2, 6, 10, 100.00, '2024-10-01', NOW(), NOW(), FALSE);

-- ========================================
-- 21. BED BOOKINGS
-- ========================================
INSERT INTO book_bed (id, patient_id, room_id, admission_date, discharge_date, status, total_cost, created_date, last_modified_date, deleted) VALUES
(1, 1, 8, '2024-09-01', '2024-09-10', 'Discharged', 45000.00, NOW(), NOW(), FALSE),
(2, 3, 6, '2024-09-15', NULL, 'Admitted', 0.00, NOW(), NOW(), FALSE),
(3, 4, 4, '2024-10-01', '2024-10-05', 'Discharged', 7500.00, NOW(), NOW(), FALSE);

-- Room 301 (id=6) has 0 available beds (occupied by James Taylor)

-- ========================================
-- 22. MESSAGES
-- ========================================
INSERT INTO message (id, sender_id, receiver_id, subject, message_body, sent_date, is_read, created_date, last_modified_date, deleted) VALUES
(1, 1, 2, 'Staff Meeting', 'Please attend the staff meeting tomorrow at 10 AM in the conference room.', NOW(), FALSE, NOW(), NOW(), FALSE),
(2, 2, 3, 'Patient Case Discussion', 'Can we discuss the treatment plan for patient #3?', NOW(), TRUE, NOW(), NOW(), FALSE),
(3, 7, 4, 'Schedule Update', 'Your shift has been updated. Please check the schedule board.', NOW(), FALSE, NOW(), NOW(), FALSE),
(4, 6, 1, 'Inventory Alert', 'Some medications are running low. Please review the inventory report.', NOW(), TRUE, NOW(), NOW(), FALSE);

-- ========================================
-- SAMPLE DATA SUMMARY
-- ========================================
-- Categories: 8 roles
-- Blood Groups: 8 types (A+, A-, B+, B-, AB+, AB-, O+, O-)
-- Shift Times: 3 shifts
-- Room Types: 5 types
-- Rooms: 10 rooms
-- Employees: 10 (1 Admin, 2 Doctors, 2 Nurses, 1 Pharmacist, 1 Receptionist, 1 Accountant, 1 Lab Tech, 1 X-ray Tech)
-- Patients: 5
-- Diseases: 5
-- Drugs: 10
-- Sold Drugs: 7 transactions
-- Bed Bookings: 3 (1 active, 2 discharged)
-- Messages: 4

-- ========================================
-- LOGIN CREDENTIALS FOR TESTING
-- ========================================
-- All passwords: password123
--
-- Admin:
--   Username: admin
--   Email: admin@hospital.com
--
-- Doctors:
--   Username: dr.sarah / Email: sarah.johnson@hospital.com
--   Username: dr.michael / Email: michael.smith@hospital.com
--
-- Nurses:
--   Username: nurse.emily / Email: emily.brown@hospital.com
--   Username: nurse.jessica / Email: jessica.williams@hospital.com
--
-- Pharmacist:
--   Username: pharm.robert / Email: robert.davis@hospital.com
--
-- Receptionist:
--   Username: recep.lisa / Email: lisa.wilson@hospital.com
--
-- Accountant:
--   Username: acc.daniel / Email: daniel.martinez@hospital.com
--
-- Lab Technician:
--   Username: lab.amanda / Email: amanda.garcia@hospital.com
--
-- X-ray Technician:
--   Username: xray.chris / Email: chris.rodriguez@hospital.com
-- ========================================
