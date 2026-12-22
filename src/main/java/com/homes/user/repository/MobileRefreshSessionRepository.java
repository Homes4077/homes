package com.homes.user.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class MobileRefreshSessionRepository {

    private final JdbcTemplate jdbcTemplate;

    public void create(UUID userId, String tokenHash, OffsetDateTime expiresAt) {
        jdbcTemplate.update("""
                INSERT INTO mobile_refresh_sessions (user_id, token_hash, expires_at)
                VALUES (?, ?, ?)
                """, userId, tokenHash, expiresAt);
    }

    /**
     * Replaces the presented credential in one PostgreSQL UPDATE. Under concurrent
     * requests, only the request that still matches the current hash can succeed.
     */
    public Optional<UUID> rotate(
            String currentTokenHash,
            String replacementTokenHash,
            OffsetDateTime expiresAt
    ) {
        List<UUID> userIds = jdbcTemplate.query("""
                UPDATE mobile_refresh_sessions AS s
                SET previous_token_hash = s.token_hash,
                    token_hash = ?,
                    last_used_at = CURRENT_TIMESTAMP,
                    expires_at = ?
                WHERE s.token_hash = ?
                  AND s.revoked_at IS NULL
                  AND s.expires_at > CURRENT_TIMESTAMP
                  AND EXISTS (
                      SELECT 1 FROM app_users AS account
                      WHERE account.id = s.user_id
                        AND account.is_active = TRUE
                  )
                RETURNING s.user_id
                """, (rs, rowNum) -> rs.getObject("user_id", UUID.class),
                replacementTokenHash, expiresAt, currentTokenHash);
        return userIds.stream().findFirst();
    }

    /** Revoke by either current or immediately previous hash, never for authentication. */
    public void revoke(String tokenHash) {
        jdbcTemplate.update("""
                UPDATE mobile_refresh_sessions
                SET revoked_at = CURRENT_TIMESTAMP
                WHERE revoked_at IS NULL
                  AND (token_hash = ? OR previous_token_hash = ?)
                """, tokenHash, tokenHash);
    }

    /** Revoke every outstanding session for an account in the caller's transaction. */
    public int revokeAllForUser(UUID userId) {
        return jdbcTemplate.update("""
                UPDATE mobile_refresh_sessions
                SET revoked_at = CURRENT_TIMESTAMP
                WHERE user_id = ? AND revoked_at IS NULL
                """, userId);
    }

    /** Delete at most batchSize revoked and batchSize expired records per invocation. */
    public int cleanupStale(int batchSize) {
        if (batchSize <= 0) {
            throw new IllegalArgumentException("Cleanup batch size must be positive");
        }
        int deletedRevoked = jdbcTemplate.update("""
                DELETE FROM mobile_refresh_sessions
                WHERE id IN (
                    SELECT id FROM mobile_refresh_sessions
                    WHERE revoked_at IS NOT NULL
                    ORDER BY revoked_at, id
                    LIMIT ?
                    FOR UPDATE SKIP LOCKED
                )
                """, batchSize);
        int deletedExpired = jdbcTemplate.update("""
                DELETE FROM mobile_refresh_sessions
                WHERE id IN (
                    SELECT id FROM mobile_refresh_sessions
                    WHERE revoked_at IS NULL AND expires_at <= CURRENT_TIMESTAMP
                    ORDER BY expires_at, id
                    LIMIT ?
                    FOR UPDATE SKIP LOCKED
                )
                """, batchSize);
        return deletedRevoked + deletedExpired;
    }
}
