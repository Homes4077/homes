
package com.homes.user.service;

import com.homes.user.dto.UserProfileResponse;
import com.homes.user.model.User;
import com.homes.user.repository.UserRepository;
import com.homes.user.repository.PasswordResetRepository;
import com.homes.user.repository.MobileRefreshSessionRepository;
import com.homes.user.dto.UpdateProfileRequest;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import com.homes.user.dto.ChangePasswordRequest;
import com.homes.user.dto.DeactivateAccountRequest;
import com.homes.common.exception.ConflictException;
import com.homes.common.exception.ResourceNotFoundException;
import com.homes.common.exception.InvalidCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserRepository userRepository;
    private final PasswordResetRepository passwordResetRepository;
    private final MobileRefreshSessionRepository mobileRefreshSessionRepository;
    private final PasswordEncoder passwordEncoder;

    public UserProfileResponse getProfile(UUID userId) {

        User user = userRepository.findProfileById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        List<String> roles =
                userRepository.findRolesByUserId(userId);

        return UserProfileResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .active(user.isActive())
                .roles(roles)
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    @Transactional
    public UserProfileResponse updateProfile(
            UUID userId,
            UpdateProfileRequest request
    ) {

        String firstName = request.getFirstName().trim();
        String lastName = request.getLastName().trim();

        String phoneNumber = request.getPhoneNumber();

        if (phoneNumber != null) {
            phoneNumber = phoneNumber.isBlank()
                    ? null
                    : phoneNumber.trim();
        }

        int updated = userRepository.updateProfile(
                userId,
                firstName,
                lastName,
                phoneNumber
        );

        if (updated == 0) {
            throw new ResourceNotFoundException("User account not found.");
        }

        return getProfile(userId);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (!user.isActive()) {
            throw new ConflictException("Inactive accounts cannot change passwords");
        }
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Current password is incorrect");
        }

        String newPassword = request.getNewPassword();
        int byteLength = newPassword.getBytes(StandardCharsets.UTF_8).length;
        if (byteLength > 72) {
            throw new IllegalArgumentException("New password cannot exceed 72 UTF-8 bytes");
        }
        if (newPassword.length() < 8 || newPassword.length() > 64
                || !newPassword.matches("^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[^A-Za-z0-9\\s]).{8,64}$")) {
            throw new IllegalArgumentException("Password must be 8 to 64 characters and contain a letter, a number and a special character.");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("New password must be different from the current password");
        }

        if (userRepository.updatePasswordHash(userId, passwordEncoder.encode(newPassword)) != 1) {
            throw new ConflictException("Password could not be updated");
        }
        passwordResetRepository.markAllUsed(userId);
        mobileRefreshSessionRepository.revokeAllForUser(userId);
    }

    @Transactional
    public void deactivateAccount(UUID userId, DeactivateAccountRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Current password is incorrect");
        }
        if (userRepository.findRolesByUserId(userId).contains("ADMIN")) {
            throw new ConflictException("Administrator accounts cannot be deactivated through self-service");
        }
        if (!user.isActive()) {
            throw new ConflictException("Account is already inactive");
        }
        if (userRepository.updateAccountStatus(userId, false) != 1) {
            throw new ConflictException("Account could not be deactivated");
        }
        passwordResetRepository.markAllUsed(userId);
    }

}
