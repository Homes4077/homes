CREATE TABLE mobile_refresh_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
    token_hash CHAR(64) NOT NULL UNIQUE,
    previous_token_hash CHAR(64),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_used_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ
);

CREATE INDEX idx_mobile_refresh_sessions_user_created
    ON mobile_refresh_sessions(user_id, created_at DESC);

CREATE INDEX idx_mobile_refresh_sessions_expiry
    ON mobile_refresh_sessions(expires_at);

CREATE INDEX idx_mobile_refresh_sessions_revoked
    ON mobile_refresh_sessions(revoked_at, id)
    WHERE revoked_at IS NOT NULL;

CREATE INDEX idx_mobile_refresh_sessions_previous_hash
    ON mobile_refresh_sessions(previous_token_hash)
    WHERE previous_token_hash IS NOT NULL;
