package com.homes.user.controller;

import com.homes.user.dto.UserProfileResponse;
import com.homes.user.service.UserProfileService;
import com.homes.user.dto.UpdateProfileRequest;
import com.homes.user.dto.ChangePasswordRequest;
import com.homes.user.dto.DeactivateAccountRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserProfileService userProfileService;

    @GetMapping("/me")
    public UserProfileResponse getCurrentUser(
            Authentication authentication
    ) {

        UUID userId = (UUID) authentication.getPrincipal();

        return userProfileService.getProfile(userId);
    }

    @PutMapping("/me")
    public UserProfileResponse updateCurrentUser(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request
    ) {

        UUID userId = (UUID) authentication.getPrincipal();

        return userProfileService.updateProfile(userId, request);
    }

    @PostMapping("/me/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        UUID userId = (UUID) authentication.getPrincipal();
        userProfileService.changePassword(userId, request);
    }

    @PostMapping("/me/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateAccount(
            Authentication authentication,
            @Valid @RequestBody DeactivateAccountRequest request
    ) {
        UUID userId = (UUID) authentication.getPrincipal();
        userProfileService.deactivateAccount(userId, request);
    }

}
