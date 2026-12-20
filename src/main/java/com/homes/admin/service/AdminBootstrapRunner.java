package com.homes.admin.service;

import com.homes.user.model.Role;
import com.homes.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdminBootstrapRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${homes.admin.bootstrap-email:}")
    private String bootstrapEmail;

    @Value("${homes.admin.bootstrap-password:}")
    private String bootstrapPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (bootstrapEmail == null || bootstrapEmail.isBlank()) {
            log.info("Admin bootstrap is not configured.");
            return;
        }

        String email = bootstrapEmail.trim().toLowerCase(Locale.ROOT);
        var user = userRepository.findByEmail(email);

        if (user.isEmpty()) {
            log.warn("Bootstrap admin account not found. Register the account with this email and restart Homes.");
            return;
        }

        var account = user.get();
        var roles = userRepository.findRolesByUserId(account.getId());
        if (!roles.contains(Role.ADMIN.name())) {
            userRepository.assignRole(account.getId(), Role.ADMIN);
            log.info("ADMIN privileges successfully assigned to the bootstrap account.");
        } else {
            log.info("Bootstrap admin already has ADMIN privileges.");
        }

        if (bootstrapPassword != null && !bootstrapPassword.isBlank()) {
            int bytes = bootstrapPassword.getBytes(StandardCharsets.UTF_8).length;
            boolean validPassword = bootstrapPassword.length() >= 8
                    && bootstrapPassword.length() <= 64
                    && bootstrapPassword.matches("^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[^A-Za-z0-9\\s]).{8,64}$");
            if (!validPassword || bytes > 72) {
                throw new IllegalStateException("HOMES_ADMIN_PASSWORD must be 8 to 64 characters and contain a letter, a number and a special character.");
            }
            if (!passwordEncoder.matches(bootstrapPassword, account.getPasswordHash())) {
                int updated = userRepository.updatePasswordHash(
                        account.getId(), passwordEncoder.encode(bootstrapPassword)
                );
                if (updated != 1) {
                    throw new IllegalStateException("Could not update the bootstrap administrator password.");
                }
                log.warn("Bootstrap administrator password was updated from HOMES_ADMIN_PASSWORD. Remove that environment variable after confirming login.");
            } else {
                log.info("Bootstrap administrator password already matches the configured value.");
            }
        }
    }
}
