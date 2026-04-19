package com.openbanking.platform.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final AuthProperties authProperties;
    private final SecretKey signingKey;

    public JwtService(AuthProperties authProperties) {
        this.authProperties = authProperties;
        byte[] secretBytes = Base64.getEncoder().encode(authProperties.jwt().secret().getBytes(StandardCharsets.UTF_8));
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(new String(secretBytes, StandardCharsets.UTF_8)));
    }

    public String generateAccessToken(
            UUID userId,
            UUID tenantId,
            String username,
            String clientId,
            List<String> scopes,
            List<String> roles
    ) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(authProperties.jwt().accessTokenTtlSeconds());

        var builder = Jwts.builder()
                .subject(userId.toString())
                .issuer(authProperties.jwt().issuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .claim("tenant_id", tenantId.toString())
                .claim("scopes", scopes)
                .claim("roles", roles)
                .claim("username", username);

        if (clientId != null && !clientId.isBlank()) {
            builder.claim("client_id", clientId);
        }

        return builder.signWith(signingKey).compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isTokenValid(String token) {
        try {
            Claims claims = parseClaims(token);
            return claims.getExpiration() != null && claims.getExpiration().after(new Date());
        } catch (RuntimeException exception) {
            return false;
        }
    }

    public OffsetDateTime resolveAccessTokenExpiry() {
        return OffsetDateTime.now(ZoneOffset.UTC).plusSeconds(authProperties.jwt().accessTokenTtlSeconds());
    }

    public OffsetDateTime resolveRefreshTokenExpiry() {
        return OffsetDateTime.now(ZoneOffset.UTC).plusSeconds(authProperties.jwt().refreshTokenTtlSeconds());
    }
}
