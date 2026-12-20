package com.homes.property.service;

import com.homes.property.repository.PropertyMediaRepository;
import com.homes.property.repository.PropertyRepository;
import com.homes.user.repository.UserRepository;
import com.homes.property.model.MediaType;
import com.homes.property.dto.PropertyMediaResponse;
import com.homes.property.model.PropertyMedia;
import java.util.Locale;
import com.homes.common.exception.ConflictException;
import com.homes.common.exception.ResourceNotFoundException;
import com.homes.property.model.PropertyStatus;
import com.homes.property.storage.MediaFileValidator;
import com.homes.property.storage.MediaStorageService;
import com.homes.property.storage.StoredMedia;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import java.util.UUID;
import com.homes.property.model.Property;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;


@Service
@RequiredArgsConstructor
public class PropertyMediaService {

    private final PropertyMediaRepository propertyMediaRepository;
    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final MediaFileValidator mediaFileValidator;
    private final MediaStorageService mediaStorageService;
    private final PropertyMediaDeletionStateService deletionStateService;
    private void validateMediaManagementPermission(UUID userId) {

        var roles = userRepository.findRolesByUserId(userId);

        boolean canManageMedia = roles.contains("LANDLORD")
                || roles.contains("AGENT");

        if (!canManageMedia) {
            throw new AccessDeniedException(
                    "You do not have permission to manage property media"
            );
        }
    }
    private Optional<Property> findOwnedProperty(
            UUID userId,
            UUID propertyId
    ) {
        return propertyRepository.findByOwnerIdAndId(
                userId,
                propertyId
        );
    }

    public PropertyMediaResponse uploadMedia(
            UUID userId,
            UUID propertyId,
            MultipartFile file
    ) {

        validateMediaManagementPermission(userId);

        findOwnedProperty(userId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        MediaType mediaType = mediaFileValidator.validate(file);

        String resourceType = mediaType == MediaType.IMAGE
                ? "image"
                : "video";

        String originalFilename = file.getOriginalFilename();

        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException(
                    "Original filename is required"
            );
        }

        originalFilename = originalFilename
                .replace("\\", "/");

        originalFilename = originalFilename.substring(
                originalFilename.lastIndexOf('/') + 1
        );

        originalFilename = originalFilename
                .replaceAll("[\\p{Cntrl}]", "")
                .trim();

        if (originalFilename.isBlank()
                || originalFilename.length() > 255) {
            throw new IllegalArgumentException(
                    "Invalid filename"
            );
        }

        StoredMedia storedMedia;

        try {
            storedMedia = mediaStorageService.upload(
                    file.getInputStream(),
                    originalFilename,
                    file.getContentType(),
                    resourceType
            );

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to read uploaded file",
                    exception
            );
        }

        try {

            PropertyMedia media = new PropertyMedia();

            media.setPropertyId(propertyId);
            media.setMediaType(mediaType);
            media.setStorageKey(storedMedia.getStorageKey());
            media.setMediaUrl(storedMedia.getSecureUrl());
            media.setOriginalFilename(originalFilename);
            media.setContentType(file.getContentType());
            media.setFileSize(storedMedia.getFileSize());
            media.setCover(false);
            media.setDisplayOrder(0);

            PropertyMedia savedMedia = propertyMediaRepository.save(media);

            return toResponse(savedMedia);

        } catch (RuntimeException exception) {

            try {
                mediaStorageService.delete(
                        storedMedia.getStorageKey(),
                        resourceType
                );
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }

    @Transactional
    public void setCoverImage(UUID userId, UUID propertyId, UUID mediaId) {

        validateMediaManagementPermission(userId);

        findOwnedProperty(userId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        PropertyMedia media = propertyMediaRepository
                .findByIdAndPropertyId(mediaId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property media not found"
                ));

        if (media.getMediaType() != MediaType.IMAGE) {
            throw new IllegalArgumentException(
                    "Only images can be used as cover images"
            );
        }

        propertyMediaRepository.clearCoverImage(propertyId);

        boolean updated = propertyMediaRepository.setCoverImage(
                mediaId,
                propertyId
        );

        if (!updated) {
            throw new ConflictException(
                    "Unable to update property cover image"
            );
        }
    }
    @Transactional
    public void updateDisplayOrder(
            UUID userId,
            UUID propertyId,
            UUID mediaId,
            int displayOrder
    ) {
        validateMediaManagementPermission(userId);

        findOwnedProperty(userId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        if (displayOrder < 0) {
            throw new IllegalArgumentException(
                    "Display order cannot be negative"
            );
        }

        propertyMediaRepository
                .findByIdAndPropertyId(mediaId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property media not found"
                ));

        boolean updated = propertyMediaRepository.updateDisplayOrder(
                mediaId,
                propertyId,
                displayOrder
        );

        if (!updated) {
            throw new ConflictException(
                    "Unable to update media display order"
            );
        }
    }
    public void deleteMedia(
            UUID userId,
            UUID propertyId,
            UUID mediaId
    ) {
        validateMediaManagementPermission(userId);

        findOwnedProperty(userId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        PropertyMedia media = deletionStateService.markForDeletion(
                mediaId,
                propertyId
        );

        String resourceType = media.getMediaType()
                .name()
                .toLowerCase(Locale.ROOT);

        try {
            mediaStorageService.delete(
                    media.getStorageKey(),
                    resourceType
            );
        } catch (RuntimeException exception) {

            deletionStateService.recordDeletionFailure(mediaId);

            throw new ConflictException(
                    "Media deletion could not be completed. It will be retried."
            );
        }

        deletionStateService.completeDeletion(mediaId, propertyId);
    }
    @Transactional(readOnly = true)
    public List<PropertyMedia> getPublicMedia(UUID propertyId) {

        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        if (property.getStatus() != PropertyStatus.PUBLISHED) {
            throw new ResourceNotFoundException("Property not found");
        }

        return propertyMediaRepository.findByPropertyId(propertyId);
    }
    @Transactional(readOnly = true)
    public List<PropertyMediaResponse> getOwnedMediaResponse(
            UUID userId,
            UUID propertyId
    ) {
        validateMediaManagementPermission(userId);

        findOwnedProperty(userId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found"
                ));

        return propertyMediaRepository.findByPropertyId(propertyId)
                .stream()
                .map(this::toResponse)
                .toList();
    }
    private PropertyMediaResponse toResponse(PropertyMedia media) {

        return PropertyMediaResponse.builder()
                .id(media.getId())
                .mediaType(media.getMediaType())
                .mediaUrl(media.getMediaUrl())
                .originalFilename(media.getOriginalFilename())
                .contentType(media.getContentType())
                .fileSize(media.getFileSize())
                .cover(media.isCover())
                .displayOrder(media.getDisplayOrder())
                .createdAt(media.getCreatedAt())
                .build();
    }
    @Transactional(readOnly = true)
    public List<PropertyMediaResponse> getPublicMediaResponse(UUID propertyId) {

        return getPublicMedia(propertyId)
                .stream()
                .map(this::toResponse)
                .toList();
    }
}