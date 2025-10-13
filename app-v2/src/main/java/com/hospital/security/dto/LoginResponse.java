package com.hospital.security.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/**
 * Login Response DTO
 * Returns JWT access token, refresh token, and user information
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Login response containing JWT tokens and user information")
public class LoginResponse {

    @Schema(description = "JWT access token", example = "eyJhbGciOiJIUzUxMiJ9...")
    private String accessToken;

    @Schema(description = "JWT refresh token", example = "eyJhbGciOiJIUzUxMiJ9...")
    private String refreshToken;

    @Schema(description = "Token type", example = "Bearer")
    @Builder.Default
    private String tokenType = "Bearer";

    @Schema(description = "Access token expiration time in milliseconds", example = "900000")
    private Long expiresIn;

    @Schema(description = "Username of the authenticated employee", example = "john.doe")
    private String username;

    @Schema(description = "Email of the authenticated employee", example = "john.doe@hospital.com")
    private String email;

    @Schema(description = "Full name of the authenticated employee", example = "John Doe")
    private String fullName;

    @Schema(description = "Employee ID", example = "123")
    private Long employeeId;

    @Schema(description = "Roles/authorities assigned to the employee", example = "[\"ROLE_DOCTOR\"]")
    private Set<String> roles;
}
