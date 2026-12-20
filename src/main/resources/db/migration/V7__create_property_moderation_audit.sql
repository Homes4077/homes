CREATE TABLE property_moderation_audit (
                                           id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                                           property_id UUID NOT NULL,
                                           admin_id UUID NOT NULL,

                                           action VARCHAR(20) NOT NULL
                                               CHECK (action IN ('SUSPENDED', 'RESTORED')),

    reason VARCHAR(1000) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_moderation_audit_property
        FOREIGN KEY (property_id)
        REFERENCES properties(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_moderation_audit_admin
        FOREIGN KEY (admin_id)
        REFERENCES app_users(id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_moderation_audit_property
    ON property_moderation_audit(property_id, created_at DESC);

CREATE INDEX idx_moderation_audit_admin
    ON property_moderation_audit(admin_id);