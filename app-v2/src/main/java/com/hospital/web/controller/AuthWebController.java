package com.hospital.web.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Web controller for authentication-related pages.
 * Handles login, logout, and home page rendering using Thymeleaf templates.
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class AuthWebController {

    /**
     * Display the home/landing page.
     * If user is authenticated, redirect to appropriate dashboard.
     *
     * @return home page template
     */
    @GetMapping("/")
    public String home() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // If user is authenticated, redirect to appropriate dashboard
        if (authentication != null && authentication.isAuthenticated()
                && !authentication.getPrincipal().equals("anonymousUser")) {

            // Redirect based on user role
            if (authentication.getAuthorities().stream()
                    .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_ADMIN"))) {
                return "redirect:/admin/dashboard";
            } else if (authentication.getAuthorities().stream()
                    .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_DOCTOR"))) {
                return "redirect:/doctor/dashboard";
            } else if (authentication.getAuthorities().stream()
                    .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_NURSE"))) {
                return "redirect:/nurse/dashboard";
            } else if (authentication.getAuthorities().stream()
                    .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_PHARMACIST"))) {
                return "redirect:/pharmacy/dashboard";
            } else if (authentication.getAuthorities().stream()
                    .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_RECEPTIONIST"))) {
                return "redirect:/reception/dashboard";
            } else if (authentication.getAuthorities().stream()
                    .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_ACCOUNTANT"))) {
                return "redirect:/accountant/dashboard";
            }
        }

        return "auth/home";
    }

    /**
     * Display the login page.
     *
     * @param error  error parameter if login failed
     * @param logout logout parameter if user just logged out
     * @param model  Spring Model
     * @return login page template
     */
    @GetMapping("/login")
    public String login(
            @RequestParam(value = "error", required = false) String error,
            @RequestParam(value = "logout", required = false) String logout,
            Model model) {

        // If user is already authenticated, redirect to home
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !authentication.getPrincipal().equals("anonymousUser")) {
            return "redirect:/";
        }

        if (error != null) {
            model.addAttribute("errorMessage", "Invalid username or password.");
        }

        if (logout != null) {
            model.addAttribute("successMessage", "You have been successfully logged out.");
        }

        return "auth/login";
    }

    /**
     * Display the change password page.
     *
     * @param model Spring Model
     * @return change password template
     */
    @GetMapping("/change-password")
    public String changePassword(Model model) {
        return "auth/change-password";
    }

    /**
     * Display user profile page.
     *
     * @param model Spring Model
     * @return profile template
     */
    @GetMapping("/profile")
    public String profile(Model model) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        model.addAttribute("username", authentication.getName());
        return "common/profile";
    }
}
