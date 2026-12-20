package com.homes.config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;
@RestController
@RequestMapping("/api/v1/public-config")
public class PublicConfigController {
    @Value("${homes.geoapify.api-key:}")
    private String geoapifyApiKey;
    @GetMapping
    public Map<String, String> getPublicConfig() {
        return Map.of("geoapifyApiKey", geoapifyApiKey);
    }
}
