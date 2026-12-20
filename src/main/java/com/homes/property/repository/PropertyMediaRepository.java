package com.homes.property.repository;

import com.homes.property.model.MediaType;
import com.homes.property.model.PropertyMedia;
import com.homes.property.model.MediaDeletionStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PropertyMediaRepository {

    private final JdbcTemplate jdbcTemplate;

    public PropertyMedia save(PropertyMedia media) {

        String sql = """
            INSERT INTO property_media (
                property_id,
                media_type,
                storage_key,
                media_url,
                original_filename,
                content_type,
                file_size,
                is_cover,
                display_order
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id, created_at
            """;

        return jdbcTemplate.queryForObject(
                sql,
                (rs, rowNum) -> {
                    media.setId(rs.getObject("id", UUID.class));
                    media.setCreatedAt(
                            rs.getObject(
                                    "created_at",
                                    java.time.OffsetDateTime.class
                            )
                    );
                    return media;
                },
                media.getPropertyId(),
                media.getMediaType().name(),
                media.getStorageKey(),
                media.getMediaUrl(),
                media.getOriginalFilename(),
                media.getContentType(),
                media.getFileSize(),
                media.isCover(),
                media.getDisplayOrder()
        );
    }

    public List<PropertyMedia> findByPropertyId(UUID propertyId) {

        String sql = """
            SELECT *
            FROM property_media
            WHERE property_id = ?
              AND deletion_status = 'ACTIVE'
            ORDER BY display_order ASC, created_at ASC
            """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapPropertyMedia(rs),
                propertyId
        );
    }
    public Optional<PropertyMedia> findByIdAndPropertyId(
            UUID mediaId,
            UUID propertyId
    ) {

        String sql = """
            SELECT *
            FROM property_media
            WHERE id = ?
              AND property_id = ?
              AND deletion_status = 'ACTIVE'
            """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapPropertyMedia(rs),
                mediaId,
                propertyId
        ).stream().findFirst();
    }
    public boolean deleteByIdAndPropertyId(
            UUID mediaId,
            UUID propertyId
    ) {
        String sql = """
        DELETE FROM property_media
        WHERE id = ?
          AND property_id = ?
          AND deletion_status = 'PENDING_DELETION'
        """;

        return jdbcTemplate.update(sql, mediaId, propertyId) > 0;
    }
    public void clearCoverImage(UUID propertyId) {

        String sql = """
            UPDATE property_media
            SET is_cover = FALSE
            WHERE property_id = ?
              AND is_cover = TRUE
            """;

        jdbcTemplate.update(sql, propertyId);
    }
    public boolean setCoverImage(UUID mediaId, UUID propertyId) {

        String sql = """
            UPDATE property_media
            SET is_cover = TRUE
            WHERE id = ?
              AND property_id = ?
              AND media_type = 'IMAGE'
              AND deletion_status = 'ACTIVE'
            """;

        return jdbcTemplate.update(sql, mediaId, propertyId) > 0;
    }
    public boolean updateDisplayOrder(
            UUID mediaId,
            UUID propertyId,
            int displayOrder
    ) {
        String sql = """
            UPDATE property_media
            SET display_order = ?
            WHERE id = ?
              AND property_id = ?
              AND ? >= 0
               AND deletion_status = 'ACTIVE'
            """;

        return jdbcTemplate.update(
                sql,
                displayOrder,
                mediaId,
                propertyId,
                displayOrder
        ) > 0;
    }
    public boolean markForDeletion(UUID mediaId, UUID propertyId) {

        String sql = """
        UPDATE property_media
        SET deletion_status = 'PENDING_DELETION',
            deletion_requested_at = CURRENT_TIMESTAMP,
            deletion_attempts = 0,
            last_deletion_error = NULL,
            is_cover = FALSE
        WHERE id = ?
          AND property_id = ?
          AND deletion_status = 'ACTIVE'
        """;

        return jdbcTemplate.update(sql, mediaId, propertyId) > 0;
    }
    private PropertyMedia mapPropertyMedia(
            java.sql.ResultSet rs
    ) throws java.sql.SQLException {

        PropertyMedia media = new PropertyMedia();

        media.setId(rs.getObject("id", UUID.class));
        media.setPropertyId(rs.getObject("property_id", UUID.class));
        media.setMediaType(
                MediaType.valueOf(rs.getString("media_type"))
        );
        media.setStorageKey(rs.getString("storage_key"));
        media.setMediaUrl(rs.getString("media_url"));
        media.setOriginalFilename(rs.getString("original_filename"));
        media.setContentType(rs.getString("content_type"));
        media.setFileSize(rs.getLong("file_size"));
        media.setCover(rs.getBoolean("is_cover"));
        media.setDisplayOrder(rs.getInt("display_order"));
        media.setCreatedAt(
                rs.getObject("created_at", java.time.OffsetDateTime.class)
        );
        media.setDeletionStatus(
                MediaDeletionStatus.valueOf(rs.getString("deletion_status"))
        );
        media.setDeletionRequestedAt(
                rs.getObject(
                        "deletion_requested_at",
                        java.time.OffsetDateTime.class
                )
        );
        media.setDeletionAttempts(rs.getInt("deletion_attempts"));
        media.setLastDeletionError(rs.getString("last_deletion_error"));

        return media;
    }
    public boolean recordDeletionFailure(UUID mediaId) {
        String sql = """
        UPDATE property_media
        SET deletion_attempts = deletion_attempts + 1,
            last_deletion_error = ?
        WHERE id = ?
          AND deletion_status = 'PENDING_DELETION'
        """;

        String safeMessage = "Cloudinary deletion failed";

        return jdbcTemplate.update(sql, safeMessage, mediaId) > 0;
    }
    public List<PropertyMedia> findPendingDeletions(int limit) {
        if (limit < 1 || limit > 100) {
            throw new IllegalArgumentException(
                    "Limit must be between 1 and 100"
            );
        }
        String sql = """
    SELECT *
    FROM property_media
    WHERE deletion_status = 'PENDING_DELETION'
      AND deletion_attempts < 10
    ORDER BY deletion_requested_at ASC
    LIMIT ?
    """;
        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapPropertyMedia(rs),
                limit
        );
    }

}