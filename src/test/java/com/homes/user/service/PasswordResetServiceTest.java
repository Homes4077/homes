package com.homes.user.service;

import com.homes.user.dto.ResetPasswordRequest;
import com.homes.user.model.User;
import com.homes.user.repository.MobileRefreshSessionRepository;
import com.homes.user.repository.PasswordResetRepository;
import com.homes.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class PasswordResetServiceTest {
    private static final UUID USER_ID = UUID.fromString("a15abc08-f4a1-48e9-865e-826e39d6bd63");
    private UserRepository users;
    private PasswordResetRepository resetTokens;
    private MobileRefreshSessionRepository sessions;
    private PasswordEncoder encoder;
    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        resetTokens = mock(PasswordResetRepository.class);
        sessions = mock(MobileRefreshSessionRepository.class);
        encoder = mock(PasswordEncoder.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<org.springframework.mail.javamail.JavaMailSender> mailProvider = mock(ObjectProvider.class);
        service = new PasswordResetService(users, resetTokens, sessions, encoder, mailProvider);
        when(resetTokens.findValidUserIdForUpdate(hash("reset-token"))).thenReturn(Optional.of(USER_ID));
        User user = new User();
        user.setId(USER_ID);
        user.setActive(true);
        when(users.findById(USER_ID)).thenReturn(Optional.of(user));
        when(encoder.encode("Newpass1!")).thenReturn("new-hash");
        when(users.updatePasswordHash(USER_ID, "new-hash")).thenReturn(1);
    }

    @Test
    void successfulPasswordResetRevokesAllMobileRefreshSessions() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken("reset-token");
        request.setPassword("Newpass1!");

        service.resetPassword(request);

        verify(users).updatePasswordHash(USER_ID, "new-hash");
        verify(resetTokens).markAllUsed(USER_ID);
        verify(sessions).revokeAllForUser(USER_ID);
    }

    @Test
    void failedPasswordResetDoesNotRevokeMobileSessions() {
        when(users.updatePasswordHash(USER_ID, "new-hash")).thenReturn(0);
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken("reset-token");
        request.setPassword("Newpass1!");

        assertThrows(IllegalArgumentException.class, () -> service.resetPassword(request));
        verify(sessions, never()).revokeAllForUser(any());
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception impossible) {
            throw new AssertionError(impossible);
        }
    }
}
