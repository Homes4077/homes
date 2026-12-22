package com.homes.user.controller;

import com.homes.config.SecurityConfig;
import com.homes.security.jwt.JwtAuthenticationFilter;
import com.homes.security.jwt.JwtService;
import com.homes.user.dto.LoginRequest;
import com.homes.user.dto.MobileAuthResponse;
import com.homes.user.repository.UserRepository;
import com.homes.user.service.AuthService;
import com.homes.user.service.MobileAuthService;
import com.homes.user.service.PasswordResetService;
import com.homes.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import java.net.http.HttpRequest;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

/** Runs the real embedded HTTP server, controller mappings and security chain without a database. */
@SpringBootTest(
        classes = MobileAuthHttpIntegrationTest.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.port=0"
)
class MobileAuthHttpIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private MobileAuthService mobileAuthService;

    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void resetService() {
        reset(mobileAuthService);
    }

    @Test
    void mobileLoginEndpointAcceptsCredentialsAndSerializesTokens() throws Exception {
        when(mobileAuthService.login(any(LoginRequest.class))).thenReturn(
                new MobileAuthResponse("access-jwt", "opaque-refresh", "Bearer", 900));

        HttpResponse<String> response = post("/api/v1/auth/mobile/login",
                "{\"email\":\"person@example.com\",\"password\":\"Password123!\"}");

        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.body().contains("\"accessToken\":\"access-jwt\""));
        assertTrue(response.body().contains("\"refreshToken\":\"opaque-refresh\""));
        assertTrue(response.body().contains("\"expiresIn\":900"));
        verify(mobileAuthService).login(argThat(request ->
                "person@example.com".equals(request.getEmail())
                        && "Password123!".equals(request.getPassword())));
    }

    @Test
    void mobileRefreshEndpointAcceptsRefreshTokenAndReturnsRotatedCredentials() throws Exception {
        when(mobileAuthService.refresh("old-refresh")).thenReturn(
                new MobileAuthResponse("new-access", "new-refresh", "Bearer", 900));

        HttpResponse<String> response = post("/api/v1/auth/mobile/refresh",
                "{\"refreshToken\":\"old-refresh\"}");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"refreshToken\":\"new-refresh\""));
        verify(mobileAuthService).refresh("old-refresh");
    }

    @Test
    void mobileLogoutEndpointIsIdempotentAndReturnsNoContent() throws Exception {
        HttpResponse<String> response = post("/api/v1/auth/mobile/logout",
                "{\"refreshToken\":\"current-refresh\"}");

        assertEquals(204, response.statusCode());
        assertTrue(response.body().isEmpty());
        verify(mobileAuthService).logout("current-refresh");
    }

    private HttpResponse<String> post(String path, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration(exclude = {DataSourceAutoConfiguration.class, FlywayAutoConfiguration.class})
    @EnableWebMvc
    @EnableWebSecurity
    @Import({AuthController.class, SecurityConfig.class})
    static class TestApplication {
        @Bean UserService userService() { return mock(UserService.class); }
        @Bean AuthService authService() { return mock(AuthService.class); }
        @Bean PasswordResetService passwordResetService() { return mock(PasswordResetService.class); }
        @Bean MobileAuthService mobileAuthService() { return mock(MobileAuthService.class); }
        @Bean JwtService jwtService() { return mock(JwtService.class); }
        @Bean UserRepository userRepository() { return mock(UserRepository.class); }
        @Bean JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwtService, UserRepository users) {
            return new JwtAuthenticationFilter(jwtService, users);
        }
    }
}
