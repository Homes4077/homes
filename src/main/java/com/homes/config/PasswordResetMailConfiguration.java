package com.homes.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

@Configuration
@ConditionalOnProperty(name = "homes.mail.enabled", havingValue = "true")
public class PasswordResetMailConfiguration {

    @Bean
    public JavaMailSender passwordResetMailSender(
            @Value("${homes.mail.host}") String host,
            @Value("${homes.mail.port:587}") int port,
            @Value("${homes.mail.username}") String username,
            @Value("${homes.mail.password}") String password
    ) {
        if (host.isBlank() || username.isBlank() || password.isBlank()) {
            throw new IllegalStateException("SMTP host, username and password are required when HOMES_MAIL_ENABLED=true.");
        }

        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(host);
        sender.setPort(port);
        sender.setUsername(username);
        sender.setPassword(password);
        sender.setDefaultEncoding("UTF-8");

        Properties properties = sender.getJavaMailProperties();
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.connectiontimeout", "5000");
        properties.put("mail.smtp.timeout", "5000");
        properties.put("mail.smtp.writetimeout", "5000");
        return sender;
    }
}
