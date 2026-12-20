
package com.homes.property.service;

import com.homes.property.dto.CreatePropertyRequest;
import com.homes.property.dto.PropertyResponse;
import com.homes.property.model.ListingType;
import com.homes.property.model.Property;
import com.homes.property.model.PropertyStatus;
import com.homes.property.repository.PropertyRepository;
import com.homes.property.dto.PropertySearchRequest;
import com.homes.property.dto.PropertySearchResponse;
import com.homes.user.model.Role;
import com.homes.user.repository.UserRepository;
import com.homes.common.exception.ResourceNotFoundException;
import com.homes.common.exception.ConflictException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PropertyService {

    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;

    private void validatePropertyManagementPermission(UUID userId) {

        List<String> roles = userRepository.findRolesByUserId(userId);

        if (!roles.contains(Role.LANDLORD.name())
                && !roles.contains(Role.AGENT.name())) {

            throw new AccessDeniedException(
                    "Only landlords and agents can create property listings"
            );
        }
    }
    @Transactional
    public PropertyResponse createProperty(UUID userId, CreatePropertyRequest request) {

        validatePropertyManagementPermission(userId);

        Property property = new Property();

        property.setCreatedBy(userId);

        property.setTitle(request.getTitle().trim());
        property.setDescription(normalizeOptionalText(request.getDescription()));

        property.setListingType(request.getListingType());
        property.setPropertyType(request.getPropertyType());

        property.setPrice(request.getPrice());
        property.setCurrency("KES");

        property.setBedrooms(request.getBedrooms());
        property.setBathrooms(request.getBathrooms());

        property.setCounty(request.getCounty().trim());
        property.setTown(request.getTown().trim());
        property.setNeighbourhood(normalizeOptionalText(request.getNeighbourhood()));
        property.setStreetAddress(normalizeOptionalText(request.getStreetAddress()));
        property.setLatitude(request.getLatitude());
        property.setLongitude(request.getLongitude());
        property.setStatus(PropertyStatus.DRAFT);

        UUID propertyId = propertyRepository.save(property);

        Property savedProperty = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new IllegalStateException(
                        "Created property could not be retrieved"
                ));

        return mapToResponse(savedProperty);
    }
    private String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    public PropertyResponse getPropertyById(UUID propertyId) {

        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        if (property.getStatus() != PropertyStatus.PUBLISHED) {
            throw new ResourceNotFoundException("Property not found");
        }

        return mapToResponse(property);
    }

    private PropertyResponse mapToResponse(Property property) {

        return PropertyResponse.builder()
                .id(property.getId())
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
                .latitude(property.getLatitude())
                .longitude(property.getLongitude())
                .status(property.getStatus())
                .createdAt(property.getCreatedAt())
                .updatedAt(property.getUpdatedAt())
                .build();
    }

    public List<PropertyResponse> getMyProperties(UUID userId) {

        return propertyRepository.findByOwnerId(userId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public List<PropertyResponse> getPublishedProperties() {

        return propertyRepository.findPublishedProperties()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public PropertySearchResponse searchPublishedProperties(
            PropertySearchRequest request
    ) {

        // Validate pagination values.
        if (request.getPage() < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (request.getSize() < 1 || request.getSize() > 50) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 50"
            );
        }

        // Validate price range.
        if (request.getMinPrice() != null
                && request.getMaxPrice() != null
                && request.getMinPrice().compareTo(request.getMaxPrice()) > 0) {

            throw new IllegalArgumentException(
                    "Minimum price cannot exceed maximum price"
            );
        }

        // Retrieve matching properties and total count.
        List<Property> properties =
                propertyRepository.searchPublishedProperties(request);

        long totalElements =
                propertyRepository.countPublishedProperties(request);

        // Convert properties into response objects.
        List<PropertyResponse> content = properties.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        // Calculate pagination metadata.
        int totalPages = (int) Math.ceil(
                (double) totalElements / request.getSize()
        );

        return PropertySearchResponse.builder()
                .content(content)
                .page(request.getPage())
                .size(request.getSize())
                .totalElements(totalElements)
                .totalPages(totalPages)
                .first(request.getPage() == 0)
                .last(totalPages == 0 || request.getPage() >= totalPages - 1)
                .build();
    }


    public PropertyResponse getMyPropertyById(UUID userId, UUID propertyId) {

        Property property = propertyRepository
                .findByOwnerIdAndId(userId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        return mapToResponse(property);
    }
    @Transactional
    public PropertyResponse updateProperty(
            UUID userId,
            UUID propertyId,
            CreatePropertyRequest request
    ) {
        validatePropertyManagementPermission(userId);

        Property property = propertyRepository
                .findByOwnerIdAndId(userId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        if (property.getStatus() != PropertyStatus.DRAFT
                && property.getStatus() != PropertyStatus.PUBLISHED) {

            throw new ConflictException(
                    "Only draft or published properties can be edited"
            );
        }
        String existingCurrency = property.getCurrency();
        property.setTitle(request.getTitle().trim());
        property.setDescription(normalizeOptionalText(request.getDescription()));

        property.setListingType(request.getListingType());
        property.setPropertyType(request.getPropertyType());

        property.setPrice(request.getPrice());

        property.setBedrooms(request.getBedrooms());
        property.setBathrooms(request.getBathrooms());

        property.setCounty(request.getCounty().trim());
        property.setTown(request.getTown().trim());
        property.setNeighbourhood(normalizeOptionalText(request.getNeighbourhood()));
        property.setStreetAddress(normalizeOptionalText(request.getStreetAddress()));
        property.setLatitude(request.getLatitude());
        property.setLongitude(request.getLongitude());
        property.setCurrency(existingCurrency);
        boolean updated = propertyRepository.update(property);

        if (!updated) {
            throw new IllegalStateException(
                    "Property could not be updated"
            );
        }

        Property updatedProperty = propertyRepository
                .findByOwnerIdAndId(userId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Updated property could not be retrieved"
                ));

        return mapToResponse(updatedProperty);
    }
    @Transactional
    public void archiveProperty(UUID userId, UUID propertyId) {
        validatePropertyManagementPermission(userId);

        Property property = propertyRepository
                .findByOwnerIdAndId(userId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        if (property.getStatus() == PropertyStatus.ARCHIVED) {
            throw new ConflictException(
                    "Property is already archived"
            );
        }

        boolean archived = propertyRepository.archive(userId, propertyId);

        if (!archived) {
            throw new IllegalStateException(
                    "Property could not be archived"
            );
        }
    }

    @Transactional
    public PropertyResponse restoreArchivedProperty(
            UUID userId,
            UUID propertyId
    ) {
        validatePropertyManagementPermission(userId);

        Property property = propertyRepository
                .findByOwnerIdAndId(userId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        if (property.getStatus() != PropertyStatus.ARCHIVED) {
            throw new ConflictException(
                    "Only archived properties can be restored"
            );
        }

        boolean restored = propertyRepository.restoreArchived(
                userId,
                propertyId
        );

        if (!restored) {
            throw new ConflictException(
                    "Property could not be restored"
            );
        }

        Property restoredProperty = propertyRepository
                .findByOwnerIdAndId(userId, propertyId)
                .orElseThrow(() -> new IllegalStateException(
                        "Restored property could not be retrieved"
                ));

        return mapToResponse(restoredProperty);
    }

    @Transactional
    public PropertyResponse publishProperty(UUID userId, UUID propertyId) {
        validatePropertyManagementPermission(userId);

        Property property = propertyRepository
                .findByOwnerIdAndId(userId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        if (property.getStatus() != PropertyStatus.DRAFT) {
            throw new ConflictException(
                    "Only draft properties can be published"
            );
        }

        boolean published = propertyRepository.publish(userId, propertyId);

        if (!published) {
            throw new ConflictException(
                    "Property could not be published"
            );
        }

        Property publishedProperty = propertyRepository
                .findByOwnerIdAndId(userId, propertyId)
                .orElseThrow(() -> new IllegalStateException(
                        "Published property could not be retrieved"
                ));

        return mapToResponse(publishedProperty);
    }
    @Transactional
    public PropertyResponse markPropertyAsCompleted(
            UUID userId,
            UUID propertyId,
            PropertyStatus newStatus
    ) {
        validatePropertyManagementPermission(userId);

        Property property = propertyRepository
                .findByOwnerIdAndId(userId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        if (property.getStatus() != PropertyStatus.PUBLISHED) {
            throw new ConflictException(
                    "Only published properties can be marked as completed"
            );
        }

        if (newStatus != PropertyStatus.RENTED
                && newStatus != PropertyStatus.SOLD) {

            throw new ConflictException(
                    "Property can only be marked as RENTED or SOLD"
            );
        }

        if (property.getListingType() == ListingType.RENT
                && newStatus != PropertyStatus.RENTED) {

            throw new ConflictException(
                    "Rental listings can only be marked as RENTED"
            );
        }

        if (property.getListingType() == ListingType.SALE
                && newStatus != PropertyStatus.SOLD) {

            throw new ConflictException(
                    "Sale listings can only be marked as SOLD"
            );
        }

        boolean completed = propertyRepository.markAsCompleted(
                userId,
                propertyId,
                newStatus
        );

        if (!completed) {
            throw new ConflictException(
                    "Property status could not be updated"
            );
        }

        Property updatedProperty = propertyRepository
                .findByOwnerIdAndId(userId, propertyId)
                .orElseThrow(() -> new IllegalStateException(
                        "Updated property could not be retrieved"
                ));

        return mapToResponse(updatedProperty);
    }
}
