package com.homes.engagement.service;

import com.homes.common.exception.ConflictException;
import com.homes.common.exception.ResourceNotFoundException;
import com.homes.engagement.dto.EngagementDtos;
import com.homes.engagement.repository.EngagementRepository;
import com.homes.property.model.Property;
import com.homes.property.model.PropertyStatus;
import com.homes.property.repository.PropertyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EngagementService {

    private final EngagementRepository engagementRepository;
    private final PropertyRepository propertyRepository;

    @Transactional
    public void saveProperty(UUID userId, UUID propertyId) {
        Property property = requirePublishedProperty(propertyId);
        engagementRepository.saveProperty(userId, property.getId());
    }

    @Transactional
    public void removeSavedProperty(UUID userId, UUID propertyId) {
        engagementRepository.removeSavedProperty(userId, propertyId);
    }

    @Transactional(readOnly = true)
    public List<EngagementDtos.SavedPropertyResponse> getSavedProperties(
            UUID userId, int page, int size) {
        validatePage(page, size);
        return engagementRepository.findSavedProperties(userId, size, (long) page * size);
    }

    @Transactional
    public EngagementDtos.EnquiryResponse createEnquiry(
            UUID senderId, UUID propertyId, EngagementDtos.CreateEnquiryRequest request) {
        Property property = requirePublishedProperty(propertyId);
        if (property.getCreatedBy().equals(senderId)) {
            throw new ConflictException("You cannot enquire about your own property");
        }
        UUID id = engagementRepository.createEnquiry(
                propertyId, senderId, property.getCreatedBy(), request.message().trim());
        return findEnquiry(id);
    }

    @Transactional(readOnly = true)
    public List<EngagementDtos.EnquiryResponse> getSentEnquiries(UUID userId, int page, int size) {
        validatePage(page, size);
        return engagementRepository.findSentEnquiries(userId, size, (long) page * size);
    }

    @Transactional(readOnly = true)
    public List<EngagementDtos.EnquiryResponse> getReceivedEnquiries(UUID userId, int page, int size) {
        validatePage(page, size);
        return engagementRepository.findReceivedEnquiries(userId, size, (long) page * size);
    }

    @Transactional
    public EngagementDtos.EnquiryResponse respondToEnquiry(
            UUID ownerId, UUID enquiryId, EngagementDtos.EnquiryResponseRequest request) {
        findEnquiry(enquiryId);
        int updated = engagementRepository.respondToEnquiry(
                enquiryId, ownerId, request.response().trim());
        if (updated == 0) {
            throw new ConflictException("Enquiry was not found, is not yours, or has already been answered");
        }
        return findEnquiry(enquiryId);
    }

    @Transactional
    public void closeEnquiry(UUID senderId, UUID enquiryId) {
        findEnquiry(enquiryId);
        if (engagementRepository.closeEnquiry(enquiryId, senderId) == 0) {
            throw new ConflictException("Enquiry cannot be closed by this account");
        }
    }

    @Transactional
    public EngagementDtos.ViewingResponse createViewing(
            UUID requesterId, UUID propertyId, EngagementDtos.CreateViewingRequest request) {
        Property property = requirePublishedProperty(propertyId);
        if (property.getCreatedBy().equals(requesterId)) {
            throw new ConflictException("You cannot request a viewing for your own property");
        }
        if (!request.requestedFor().isAfter(OffsetDateTime.now())) {
            throw new IllegalArgumentException("Viewing date must be in the future");
        }
        UUID id = engagementRepository.createViewing(propertyId, requesterId,
                property.getCreatedBy(), request.requestedFor(), clean(request.message()));
        return findViewing(id);
    }

    @Transactional(readOnly = true)
    public List<EngagementDtos.ViewingResponse> getRequestedViewings(UUID userId, int page, int size) {
        validatePage(page, size);
        return engagementRepository.findRequestedViewings(userId, size, (long) page * size);
    }

    @Transactional(readOnly = true)
    public List<EngagementDtos.ViewingResponse> getOwnerViewings(UUID userId, int page, int size) {
        validatePage(page, size);
        return engagementRepository.findOwnerViewings(userId, size, (long) page * size);
    }

    @Transactional
    public EngagementDtos.ViewingResponse decideViewing(
            UUID ownerId, UUID viewingId, boolean accept,
            EngagementDtos.ViewingDecisionRequest request) {
        EngagementDtos.ViewingResponse current = findViewing(viewingId);
        if (!current.ownerId().equals(ownerId)) {
            throw new ConflictException("This viewing request does not belong to your listings");
        }
        String status = accept ? "ACCEPTED" : "DECLINED";
        int updated = engagementRepository.decideViewing(
                viewingId, ownerId, status, clean(request.response()));
        if (updated == 0) {
            throw new ConflictException("Only pending viewing requests can be accepted or declined");
        }
        return findViewing(viewingId);
    }

    @Transactional
    public EngagementDtos.ViewingResponse completeViewing(UUID ownerId, UUID viewingId) {
        EngagementDtos.ViewingResponse current = findViewing(viewingId);
        if (!current.ownerId().equals(ownerId)) {
            throw new ConflictException("This viewing request does not belong to your listings");
        }
        if (engagementRepository.completeViewing(viewingId, ownerId) == 0) {
            throw new ConflictException("Only accepted viewing requests can be marked completed");
        }
        return findViewing(viewingId);
    }

    @Transactional
    public void cancelViewing(UUID requesterId, UUID viewingId) {
        findViewing(viewingId);
        if (engagementRepository.cancelViewing(viewingId, requesterId) == 0) {
            throw new ConflictException("Viewing request cannot be cancelled by this account");
        }
    }

    @Transactional
    public EngagementDtos.ReportResponse createReport(
            UUID reporterId, UUID propertyId, EngagementDtos.CreateReportRequest request) {
        Property property = requirePublishedProperty(propertyId);
        if (property.getCreatedBy().equals(reporterId)) {
            throw new ConflictException("You cannot report your own property");
        }
        UUID id = engagementRepository.createReport(
                propertyId, reporterId, request.category().name(), request.details().trim());
        return findReport(id);
    }

    @Transactional(readOnly = true)
    public List<EngagementDtos.ReportResponse> getMyReports(UUID userId, int page, int size) {
        validatePage(page, size);
        return engagementRepository.findUserReports(userId, size, (long) page * size);
    }

    @Transactional(readOnly = true)
    public List<EngagementDtos.EnquiryResponse> getAllEnquiries(int page, int size) {
        validatePage(page, size);
        return engagementRepository.findAllEnquiries(size, (long) page * size);
    }

    @Transactional(readOnly = true)
    public List<EngagementDtos.ViewingResponse> getAllViewings(int page, int size) {
        validatePage(page, size);
        return engagementRepository.findAllViewings(size, (long) page * size);
    }

    @Transactional(readOnly = true)
    public List<EngagementDtos.ReportResponse> getAllReports(
            EngagementDtos.ReportStatus status, int page, int size) {
        validatePage(page, size);
        return engagementRepository.findAllReports(
                status == null ? null : status.name(), size, (long) page * size);
    }

    @Transactional
    public EngagementDtos.ReportResponse reviewReport(
            UUID adminId, UUID reportId, EngagementDtos.ReportReviewRequest request) {
        findReport(reportId);
        EngagementDtos.ReportStatus status = request.status();
        if (status == EngagementDtos.ReportStatus.OPEN) {
            throw new IllegalArgumentException("A report cannot be moved back to OPEN");
        }
        if ((status == EngagementDtos.ReportStatus.RESOLVED
                || status == EngagementDtos.ReportStatus.DISMISSED)
                && (request.resolutionNote() == null || request.resolutionNote().isBlank())) {
            throw new IllegalArgumentException("A resolution note is required to resolve or dismiss a report");
        }
        int updated = engagementRepository.reviewReport(reportId, adminId,
                status.name(), clean(request.resolutionNote()));
        if (updated == 0) {
            throw new ConflictException("Only open or under-review reports can be reviewed");
        }
        return findReport(reportId);
    }

    private Property requirePublishedProperty(UUID propertyId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResourceNotFoundException("Property not found"));
        if (property.getStatus() != PropertyStatus.PUBLISHED) {
            throw new ConflictException("This action is only available for published properties");
        }
        return property;
    }

    private EngagementDtos.EnquiryResponse findEnquiry(UUID id) {
        return engagementRepository.findEnquiry(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enquiry not found"));
    }

    private EngagementDtos.ViewingResponse findViewing(UUID id) {
        return engagementRepository.findViewing(id)
                .orElseThrow(() -> new ResourceNotFoundException("Viewing request not found"));
    }

    private EngagementDtos.ReportResponse findReport(UUID id) {
        return engagementRepository.findReport(id)
                .orElseThrow(() -> new ResourceNotFoundException("Property report not found"));
    }

    private void validatePage(int page, int size) {
        if (page < 0) throw new IllegalArgumentException("Page number cannot be negative");
        if (size < 1 || size > 100) throw new IllegalArgumentException("Page size must be between 1 and 100");
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
