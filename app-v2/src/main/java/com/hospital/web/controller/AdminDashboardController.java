package com.hospital.web.controller;

import com.hospital.module.employee.service.EmployeeManagementService;
import com.hospital.module.patient.service.PatientManagementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Web controller for admin dashboard.
 * Handles dashboard page rendering using Thymeleaf templates.
 */
@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Slf4j
public class AdminDashboardController {

    private final EmployeeManagementService employeeManagementService;
    private final PatientManagementService patientManagementService;

    /**
     * Display admin dashboard with statistics.
     *
     * @param model Spring Model
     * @return admin dashboard template
     */
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        log.debug("Displaying admin dashboard");

        try {
            // Get statistics from services
            // Note: These methods need to be added to the services
            // For now, returning placeholder values
            model.addAttribute("totalEmployees", 0);
            model.addAttribute("totalDoctors", 0);
            model.addAttribute("totalNurses", 0);
            model.addAttribute("totalPharmacists", 0);
            model.addAttribute("totalPatients", 0);
            model.addAttribute("totalRooms", 0);

            // TODO: Implement statistics methods in services
            // model.addAttribute("totalEmployees", employeeManagementService.countEmployees());
            // model.addAttribute("totalDoctors", employeeManagementService.countByCategory("Doctor"));
            // model.addAttribute("totalNurses", employeeManagementService.countByCategory("Nurse"));
            // model.addAttribute("totalPharmacists", employeeManagementService.countByCategory("Pharmacist"));
            // model.addAttribute("totalPatients", patientManagementService.countPatients());
            // model.addAttribute("totalRooms", roomService.countRooms());

        } catch (Exception e) {
            log.error("Error loading dashboard statistics", e);
            model.addAttribute("errorMessage", "Unable to load dashboard statistics");
        }

        return "admin/dashboard";
    }
}
