package com.hospital;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main Spring Boot application class for Hospital Management System v2
 *
 * This application follows a modular monolith architecture with distinct modules:
 * - Employee Management
 * - Patient Management
 * - Pharmacy Management
 * - Clinical Services
 * - Billing Management
 * - Messaging System
 * - Room Management
 *
 * @author Hospital Management System Team
 * @version 2.0.0
 */
@SpringBootApplication
@EnableScheduling
public class HospitalManagementApplication {

    public static void main(String[] args) {
        SpringApplication.run(HospitalManagementApplication.class, args);
    }
}
