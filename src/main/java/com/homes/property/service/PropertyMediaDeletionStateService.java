
package com.homes.property.service;


import com.homes.common.exception.ConflictException;
import com.homes.common.exception.ResourceNotFoundException;
import com.homes.property.model.PropertyMedia;
import com.homes.property.repository.PropertyMediaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PropertyMediaDeletionStateService {

    private final PropertyMediaRepository propertyMediaRepository;

    @Transactional
    public PropertyMedia markForDeletion(
            UUID mediaId,
            UUID propertyId
    ) {

        PropertyMedia media = propertyMediaRepository
                .findByIdAndPropertyId(mediaId, propertyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property media not found"
                ));

        boolean marked = propertyMediaRepository.markForDeletion(
                mediaId,
                propertyId
        );

        if (!marked) {
            throw new ConflictException(
                    "Property media is already being deleted"
            );
        }

        return media;
    }

    @Transactional
    public void recordDeletionFailure(UUID mediaId) {
        boolean updated =
                propertyMediaRepository.recordDeletionFailure(mediaId);

        if (!updated) {
            throw new ConflictException(
                    "Unable to record media deletion failure"
            );
        }
    }
    @Transactional
    public void completeDeletion(UUID mediaId, UUID propertyId) {
        boolean deleted = propertyMediaRepository
                .deleteByIdAndPropertyId(mediaId, propertyId);

        if (!deleted) {
            throw new ConflictException(
                    "Unable to remove property media record"
            );
        }
    }
}
