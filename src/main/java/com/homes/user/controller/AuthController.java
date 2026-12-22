
package com.homes.user.controller;

import com.homes.user.dto.RegisterRequest;
import com.homes.user.service.UserService;
import com.homes.user.dto.AuthResponse;
import com.homes.user.dto.LoginRequest;
import com.homes.user.service.AuthService;
import com.homes.user.dto.ForgotPasswordRequest;
import com.homes.user.dto.ResetPasswordRequest;
import com.homes.user.service.PasswordResetService;
import com.homes.user.dto.MobileAuthResponse;
import com.homes.user.dto.MobileRefreshRequest;
import com.homes.user.service.MobileAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final MobileAuthService mobileAuthService;

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @Valid @RequestBody RegisterRequest request
    ) {

        UUID userId = userService.register(request);

        Map<String, Object> response = Map.of(
                "message", "Account created successfully",
                "userId", userId
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        AuthResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/mobile/login")
    public ResponseEntity<MobileAuthResponse> mobileLogin(
            @Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(mobileAuthService.login(request));
    }

    @PostMapping("/mobile/refresh")
    public ResponseEntity<MobileAuthResponse> mobileRefresh(
            @Valid @RequestBody MobileRefreshRequest request) {
        return ResponseEntity.ok(mobileAuthService.refresh(request.getRefreshToken()));
    }

    @PostMapping("/mobile/logout")
    public ResponseEntity<Void> mobileLogout(
            @Valid @RequestBody MobileRefreshRequest request) {
        mobileAuthService.logout(request.getRefreshToken());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        boolean configured = passwordResetService.isMailConfigured();
        passwordResetService.requestReset(request.getEmail());
        String message = configured
                ? "If an active Homes account exists for that email, a password reset link will arrive shortly. Check your inbox and spam folder."
                : "Password recovery email is not configured yet. Please contact Homes support for assistance.";
        return ResponseEntity.ok(Map.of("message", message));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request);
        return ResponseEntity.ok(Map.of(
                "message", "Your password has been updated. You can now sign in with your new password."
        ));
    }

}
//Annotation	Purpose
//@RestController	Makes this a REST API controller.
//@RequestMapping	Sets the base URL.
//@PostMapping	Handles POST requests.
//@Valid	Triggers validation on registration data.
//@RequestBody	Converts incoming JSON into RegisterRequest.
//@RequiredArgsConstructor	Injects UserService through a generated constructor.