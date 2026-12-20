package com.homes.engagement.dto;

import com.homes.property.dto.PropertyResponse;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.UUID;

public final class EngagementDtos {

    private EngagementDtos() {}

    public record SavedPropertyResponse(
            PropertyResponse property,
            OffsetDateTime savedAt
    ) {}

    public record CreateEnquiryRequest(
            @NotBlank @Size(max = 2000) String message
    ) {}

    public record EnquiryResponseRequest(
            @NotBlank @Size(max = 2000) String response
    ) {}

    public record EnquiryResponse(
            UUID id,
            UUID propertyId,
            UUID senderId,
            UUID ownerId,
            String message,
            String status,
            String ownerResponse,
            OffsetDateTime respondedAt,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt,
            String senderName,
            String senderPhone,
            String senderRoles,
            String ownerName,
            String ownerPhone,
            String ownerRoles
    ) {}

    public record CreateViewingRequest(
            @NotNull @Future OffsetDateTime requestedFor,
            @Size(max = 1000) String message
    ) {}

    public record ViewingDecisionRequest(
            @Size(max = 1000) String response
    ) {}

    public record ViewingResponse(
            UUID id,
            UUID propertyId,
            UUID requesterId,
            UUID ownerId,
            OffsetDateTime requestedFor,
            String message,
            String status,
            String ownerResponse,
            OffsetDateTime respondedAt,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt,
            String requesterName,
            String requesterPhone,
            String requesterRoles,
            String ownerName,
            String ownerPhone,
            String ownerRoles
    ) {}

    public record CreateReportRequest(
            @NotNull ReportCategory category,
            @NotBlank @Size(max = 2000) String details
    ) {}

    public record ReportReviewRequest(
            @NotNull ReportStatus status,
            @Size(max = 2000) String resolutionNote
    ) {}

    public record ReportResponse(
            UUID id,
            UUID propertyId,
            UUID reporterId,
            ReportCategory category,
            String details,
            ReportStatus status,
            UUID reviewedBy,
            String resolutionNote,
            OffsetDateTime reviewedAt,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {}

    public enum ReportCategory {
        FRAUD,
        MISLEADING_INFORMATION,
        DUPLICATE,
        UNAVAILABLE,
        OTHER
    }

    public enum ReportStatus {
        OPEN,
        UNDER_REVIEW,
        RESOLVED,
        DISMISSED
    }
}
