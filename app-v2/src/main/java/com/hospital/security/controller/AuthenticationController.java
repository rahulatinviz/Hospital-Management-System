package com.hospital.security.controller;

import com.hospital.module.employee.entity.Employee;
import com.hospital.security.dto.LoginRequest;
import com.hospital.security.dto.LoginResponse;
import com.hospital.security.dto.LogoutRequest;
import com.hospital.security.dto.MessageResponse;
import com.hospital.security.dto.RefreshTokenRequest;
import com.hospital.security.dto.RefreshTokenResponse;
import com.hospital.security.entity.RefreshToken;
import com.hospital.security.enums.EmployeeRole;
import com.hospital.security.exception.InvalidCredentialsException;
import com.hospital.security.jwt.JwtTokenProvider;
import com.hospital.security.service.CustomUserDetailsService;
import com.hospital.security.service.RefreshTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Authentication Controller
 * Handles login, token refresh, and logout operations
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Authentication and authorization endpoints")
@Slf4j
public class AuthenticationController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final CustomUserDetailsService userDetailsService;

    public AuthenticationController(
            AuthenticationManager authenticationManager,
            JwtTokenProvider jwtTokenProvider,
            RefreshTokenService refreshTokenService,
            CustomUserDetailsService userDetailsService) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.userDetailsService = userDetailsService;
    }

    /**
     * Login endpoint - authenticate user and return JWT tokens
     */
    @PostMapping("/login")
    @Operation(summary = "User login", description = "Authenticate user with username/email and password, returns JWT tokens")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Login successful",
            content = @Content(schema = @Schema(implementation = LoginResponse.class))),
        @ApiResponse(responseCode = "401", description = "Invalid credentials",
            content = @Content(schema = @Schema(implementation = MessageResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = MessageResponse.class)))
    })
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        log.info("Login attempt for user: {}", loginRequest.getUsername());

        try {
            // Authenticate user
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    loginRequest.getUsername(),
                    loginRequest.getPassword()
                )
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);

            // Get user details
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            String username = userDetails.getUsername();

            // Get employee entity for additional info
            Employee employee = userDetailsService.getEmployeeByUsernameOrEmail(username);

            // Extract roles
            List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

            // Generate JWT access token
            String accessToken = jwtTokenProvider.generateAccessToken(username, roles);

            // Create refresh token
            RefreshToken refreshToken = refreshTokenService.createRefreshToken(
                employee.getId(),
                username
            );

            // Build response
            LoginResponse response = LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getAccessTokenExpirationMs())
                .username(username)
                .email(employee.getEmail())
                .fullName(employee.getFirstName() + " " + employee.getFamilyName())
                .employeeId(employee.getId())
                .roles(Set.copyOf(roles))
                .build();

            log.info("Login successful for user: {} with roles: {}", username, roles);

            return ResponseEntity.ok(response);

        } catch (BadCredentialsException e) {
            log.error("Invalid credentials for user: {}", loginRequest.getUsername());
            throw new InvalidCredentialsException("Invalid username/email or password");
        }
    }

    /**
     * Refresh token endpoint - generate new access token using refresh token
     */
    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token", description = "Generate new access token using refresh token")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Token refreshed successfully",
            content = @Content(schema = @Schema(implementation = RefreshTokenResponse.class))),
        @ApiResponse(responseCode = "401", description = "Invalid or expired refresh token",
            content = @Content(schema = @Schema(implementation = MessageResponse.class)))
    })
    public ResponseEntity<RefreshTokenResponse> refreshToken(
            @Valid @RequestBody RefreshTokenRequest refreshTokenRequest) {
        log.info("Refresh token request received");

        String requestRefreshToken = refreshTokenRequest.getRefreshToken();

        // Verify refresh token
        RefreshToken refreshToken = refreshTokenService.verifyRefreshToken(requestRefreshToken);

        // Load user details to get roles
        UserDetails userDetails = userDetailsService.loadUserById(refreshToken.getEmployeeId());

        List<String> roles = userDetails.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .collect(Collectors.toList());

        // Generate new access token
        String newAccessToken = jwtTokenProvider.generateAccessToken(
            userDetails.getUsername(),
            roles
        );

        // Optionally rotate refresh token for enhanced security
        RefreshToken newRefreshToken = refreshTokenService.rotateRefreshToken(
            refreshToken,
            userDetails.getUsername()
        );

        RefreshTokenResponse response = RefreshTokenResponse.builder()
            .accessToken(newAccessToken)
            .refreshToken(newRefreshToken.getToken())
            .tokenType("Bearer")
            .expiresIn(jwtTokenProvider.getAccessTokenExpirationMs())
            .build();

        log.info("Token refreshed successfully for employee ID: {}", refreshToken.getEmployeeId());

        return ResponseEntity.ok(response);
    }

    /**
     * Logout endpoint - invalidate refresh token
     */
    @PostMapping("/logout")
    @Operation(summary = "User logout", description = "Logout user and invalidate refresh token")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Logout successful",
            content = @Content(schema = @Schema(implementation = MessageResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = MessageResponse.class)))
    })
    public ResponseEntity<MessageResponse> logout(@Valid @RequestBody LogoutRequest logoutRequest) {
        log.info("Logout request received");

        String refreshToken = logoutRequest.getRefreshToken();

        // Delete refresh token
        refreshTokenService.deleteRefreshToken(refreshToken);

        // Clear security context
        SecurityContextHolder.clearContext();

        MessageResponse response = MessageResponse.builder()
            .message("Logout successful")
            .success(true)
            .build();

        log.info("Logout successful");

        return ResponseEntity.ok(response);
    }

    /**
     * Validate token endpoint - check if access token is valid
     */
    @PostMapping("/validate")
    @Operation(summary = "Validate token", description = "Validate if the provided JWT token is valid")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Token validation result",
            content = @Content(schema = @Schema(implementation = MessageResponse.class)))
    })
    public ResponseEntity<MessageResponse> validateToken(@RequestBody String token) {
        log.debug("Token validation request received");

        try {
            boolean isValid = jwtTokenProvider.validateToken(token);

            MessageResponse response = MessageResponse.builder()
                .message(isValid ? "Token is valid" : "Token is invalid")
                .success(isValid)
                .build();

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            MessageResponse response = MessageResponse.builder()
                .message("Token is invalid: " + e.getMessage())
                .success(false)
                .build();

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
    }
}
