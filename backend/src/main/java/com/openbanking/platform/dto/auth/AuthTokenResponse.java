package com.openbanking.platform.dto.auth;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.Builder;

@Builder
public record AuthTokenResponse(
        UUID userId,
        UUID tenantId,
        String username,
        String clientId,
        List<String> scopes,
        List<String> roles,
        String tokenType,
        String accessToken,
        String refreshToken,
        OffsetDateTime accessTokenExpiresAt,
        OffsetDateTime refreshTokenExpiresAt
) {
}
