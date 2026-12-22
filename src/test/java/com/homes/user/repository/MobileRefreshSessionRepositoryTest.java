package com.homes.user.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MobileRefreshSessionRepositoryTest {
    private static final UUID USER_ID = UUID.fromString("a15abc08-f4a1-48e9-865e-826e39d6bd63");
    private JdbcTemplate jdbc;
    private MobileRefreshSessionRepository repository;

    @BeforeEach
    void setUp() {
        jdbc = mock(JdbcTemplate.class);
        repository = new MobileRefreshSessionRepository(jdbc);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void rotationPersistsPriorHashSlidesExpiryAndAuthorizesOnlyCurrentHash() {
        doReturn(List.of(USER_ID)).when(jdbc).query(anyString(), any(RowMapper.class), any(Object[].class));
        OffsetDateTime renewedExpiry = OffsetDateTime.now().plusDays(90);

        assertEquals(Optional.of(USER_ID),
                repository.rotate("current-hash", "replacement-hash", renewedExpiry));

        org.mockito.ArgumentCaptor<String> sql = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.ArgumentCaptor<Object[]> arguments = org.mockito.ArgumentCaptor.forClass(Object[].class);
        verify(jdbc).query(sql.capture(), any(RowMapper.class), arguments.capture());
        String statement = sql.getValue().toLowerCase();
        assertTrue(statement.contains("set previous_token_hash = s.token_hash"));
        assertTrue(statement.contains("expires_at = ?"));
        assertTrue(statement.contains("where s.token_hash = ?"));
        assertEquals("replacement-hash", arguments.getValue()[0]);
        assertEquals(renewedExpiry, arguments.getValue()[1]);
        assertEquals("current-hash", arguments.getValue()[2]);
        assertFalse(statement.contains("previous_token_hash = ?"),
                "the previous hash must never authorize another refresh");
    }

    @Test
    void logoutRevokesUsingCurrentOrPersistedPreviousHashInOneUpdate() {
        repository.revoke("presented-hash");

        org.mockito.ArgumentCaptor<String> sql = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(jdbc).update(sql.capture(), eq("presented-hash"), eq("presented-hash"));
        String statement = sql.getValue().toLowerCase();
        assertTrue(statement.contains("set revoked_at = current_timestamp"));
        assertTrue(statement.contains("token_hash = ? or previous_token_hash = ?"));
    }

    @Test
    void accountRevocationUpdatesAllUnrevokedSessions() {
        repository.revokeAllForUser(USER_ID);

        org.mockito.ArgumentCaptor<String> sql = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(jdbc).update(sql.capture(), eq(USER_ID));
        assertTrue(sql.getValue().toLowerCase().contains("where user_id = ? and revoked_at is null"));
    }

    @Test
    void staleCleanupUsesSeparateBoundedDeletesAndRejectsInvalidBatch() {
        assertEquals(0, repository.cleanupStale(7));
        org.mockito.ArgumentCaptor<String> sql = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(jdbc, times(2)).update(sql.capture(), eq(7));
        List<String> statements = sql.getAllValues().stream().map(String::toLowerCase).toList();
        assertTrue(statements.get(0).contains("where revoked_at is not null"));
        assertTrue(statements.get(1).contains("where revoked_at is null and expires_at <= current_timestamp"));
        statements.forEach(statement -> {
            assertTrue(statement.contains("limit ?"));
            assertTrue(statement.contains("for update skip locked"));
        });

        assertThrows(IllegalArgumentException.class, () -> repository.cleanupStale(0));
        verify(jdbc, times(2)).update(anyString(), eq(7));
    }
}
