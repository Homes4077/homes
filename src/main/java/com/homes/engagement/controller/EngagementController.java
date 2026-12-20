package com.homes.engagement.controller;

import com.homes.engagement.dto.EngagementDtos;
import com.homes.engagement.service.EngagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class EngagementController {

    private final EngagementService engagementService;

    @GetMapping("/api/v1/users/me/saved-properties")
    public List<EngagementDtos.SavedPropertyResponse> getSavedProperties(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return engagementService.getSavedProperties(userId(authentication), page, size);
    }

    @PostMapping("/api/v1/users/me/saved-properties/{propertyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveProperty(
            Authentication authentication,
            @PathVariable UUID propertyId) {
        engagementService.saveProperty(userId(authentication), propertyId);
    }

    @DeleteMapping("/api/v1/users/me/saved-properties/{propertyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeSavedProperty(
            Authentication authentication,
            @PathVariable UUID propertyId) {
        engagementService.removeSavedProperty(userId(authentication), propertyId);
    }

    @PostMapping("/api/v1/properties/{propertyId}/enquiries")
    @ResponseStatus(HttpStatus.CREATED)
    public EngagementDtos.EnquiryResponse createEnquiry(
            Authentication authentication,
            @PathVariable UUID propertyId,
            @Valid @RequestBody EngagementDtos.CreateEnquiryRequest request) {
        return engagementService.createEnquiry(userId(authentication), propertyId, request);
    }

    @GetMapping("/api/v1/enquiries/sent")
    public List<EngagementDtos.EnquiryResponse> getSentEnquiries(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return engagementService.getSentEnquiries(userId(authentication), page, size);
    }

    @GetMapping("/api/v1/enquiries/received")
    public List<EngagementDtos.EnquiryResponse> getReceivedEnquiries(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return engagementService.getReceivedEnquiries(userId(authentication), page, size);
    }

    @PatchMapping("/api/v1/enquiries/{enquiryId}/respond")
    public EngagementDtos.EnquiryResponse respondToEnquiry(
            Authentication authentication,
            @PathVariable UUID enquiryId,
            @Valid @RequestBody EngagementDtos.EnquiryResponseRequest request) {
        return engagementService.respondToEnquiry(userId(authentication), enquiryId, request);
    }

    @PatchMapping("/api/v1/enquiries/{enquiryId}/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void closeEnquiry(Authentication authentication, @PathVariable UUID enquiryId) {
        engagementService.closeEnquiry(userId(authentication), enquiryId);
    }

    @PostMapping("/api/v1/properties/{propertyId}/viewing-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public EngagementDtos.ViewingResponse createViewing(
            Authentication authentication,
            @PathVariable UUID propertyId,
            @Valid @RequestBody EngagementDtos.CreateViewingRequest request) {
        return engagementService.createViewing(userId(authentication), propertyId, request);
    }

    @GetMapping("/api/v1/viewing-requests/requested")
    public List<EngagementDtos.ViewingResponse> getRequestedViewings(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return engagementService.getRequestedViewings(userId(authentication), page, size);
    }

    @GetMapping("/api/v1/viewing-requests/received")
    public List<EngagementDtos.ViewingResponse> getOwnerViewings(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return engagementService.getOwnerViewings(userId(authentication), page, size);
    }

    @PatchMapping("/api/v1/viewing-requests/{viewingId}/accept")
    public EngagementDtos.ViewingResponse acceptViewing(
            Authentication authentication,
            @PathVariable UUID viewingId,
            @RequestBody(required = false) EngagementDtos.ViewingDecisionRequest request) {
        return engagementService.decideViewing(userId(authentication), viewingId, true,
                request == null ? new EngagementDtos.ViewingDecisionRequest(null) : request);
    }

    @PatchMapping("/api/v1/viewing-requests/{viewingId}/decline")
    public EngagementDtos.ViewingResponse declineViewing(
            Authentication authentication,
            @PathVariable UUID viewingId,
            @RequestBody(required = false) EngagementDtos.ViewingDecisionRequest request) {
        return engagementService.decideViewing(userId(authentication), viewingId, false,
                request == null ? new EngagementDtos.ViewingDecisionRequest(null) : request);
    }

    @PatchMapping("/api/v1/viewing-requests/{viewingId}/complete")
    public EngagementDtos.ViewingResponse completeViewing(
            Authentication authentication, @PathVariable UUID viewingId) {
        return engagementService.completeViewing(userId(authentication), viewingId);
    }

    @PatchMapping("/api/v1/viewing-requests/{viewingId}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelViewing(Authentication authentication, @PathVariable UUID viewingId) {
        engagementService.cancelViewing(userId(authentication), viewingId);
    }

    @PostMapping("/api/v1/properties/{propertyId}/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public EngagementDtos.ReportResponse reportProperty(
            Authentication authentication,
            @PathVariable UUID propertyId,
            @Valid @RequestBody EngagementDtos.CreateReportRequest request) {
        return engagementService.createReport(userId(authentication), propertyId, request);
    }

    @GetMapping("/api/v1/reports/mine")
    public List<EngagementDtos.ReportResponse> getMyReports(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return engagementService.getMyReports(userId(authentication), page, size);
    }

    private UUID userId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}
