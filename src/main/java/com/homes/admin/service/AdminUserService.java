package com.homes.admin.service;

import com.homes.admin.dto.AdminUserResponse;
import com.homes.admin.dto.AdminUserPageResponse;
import com.homes.common.exception.ConflictException;
import com.homes.common.exception.ResourceNotFoundException;
import com.homes.user.model.Role;
import com.homes.user.model.User;
import com.homes.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public AdminUserPageResponse getAllUsers(int page, int size) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 50) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 50"
            );
        }

        long totalElements = userRepository.countAllForAdmin();
        long offset = (long) page * size;

        List<AdminUserResponse> users = userRepository
                .findAllForAdmin(size, offset)
                .stream()
                .map(this::toResponse)
                .toList();

        int totalPages = (int) Math.ceil(
                (double) totalElements / size
        );

        return AdminUserPageResponse.builder()
                .content(users)
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .first(page == 0)
                .last(totalPages == 0 || page >= totalPages - 1)
                .build();
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getUser(UUID userId) {
        User user = findUser(userId);
        return toResponse(user);
    }

    @Transactional
    public AdminUserResponse assignRole(UUID userId, Role role) {
        validateManageableRole(role);

        User user = findUser(userId);

        userRepository.assignRole(userId, role);

        return toResponse(findUser(userId));
    }

    @Transactional
    public AdminUserResponse revokeRole(UUID userId, Role role) {
        validateManageableRole(role);

        findUser(userId);

        if (role == Role.ADMIN) {
            throw new ConflictException(
                    "ADMIN roles cannot be revoked through this operation"
            );
        }

        List<String> currentRoles =
                userRepository.findRolesByUserId(userId);

        if (currentRoles.size() <= 1) {
            throw new ConflictException(
                    "A user must have at least one role"
            );
        }

        int deleted = userRepository.revokeRole(userId, role);

        if (deleted == 0) {
            throw new ConflictException(
                    "User does not have the specified role"
            );
        }

        return toResponse(findUser(userId));
    }


    @Transactional
    public AdminUserResponse updateAccountStatus(
            UUID userId,
            boolean active
    ) {
        User user = findUser(userId);

        if (!active) {
            List<Role> roles = userRepository
                    .findRolesByUserId(userId)
                    .stream()
                    .map(Role::valueOf)
                    .toList();

            if (roles.contains(Role.ADMIN)) {
                throw new ConflictException(
                        "Administrator accounts cannot be deactivated through this operation"
                );
            }
        }

        int updated = userRepository.updateAccountStatus(userId, active);

        if (updated == 0) {
            throw new ResourceNotFoundException("User not found");
        }

        return toResponse(findUser(userId));
    }


    private User findUser(UUID userId) {
        return userRepository.findProfileById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found")
                );
    }

    private AdminUserResponse toResponse(User user) {
        List<Role> roles = userRepository.findRolesByUserId(user.getId())
                .stream()
                .map(Role::valueOf)
                .toList();

        return AdminUserResponse.builder()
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

    private void validateManageableRole(Role role) {
        if (role == null
                || !Arrays.asList(
                Role.HOUSE_HUNTER,
                Role.LANDLORD,
                Role.AGENT
        ).contains(role)) {
            throw new IllegalArgumentException(
                    "This role cannot be managed through this operation"
            );
        }
    }
}
