package com.homes.user.service;

import com.homes.common.exception.InvalidCredentialsException;
import com.homes.security.jwt.JwtService;
import com.homes.user.dto.AuthResponse;
import com.homes.user.dto.LoginRequest;
import com.homes.user.model.User;
import com.homes.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse login(LoginRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException(
                        "Invalid email or password."
                ));

        boolean passwordMatches = passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash()
        );

        if (!user.isActive() || !passwordMatches) {
            throw new InvalidCredentialsException(
                    "Invalid email or password."
            );
        }

        String accessToken = jwtService.generateAccessToken(user.getId());

        return new AuthResponse(
                accessToken,
                "Bearer",
                jwtService.getAccessTokenExpirationSeconds()
        );
    }
}