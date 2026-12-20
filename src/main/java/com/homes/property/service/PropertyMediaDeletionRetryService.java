
package com.homes.property.service;

import com.homes.property.model.PropertyMedia;
import com.homes.property.repository.PropertyMediaRepository;
import com.homes.property.storage.MediaStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
@Slf4j
@RequiredArgsConstructor
public class PropertyMediaDeletionRetryService {

    private static final int BATCH_SIZE = 20;

    private final PropertyMediaRepository propertyMediaRepository;
    private final PropertyMediaDeletionStateService deletionStateService;
    private final MediaStorageService mediaStorageService;

    @Scheduled(fixedDelay = 60000)
    public void retryPendingDeletions() {

        List<PropertyMedia> pendingMedia =
                propertyMediaRepository.findPendingDeletions(BATCH_SIZE);

        for (PropertyMedia media : pendingMedia) {

            String resourceType = media.getMediaType()
                    .name()
                    .toLowerCase(Locale.ROOT);

            try {
                mediaStorageService.delete(
                        media.getStorageKey(),
                        resourceType
                );

            } catch (RuntimeException exception) {

                log.warn(
                        "Media storage deletion failed for {}",
                        media.getId(),
                        exception
                );

                try {
                    deletionStateService.recordDeletionFailure(
                            media.getId()
                    );
                } catch (RuntimeException recordingException) {
                    log.error(
                            "Could not record deletion failure for {}",
                            media.getId(),
                            recordingException
                    );
                }

                continue;
            }

            try {
                deletionStateService.completeDeletion(
                        media.getId(),
                        media.getPropertyId()
                );

                log.info(
                        "Successfully completed media deletion: {}",
                        media.getId()
                );

            } catch (RuntimeException exception) {

                log.error(
                        "Cloudinary deletion succeeded but database cleanup failed for {}",
                        media.getId(),
                        exception
                );
            }
        }
    }
}
