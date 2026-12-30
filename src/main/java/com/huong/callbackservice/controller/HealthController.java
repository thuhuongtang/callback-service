package com.huong.callbackservice.controller;
import com.huong.callbackservice.config.SecurityConfig;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@Import(SecurityConfig.class)
public class HealthController {
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
                "status","UP",
                "timestamp", Instant.now().toString()
        );
    }
}
