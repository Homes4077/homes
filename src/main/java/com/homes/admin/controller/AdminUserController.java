package com.homes.admin.controller;

import com.homes.admin.dto.AdminUserResponse;
import com.homes.admin.service.AdminUserService;
import com.homes.admin.dto.AdminUserPageResponse;
import com.homes.user.model.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    public AdminUserPageResponse getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return adminUserService.getAllUsers(page, size);
    }

    @GetMapping("/{userId}")
    public AdminUserResponse getUser(@PathVariable UUID userId) {
        return adminUserService.getUser(userId);
    }

    @PostMapping("/{userId}/roles/{role}")
    public AdminUserResponse assignRole(
            @PathVariable UUID userId,
            @PathVariable Role role
    ) {
        return adminUserService.assignRole(userId, role);
    }

    @DeleteMapping("/{userId}/roles/{role}")
    public AdminUserResponse revokeRole(
            @PathVariable UUID userId,
            @PathVariable Role role
    ) {
        return adminUserService.revokeRole(userId, role);
    }

    @PatchMapping("/{userId}/status")
    public AdminUserResponse updateAccountStatus(
            @PathVariable UUID userId,
            @RequestParam boolean active
    ) {
        return adminUserService.updateAccountStatus(userId, active);
    }
}
