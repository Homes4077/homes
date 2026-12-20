
ALTER TABLE property_media
    ADD COLUMN deletion_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN deletion_requested_at TIMESTAMPTZ,
    ADD COLUMN deletion_attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN last_deletion_error VARCHAR(1000);

ALTER TABLE property_media
    ADD CONSTRAINT chk_property_media_deletion_status
        CHECK (
            deletion_status IN ('ACTIVE', 'PENDING_DELETION')
            );

ALTER TABLE property_media
    ADD CONSTRAINT chk_property_media_deletion_attempts
        CHECK (deletion_attempts >= 0);

CREATE INDEX idx_property_media_pending_deletion
    ON property_media (deletion_requested_at)
    WHERE deletion_status = 'PENDING_DELETION';
ALTER TABLE property_media
    ADD CONSTRAINT chk_property_media_deletion_requested_at
        CHECK (
            deletion_status = 'ACTIVE'
                OR deletion_requested_at IS NOT NULL
            );