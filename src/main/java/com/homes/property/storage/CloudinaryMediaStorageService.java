
package com.homes.property.storage;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CloudinaryMediaStorageService implements MediaStorageService {

    private final Cloudinary cloudinary;

    private static final Set<String> ALLOWED_RESOURCE_TYPES =
            Set.of("image", "video");

    @Override
    public StoredMedia upload(
            InputStream inputStream,
            String originalFilename,
            String contentType,
            String resourceType
    ) {

        if (inputStream == null) {
            throw new IllegalArgumentException("File stream is required");
        }

        String normalizedType = resourceType.toLowerCase(Locale.ROOT);

        if (!ALLOWED_RESOURCE_TYPES.contains(normalizedType)) {
            throw new IllegalArgumentException("Unsupported media type");
        }

        try {

            byte[] fileBytes = inputStream.readAllBytes();

            Map<?, ?> result = cloudinary.uploader().upload(
                    fileBytes,
                    ObjectUtils.asMap(
                            "resource_type", normalizedType,
                            "folder", "homes/property-media",
                            "public_id", UUID.randomUUID().toString(),
                            "overwrite", false
                    )
            );

            Object bytes = result.get("bytes");

            return StoredMedia.builder()
                    .storageKey((String) result.get("public_id"))
                    .secureUrl((String) result.get("secure_url"))
                    .resourceType((String) result.get("resource_type"))
                    .format((String) result.get("format"))
                    .fileSize(
                            bytes instanceof Number
                                    ? ((Number) bytes).longValue()
                                    : null
                    )
                    .build();

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to upload media to storage",
                    exception
            );
        }
    }

    @Override
    public void delete(String storageKey, String resourceType) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Storage key is required"
            );
        }
        String normalizedType = resourceType.toLowerCase(Locale.ROOT);

        if (!ALLOWED_RESOURCE_TYPES.contains(normalizedType)) {
            throw new IllegalArgumentException("Unsupported media type");
        }

        try {

            Map<?, ?> result = cloudinary.uploader().destroy(
                    storageKey,
                    ObjectUtils.asMap(
                            "resource_type", normalizedType,
                            "invalidate", true
                    )
            );

            Object deletionResult = result.get("result");

            if (!"ok".equals(deletionResult)
                    && !"not found".equals(deletionResult)) {

                throw new IllegalStateException(
                        "Cloudinary did not confirm media deletion"
                );
            }

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to delete media from storage",
                    exception
            );
        }
    }
}
