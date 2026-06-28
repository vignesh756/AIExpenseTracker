package com.expensetracker.auth.controller;

import com.expensetracker.auth.dto.request.ChangePasswordRequest;
import com.expensetracker.auth.dto.request.ForgotPasswordRequest;
import com.expensetracker.auth.dto.request.LoginRequest;
import com.expensetracker.auth.dto.request.RegisterRequest;
import com.expensetracker.auth.dto.request.ResetPasswordRequest;
import com.expensetracker.auth.dto.response.AuthResponse;
import com.expensetracker.auth.dto.response.RegisterResponse;
import com.expensetracker.auth.exception.InvalidTokenException;
import com.expensetracker.auth.security.UserPrincipal;
import com.expensetracker.auth.service.AuthService;
import com.expensetracker.auth.service.JwtService;
import com.expensetracker.auth.service.PasswordResetService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final PasswordResetService passwordResetService;

    public AuthController(AuthService authService, JwtService jwtService,
                          PasswordResetService passwordResetService) {
        this.authService          = authService;
        this.jwtService           = jwtService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse result = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("data", result));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest request,
                                                      HttpServletResponse response) {
        AuthResponse result = authService.login(request, response);
        return ResponseEntity.ok(Map.of("data", result));
    }

    @PostMapping("/refresh")
    public ResponseEntity<Map<String, Object>> refresh(
            @CookieValue(name = "refreshToken", required = false) String rawRefreshToken,
            HttpServletResponse response) {

        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new InvalidTokenException("Refresh token not provided");
        }
        AuthResponse result = authService.refresh(rawRefreshToken, response);
        return ResponseEntity.ok(Map.of("data", result));
    }

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal UserPrincipal principal,
                                        HttpServletResponse response) {
        authService.logout(principal.getUserId(), response);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        String rawToken = passwordResetService.forgotPassword(request.email());
        // Always return 200 — never reveal whether the email exists
        String message = "If that email is registered, a reset token has been sent.";
        if (rawToken != null) {
            // In production, email rawToken to the user; for dev, return it in the response
            return ResponseEntity.ok(Map.of("message", message, "resetToken", rawToken));
        }
        return ResponseEntity.ok(Map.of("message", message));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.token(), request.newPassword());
        return ResponseEntity.ok(Map.of("message", "Password has been reset successfully. Please log in."));
    }

    @PostMapping("/change-password")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        authService.changePassword(principal.getUserId(), request.currentPassword(), request.newPassword());
        return ResponseEntity.ok(Map.of("message", "Password changed successfully. Please log in again."));
    }

    @GetMapping("/.well-known/jwks.json")
    public ResponseEntity<Map<String, Object>> jwks() {
        return ResponseEntity.ok(jwtService.getPublicKeyAsJwks());
    }
}
