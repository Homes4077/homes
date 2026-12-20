package com.homes.admin.controller;

import com.homes.admin.dto.AdminPropertyPageResponse;
import com.homes.admin.dto.AdminPropertyResponse;
import com.homes.admin.dto.ModerationRequest;
import com.homes.admin.service.AdminPropertyService;
import com.homes.admin.dto.PropertyModerationAuditResponse;
import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/properties")
@RequiredArgsConstructor
public class AdminPropertyController {

    private final AdminPropertyService adminPropertyService;

    @GetMapping
    public AdminPropertyPageResponse getAllProperties(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return adminPropertyService.getAllProperties(page, size);
    }

    @GetMapping("/{propertyId}")
    public AdminPropertyResponse getProperty(
            @PathVariable UUID propertyId
    ) {
        return adminPropertyService.getProperty(propertyId);
    }

    @PatchMapping("/{propertyId}/suspend")
    public AdminPropertyResponse suspendProperty(
            @PathVariable UUID propertyId,
            @Valid @RequestBody ModerationRequest request
    ) {
        return adminPropertyService.suspendProperty(
                propertyId,
                request.getReason()
        );
    }

    @PatchMapping("/{propertyId}/restore")
    public AdminPropertyResponse restoreProperty(
            @PathVariable UUID propertyId,
            @Valid @RequestBody ModerationRequest request
    ) {
        return adminPropertyService.restoreProperty(
                propertyId,
                request.getReason()
        );
    }
    @GetMapping("/{propertyId}/moderation-history")
    public List<PropertyModerationAuditResponse> getModerationHistory(
            @PathVariable UUID propertyId
    ) {
        return adminPropertyService.getModerationHistory(propertyId);
    }
}