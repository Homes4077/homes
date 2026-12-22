package com.homes.user.service;

import com.homes.user.dto.ResetPasswordRequest;
import com.homes.user.model.User;
import com.homes.user.repository.PasswordResetRepository;
import com.homes.user.repository.MobileRefreshSessionRepository;
import com.homes.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordResetService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetRepository resetRepository;
    private final MobileRefreshSessionRepository mobileRefreshSessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${homes.public-base-url:http://localhost:8080}")
    private String publicBaseUrl;

    @Value("${homes.mail.from:}")
    private String fromAddress;

    public boolean isMailConfigured() {
        return mailSenderProvider.getIfAvailable() != null && fromAddress != null && !fromAddress.isBlank();
    }

    @Transactional
    public void requestReset(String rawEmail) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        var optionalUser = userRepository.findByEmail(email);
        if (optionalUser.isEmpty()) return;

        User user = optionalUser.get();
        if (!user.isActive() || !isMailConfigured() || resetRepository.hasRecentRequest(user.getId())) return;

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String tokenHash = sha256(rawToken);
        resetRepository.create(user.getId(), tokenHash);

        String baseUrl = publicBaseUrl.replaceAll("/+$", "");
        String resetUrl = baseUrl + "/reset-password.html?token=" + rawToken;
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(user.getEmail());
        message.setSubject("Reset your Homes password");
        message.setText("Hello " + user.getFirstName() + ",\n\n"
                + "We received a request to reset your Homes password. Use the secure link below within 30 minutes:\n\n"
                + resetUrl + "\n\n"
                + "If you did not request this change, you can ignore this email. Your password will remain unchanged.\n\n"
                + "Homes");

        try {
            mailSenderProvider.getObject().send(message);
        } catch (MailException exception) {
            resetRepository.markAllUsed(user.getId());
            log.error("Password reset email could not be delivered for user id {}", user.getId(), exception);
        }
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String password = request.getPassword();
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password cannot exceed 72 UTF-8 bytes.");
        }

        String tokenHash = sha256(request.getToken().trim());
        UUID userId = resetRepository.findValidUserIdForUpdate(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException(
                        "This password reset link is invalid or has expired. Request a new one."));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("This password reset link is no longer valid."));
        if (!user.isActive()) {
            throw new IllegalArgumentException("This account cannot reset its password. Contact Homes support.");
        }

        if (userRepository.updatePasswordHash(userId, passwordEncoder.encode(password)) != 1) {
            throw new IllegalArgumentException("The password could not be updated. Please request a new reset link.");
        }
        resetRepository.markAllUsed(userId);
        mobileRefreshSessionRepository.revokeAllForUser(userId);
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }
}
