package com.hospital.security.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Logout Request DTO
 * Accepts refresh token to invalidate
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Logout request to invalidate refresh token")
public class LogoutRequest {

    @NotBlank(message = "Refresh token is required")
    @Schema(description = "Refresh token to invalidate", example = "eyJhbGciOiJIUzUxMiJ9...")
    private String refreshToken;
}
