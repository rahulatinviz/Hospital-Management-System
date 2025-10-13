package com.hospital.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI/Swagger UI configuration for Hospital Management System API documentation.
 *
 * This configuration provides interactive API documentation accessible at /swagger-ui.html
 * and OpenAPI JSON specification at /api-docs.
 *
 * Features:
 * - Complete API endpoint documentation
 * - Request/response schema definitions
 * - Authentication configuration (JWT Bearer)
 * - Try-it-out functionality for testing endpoints
 * - Multiple server environment support
 *
 * @author Hospital Management System Team
 * @since 2.0.0
 */
@Configuration
public class OpenAPIConfig {

    @Value("${hospital.api.version:2.0.0}")
    private String apiVersion;

    @Value("${hospital.api.server.url:http://localhost:8080}")
    private String serverUrl;

    /**
     * Configures OpenAPI specification with API information, security schemes, and servers.
     *
     * @return Configured OpenAPI instance
     */
    @Bean
    public OpenAPI hospitalManagementAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Hospital Management System API")
                        .description("RESTful API for Hospital Management System - Employee, Patient, Pharmacy, Clinical, and Billing Management. " +
                                "This Spring Boot application provides comprehensive hospital operations management including:\n" +
                                "- Employee Management (Doctors, Nurses, Pharmacists, etc.)\n" +
                                "- Patient Management (Registration, Medical Records, Appointments)\n" +
                                "- Pharmacy Management (Drug Inventory, Sales)\n" +
                                "- Clinical Management (Diseases, Lab Tests, X-rays)\n" +
                                "- Room Management (Bed Booking, Occupancy)\n" +
                                "- Billing Management (Invoices, Payments)\n" +
                                "- Messaging System (Employee-to-Employee, Employee-to-Patient)")
                        .version(apiVersion)
                        .contact(new Contact()
                                .name("Hospital IT Department")
                                .email("it@hospital.com")
                                .url("https://hospital.example.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0.html")))
                .servers(List.of(
                        new Server()
                                .url(serverUrl)
                                .description("Development Server"),
                        new Server()
                                .url("https://api.hospital.example.com")
                                .description("Production Server"),
                        new Server()
                                .url("https://staging.hospital.example.com")
                                .description("Staging Server")))
                .addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"))
                .components(new io.swagger.v3.oas.models.Components()
                        .addSecuritySchemes("Bearer Authentication",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Enter JWT token obtained from /api/auth/login endpoint. " +
                                                "Format: Bearer <token>")));
    }
}
