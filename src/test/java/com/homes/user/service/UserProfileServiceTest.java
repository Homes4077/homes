package com.homes.user.service;

import com.homes.user.dto.ChangePasswordRequest;
import com.homes.user.model.User;
import com.homes.user.repository.MobileRefreshSessionRepository;
import com.homes.user.repository.PasswordResetRepository;
import com.homes.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UserProfileServiceTest {
    private static final UUID USER_ID = UUID.fromString("a15abc08-f4a1-48e9-865e-826e39d6bd63");
    private UserRepository users;
    private PasswordResetRepository resetTokens;
    private MobileRefreshSessionRepository sessions;
    private PasswordEncoder encoder;
    private UserProfileService service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        resetTokens = mock(PasswordResetRepository.class);
        sessions = mock(MobileRefreshSessionRepository.class);
        encoder = mock(PasswordEncoder.class);
        service = new UserProfileService(users, resetTokens, sessions, encoder);
        User user = new User();
        user.setId(USER_ID);
        user.setActive(true);
        user.setPasswordHash("old-hash");
        when(users.findById(USER_ID)).thenReturn(Optional.of(user));
        when(encoder.matches("Current1!", "old-hash")).thenReturn(true);
        when(encoder.matches("Newpass1!", "old-hash")).thenReturn(false);
        when(encoder.encode("Newpass1!")).thenReturn("new-hash");
        when(users.updatePasswordHash(USER_ID, "new-hash")).thenReturn(1);
    }

    @Test
    void successfulPasswordChangeRevokesAllMobileRefreshSessions() {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("Current1!");
        request.setNewPassword("Newpass1!");

        service.changePassword(USER_ID, request);

        verify(users).updatePasswordHash(USER_ID, "new-hash");
        verify(resetTokens).markAllUsed(USER_ID);
        verify(sessions).revokeAllForUser(USER_ID);
    }

    @Test
    void failedPasswordUpdateDoesNotRevokeMobileSessions() {
        when(users.updatePasswordHash(USER_ID, "new-hash")).thenReturn(0);
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("Current1!");
        request.setNewPassword("Newpass1!");

        assertThrows(RuntimeException.class, () -> service.changePassword(USER_ID, request));
        verify(sessions, never()).revokeAllForUser(any());
    }
}
