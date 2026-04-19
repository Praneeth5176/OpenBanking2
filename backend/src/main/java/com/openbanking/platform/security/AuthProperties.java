package com.openbanking.platform.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "platform.auth")
public record AuthProperties(
        @Min(1) int maxFailedLoginAttempts,
        @Min(1) int lockDurationMinutes,
        @Valid Jwt jwt
) {

    public record Jwt(
            @NotBlank String issuer,
            @NotBlank String secret,
            @Min(60) long accessTokenTtlSeconds,
            @Min(300) long refreshTokenTtlSeconds
    ) {
    }
}
