
package com.homes.property.storage;

import com.homes.property.model.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;

@Component
public class MediaFileValidator {

    private static final long MAX_IMAGE_SIZE = 10L * 1024 * 1024;
    private static final long MAX_VIDEO_SIZE = 100L * 1024 * 1024;

    private static final Map<String, MediaType> ALLOWED_TYPES = Map.of(
            "image/jpeg", MediaType.IMAGE,
            "image/png", MediaType.IMAGE,
            "image/webp", MediaType.IMAGE,
            "video/mp4", MediaType.VIDEO,
            "video/webm", MediaType.VIDEO
    );

    public MediaType validate(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("A file is required");
        }

        String contentType = file.getContentType();

        if (contentType == null || contentType.isBlank()) {
            throw new IllegalArgumentException("File content type is required");
        }

        contentType = contentType.trim().toLowerCase(Locale.ROOT);

        // Remove optional MIME parameters.
        int separator = contentType.indexOf(';');
        if (separator >= 0) {
            contentType = contentType.substring(0, separator).trim();
        }

        MediaType mediaType = ALLOWED_TYPES.get(contentType);

        if (mediaType == null) {
            throw new IllegalArgumentException("Unsupported file type");
        }

        long maxSize = mediaType == MediaType.IMAGE
                ? MAX_IMAGE_SIZE
                : MAX_VIDEO_SIZE;

        if (file.getSize() > maxSize) {
            throw new IllegalArgumentException(
                    "File exceeds the allowed size limit"
            );
        }

        try (InputStream inputStream = file.getInputStream()) {

            byte[] header = inputStream.readNBytes(12);

            if (!hasValidSignature(header, contentType)) {
                throw new IllegalArgumentException(
                        "File content does not match its declared type"
                );
            }

        } catch (IOException exception) {
            throw new IllegalArgumentException(
                    "Unable to read uploaded file",
                    exception
            );
        }

        return mediaType;
    }

    private boolean hasValidSignature(
            byte[] header,
            String contentType
    ) {

        return switch (contentType) {

            case "image/jpeg" ->
                    header.length >= 3
                            && (header[0] & 0xFF) == 0xFF
                            && (header[1] & 0xFF) == 0xD8
                            && (header[2] & 0xFF) == 0xFF;

            case "image/png" ->
                    header.length >= 8
                            && (header[0] & 0xFF) == 0x89
                            && header[1] == 0x50
                            && header[2] == 0x4E
                            && header[3] == 0x47
                            && header[4] == 0x0D
                            && header[5] == 0x0A
                            && header[6] == 0x1A
                            && header[7] == 0x0A;

            case "image/webp" ->
                    header.length >= 12
                            && header[0] == 'R'
                            && header[1] == 'I'
                            && header[2] == 'F'
                            && header[3] == 'F'
                            && header[8] == 'W'
                            && header[9] == 'E'
                            && header[10] == 'B'
                            && header[11] == 'P';

            case "video/mp4" ->
                    header.length >= 12
                            && header[4] == 'f'
                            && header[5] == 't'
                            && header[6] == 'y'
                            && header[7] == 'p';

            case "video/webm" ->
                    header.length >= 4
                            && (header[0] & 0xFF) == 0x1A
                            && (header[1] & 0xFF) == 0x45
                            && (header[2] & 0xFF) == 0xDF
                            && (header[3] & 0xFF) == 0xA3;

            default -> false;
        };
    }
}
