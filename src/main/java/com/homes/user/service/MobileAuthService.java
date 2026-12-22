package com.homes.user.service;

import com.homes.common.exception.InvalidCredentialsException;
import com.homes.security.jwt.JwtService;
import com.homes.user.dto.LoginRequest;
import com.homes.user.dto.MobileAuthResponse;
import com.homes.user.model.User;
import com.homes.user.repository.MobileRefreshSessionRepository;
import com.homes.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MobileAuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int REFRESH_TOKEN_BYTES = 32;
    private static final int CLEANUP_BATCH_SIZE = 100;

    private final UserRepository userRepository;
    private final MobileRefreshSessionRepository refreshSessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${homes.auth.mobile-refresh-token-expiration:365d}")
    private Duration refreshTokenExpiration;

    @Transactional
    public MobileAuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password."));

        boolean passwordMatches = passwordEncoder.matches(
                request.getPassword(), user.getPasswordHash());
        if (!user.isActive() || !passwordMatches) {
            throw new InvalidCredentialsException("Invalid email or password.");
        }

        refreshSessionRepository.cleanupStale(CLEANUP_BATCH_SIZE);
        String refreshToken = newRefreshToken();
        OffsetDateTime expiresAt = OffsetDateTime.now(ZoneOffset.UTC)
                .plus(requirePositiveExpiration());
        refreshSessionRepository.create(user.getId(), hashToken(refreshToken), expiresAt);
        return credentials(user.getId(), refreshToken);
    }

    @Transactional
    public MobileAuthResponse refresh(String refreshToken) {
        String replacement = newRefreshToken();
        OffsetDateTime expiresAt = OffsetDateTime.now(ZoneOffset.UTC)
                .plus(requirePositiveExpiration());
        UUID userId = refreshSessionRepository
                .rotate(hashToken(refreshToken), hashToken(replacement), expiresAt)
                .orElseThrow(MobileAuthService::invalidRefreshToken);
        return credentials(userId, replacement);
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshSessionRepository.revoke(hashToken(refreshToken));
    }

    private MobileAuthResponse credentials(UUID userId, String refreshToken) {
        return new MobileAuthResponse(
                jwtService.generateAccessToken(userId),
                refreshToken,
                "Bearer",
                jwtService.getAccessTokenExpirationSeconds());
    }

    private Duration requirePositiveExpiration() {
        if (refreshTokenExpiration == null
                || refreshTokenExpiration.isZero()
                || refreshTokenExpiration.isNegative()) {
            throw new IllegalStateException(
                    "Mobile refresh token expiration must be positive");
        }
        return refreshTokenExpiration;
    }

    private static String newRefreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static InvalidCredentialsException invalidRefreshToken() {
        return new InvalidCredentialsException("Invalid or expired refresh token.");
    }
}
