package com.homes.admin.service;

import com.homes.admin.dto.AdminPropertyResponse;
import com.homes.admin.dto.AdminPropertyPageResponse;
import com.homes.admin.model.PropertyModerationAction;
import com.homes.property.model.PropertyStatus;
import com.homes.admin.repository.PropertyModerationAuditRepository;
import com.homes.admin.dto.PropertyModerationAuditResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.homes.common.exception.ConflictException;
import com.homes.common.exception.ResourceNotFoundException;
import com.homes.property.model.Property;
import com.homes.property.repository.PropertyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminPropertyService {

    private final PropertyRepository propertyRepository;
    private final PropertyModerationAuditRepository moderationAuditRepository;

    @Transactional(readOnly = true)
    public AdminPropertyPageResponse getAllProperties(
            int page,
            int size
    ) {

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

        long totalElements =
                propertyRepository.countAllForAdmin();

        long offset = (long) page * size;

        List<AdminPropertyResponse> properties =
                propertyRepository.findAllForAdmin(size, offset)
                        .stream()
                        .map(this::toResponse)
                        .toList();

        int totalPages = (int) Math.ceil(
                (double) totalElements / size
        );

        return AdminPropertyPageResponse.builder()
                .content(properties)
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .first(page == 0)
                .last(totalPages == 0 || page >= totalPages - 1)
                .build();
    }
    @Transactional(readOnly = true)
    public AdminPropertyResponse getProperty(UUID propertyId) {

        Property property = propertyRepository
                .findByIdForAdmin(propertyId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Property not found")
                );

        return toResponse(property);
    }
    @Transactional
    public AdminPropertyResponse suspendProperty(
            UUID propertyId,
            String reason
    ) {
        Property property = propertyRepository.findByIdForAdmin(propertyId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Property not found"));

        if (property.getStatus() != PropertyStatus.PUBLISHED) {
            throw new ConflictException(
                    "Only published properties can be suspended");
        }

        boolean suspended = propertyRepository.suspendForAdmin(propertyId);

        if (!suspended) {
            throw new ConflictException("Property could not be suspended");
        }

        moderationAuditRepository.save(
                propertyId,
                getAuthenticatedAdminId(),
                PropertyModerationAction.SUSPENDED,
                reason
        );

        return getProperty(propertyId);
    }
    @Transactional
    public AdminPropertyResponse restoreProperty(
            UUID propertyId,
            String reason
    ) {
        Property property = propertyRepository.findByIdForAdmin(propertyId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Property not found"));

        if (property.getStatus() != PropertyStatus.SUSPENDED) {
            throw new ConflictException(
                    "Only suspended properties can be restored");
        }

        boolean restored =
                propertyRepository.restoreSuspendedForAdmin(propertyId);

        if (!restored) {
            throw new ConflictException("Property could not be restored");
        }

        moderationAuditRepository.save(
                propertyId,
                getAuthenticatedAdminId(),
                PropertyModerationAction.RESTORED,
                reason
        );

        return getProperty(propertyId);
    }
    private AdminPropertyResponse toResponse(Property property) {

        return AdminPropertyResponse.builder()
                .id(property.getId())
                .createdBy(property.getCreatedBy())
                .title(property.getTitle())
                .description(property.getDescription())
                .listingType(property.getListingType())
                .propertyType(property.getPropertyType())
                .price(property.getPrice())
                .currency(property.getCurrency())
                .bedrooms(property.getBedrooms())
                .bathrooms(property.getBathrooms())
                .county(property.getCounty())
                .town(property.getTown())
                .neighbourhood(property.getNeighbourhood())
                .streetAddress(property.getStreetAddress())
                .status(property.getStatus())
                .createdAt(property.getCreatedAt())
                .updatedAt(property.getUpdatedAt())
                .build();
    }
    private UUID getAuthenticatedAdminId() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !(authentication.getPrincipal() instanceof UUID adminId)) {
            throw new IllegalStateException(
                    "Authenticated administrator could not be identified"
            );
        }

        return adminId;
    }
    @Transactional(readOnly = true)
    public List<PropertyModerationAuditResponse> getModerationHistory(
            UUID propertyId
    ) {
        propertyRepository.findByIdForAdmin(propertyId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Property not found"));

        return moderationAuditRepository.findByPropertyId(propertyId);
    }
}