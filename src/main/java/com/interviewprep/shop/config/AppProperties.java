package com.interviewprep.shop.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Type-safe binding of `app.*` properties from application.yml.
 *
 * Spring Boot 3 uses constructor binding by default for records — no @ConstructorBinding needed.
 * Relaxed binding works automatically: jwt-ttl-seconds / jwtTtlSeconds / APP_JWT_TTL_SECONDS all bind.
 */
@ConfigurationProperties(prefix = "app")
@Validated
public record AppProperties(@Valid Jwt jwt, @Valid Bootstrap bootstrap) {

    public record Jwt(
            @NotBlank String secret,
            @Positive long ttlSeconds,
            @NotBlank String issuer
    ) {
        public Duration ttl() {
            return Duration.ofSeconds(ttlSeconds);
        }
    }

    public record Bootstrap(boolean seedData) {}
}
