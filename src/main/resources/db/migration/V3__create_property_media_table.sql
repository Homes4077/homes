CREATE TABLE property_media (
                                id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                                property_id UUID NOT NULL
                                    REFERENCES properties(id) ON DELETE CASCADE,

                                media_type VARCHAR(10) NOT NULL
                                    CHECK (media_type IN ('IMAGE', 'VIDEO')),

                                storage_key VARCHAR(500) NOT NULL UNIQUE,

                                original_filename VARCHAR(255) NOT NULL,

                                content_type VARCHAR(100) NOT NULL,

                                file_size BIGINT NOT NULL
                                    CHECK (file_size > 0),

                                is_cover BOOLEAN NOT NULL DEFAULT FALSE,

                                display_order INTEGER NOT NULL DEFAULT 0
                                    CHECK (display_order >= 0),

                                created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX idx_property_media_one_cover
    ON property_media (property_id)
    WHERE is_cover = TRUE;

CREATE INDEX idx_property_media_property_id
    ON property_media (property_id);

ALTER TABLE property_media
    ADD CONSTRAINT chk_property_media_cover_is_image
        CHECK (is_cover = FALSE OR media_type = 'IMAGE');