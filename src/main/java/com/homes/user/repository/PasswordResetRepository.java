package com.homes.user.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PasswordResetRepository {
    private final JdbcTemplate jdbcTemplate;

    public boolean hasRecentRequest(UUID userId) {
        Boolean exists = jdbcTemplate.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM password_reset_tokens
                    WHERE user_id = ?
                      AND used_at IS NULL
                      AND created_at > CURRENT_TIMESTAMP - INTERVAL '60 seconds'
                )
                """, Boolean.class, userId);
        return Boolean.TRUE.equals(exists);
    }

    public void create(UUID userId, String tokenHash) {
        jdbcTemplate.update("""
                UPDATE password_reset_tokens
                SET used_at = CURRENT_TIMESTAMP
                WHERE user_id = ? AND used_at IS NULL
                """, userId);
        jdbcTemplate.update("""
                DELETE FROM password_reset_tokens
                WHERE expires_at < CURRENT_TIMESTAMP - INTERVAL '1 day'
                   OR used_at < CURRENT_TIMESTAMP - INTERVAL '1 day'
                """);
        jdbcTemplate.update("""
                INSERT INTO password_reset_tokens (user_id, token_hash, expires_at)
                VALUES (?, ?, CURRENT_TIMESTAMP + INTERVAL '30 minutes')
                """, userId, tokenHash);
    }

    public Optional<UUID> findValidUserIdForUpdate(String tokenHash) {
        try {
            UUID userId = jdbcTemplate.queryForObject("""
                    SELECT user_id
                    FROM password_reset_tokens
                    WHERE token_hash = ?
                      AND used_at IS NULL
                      AND expires_at > CURRENT_TIMESTAMP
                    FOR UPDATE
                    """, UUID.class, tokenHash);
            return Optional.ofNullable(userId);
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    public void markAllUsed(UUID userId) {
        jdbcTemplate.update("""
                UPDATE password_reset_tokens
                SET used_at = CURRENT_TIMESTAMP
                WHERE user_id = ? AND used_at IS NULL
                """, userId);
    }
}
