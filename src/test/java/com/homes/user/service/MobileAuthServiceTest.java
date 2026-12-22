package com.homes.user.service;

import com.homes.common.exception.InvalidCredentialsException;
import com.homes.security.jwt.JwtService;
import com.homes.user.dto.LoginRequest;
import com.homes.user.dto.MobileAuthResponse;
import com.homes.user.model.User;
import com.homes.user.repository.MobileRefreshSessionRepository;
import com.homes.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MobileAuthServiceTest {

    private static final UUID USER_ID = UUID.fromString("a15abc08-f4a1-48e9-865e-826e39d6bd63");

    private UserRepository userRepository;
    private MobileRefreshSessionRepository sessionRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private MobileAuthService service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        sessionRepository = mock(MobileRefreshSessionRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtService = mock(JwtService.class);
        service = new MobileAuthService(userRepository, sessionRepository, passwordEncoder, jwtService);
        ReflectionTestUtils.setField(service, "refreshTokenExpiration", Duration.ofDays(90));
        when(jwtService.generateAccessToken(USER_ID)).thenReturn("signed-short-lived-access");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);
    }

    @Test
    void mobileLoginReturnsOpaqueRefreshTokenAndStoresOnlyItsHash() throws Exception {
        User user = activeUser();
        when(userRepository.findByEmail("person@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("correct horse", "password-hash")).thenReturn(true);

        LoginRequest request = new LoginRequest();
        request.setEmail("  PERSON@example.com ");
        request.setPassword("correct horse");

        MobileAuthResponse response = service.login(request);

        assertEquals("signed-short-lived-access", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(900L, response.getExpiresIn());
        assertTrue(Pattern.matches("[A-Za-z0-9_-]{43}", response.getRefreshToken()));
        assertNotEquals(response.getRefreshToken(), hash(response.getRefreshToken()));
        verify(sessionRepository).create(eq(USER_ID), eq(hash(response.getRefreshToken())), any(OffsetDateTime.class));
        verify(sessionRepository).cleanupStale(100);
        verify(userRepository).findByEmail("person@example.com");
    }

    @Test
    void refreshRotatesCredentialAndIssuesNewAccessToken() throws Exception {
        String previous = "existing-client-secret";
        when(sessionRepository.rotate(eq(hash(previous)), anyString(), any(OffsetDateTime.class)))
                .thenReturn(Optional.of(USER_ID));

        MobileAuthResponse response = service.refresh(previous);

        assertEquals("signed-short-lived-access", response.getAccessToken());
        assertNotEquals(previous, response.getRefreshToken());
        verify(sessionRepository).rotate(eq(hash(previous)), eq(hash(response.getRefreshToken())),
                any(OffsetDateTime.class));
    }

    @Test
    void replayedOrRevokedRefreshTokenIsRejected() throws Exception {
        when(sessionRepository.rotate(anyString(), anyString(), any(OffsetDateTime.class)))
                .thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> service.refresh("already-used"));
    }

    @Test
    void logoutRevokesByHashWithoutRevealingWhetherTokenExisted() throws Exception {
        service.logout("client-refresh-token");
        verify(sessionRepository).revoke(hash("client-refresh-token"));
    }

    private static User activeUser() {
        User user = new User();
        user.setId(USER_ID);
        user.setEmail("person@example.com");
        user.setPasswordHash("password-hash");
        user.setActive(true);
        return user;
    }

    private static String hash(String token) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}
