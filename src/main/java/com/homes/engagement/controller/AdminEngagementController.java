package com.homes.engagement.controller;

import com.homes.engagement.dto.EngagementDtos;
import com.homes.engagement.service.EngagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/engagement")
@RequiredArgsConstructor
public class AdminEngagementController {

    private final EngagementService engagementService;

    @GetMapping("/enquiries")
    public List<EngagementDtos.EnquiryResponse> getEnquiries(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return engagementService.getAllEnquiries(page, size);
    }

    @GetMapping("/viewing-requests")
    public List<EngagementDtos.ViewingResponse> getViewingRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return engagementService.getAllViewings(page, size);
    }

    @GetMapping("/reports")
    public List<EngagementDtos.ReportResponse> getReports(
            @RequestParam(required = false) EngagementDtos.ReportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return engagementService.getAllReports(status, page, size);
    }

    @PatchMapping("/reports/{reportId}/review")
    public EngagementDtos.ReportResponse reviewReport(
            Authentication authentication,
            @PathVariable UUID reportId,
            @Valid @RequestBody EngagementDtos.ReportReviewRequest request) {
        return engagementService.reviewReport(
                UUID.fromString(authentication.getName()), reportId, request);
    }
}
