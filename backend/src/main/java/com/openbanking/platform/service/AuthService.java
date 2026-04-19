package com.openbanking.platform.service;

import com.openbanking.platform.dto.auth.AuthTokenResponse;
import com.openbanking.platform.dto.auth.LoginRequest;
import com.openbanking.platform.dto.auth.LogoutRequest;
import com.openbanking.platform.dto.auth.LogoutResponse;
import com.openbanking.platform.dto.auth.RefreshTokenRequest;
import com.openbanking.platform.entity.OAuthClient;
import com.openbanking.platform.entity.RefreshToken;
import com.openbanking.platform.entity.UserCredential;
import com.openbanking.platform.entity.enums.OAuthClientStatus;
import com.openbanking.platform.entity.enums.UserCredentialStatus;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.exception.UnauthorizedException;
import com.openbanking.platform.repository.OAuthClientRepository;
import com.openbanking.platform.repository.RefreshTokenRepository;
import com.openbanking.platform.repository.UserCredentialRepository;
import com.openbanking.platform.security.AuthProperties;
import com.openbanking.platform.security.JwtService;
import com.openbanking.platform.security.PasswordHashService;
import com.openbanking.platform.util.JsonArrayUtil;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserCredentialRepository userCredentialRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final OAuthClientRepository oAuthClientRepository;
    private final PasswordHashService passwordHashService;
    private final JwtService jwtService;
    private final AuthProperties authProperties;
    private final JsonArrayUtil jsonArrayUtil;
    private final MetricsService metricsService;

    public AuthService(
            UserCredentialRepository userCredentialRepository,
            RefreshTokenRepository refreshTokenRepository,
            OAuthClientRepository oAuthClientRepository,
            PasswordHashService passwordHashService,
            JwtService jwtService,
            AuthProperties authProperties,
            JsonArrayUtil jsonArrayUtil,
            MetricsService metricsService
    ) {
        this.userCredentialRepository = userCredentialRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.oAuthClientRepository = oAuthClientRepository;
        this.passwordHashService = passwordHashService;
        this.jwtService = jwtService;
        this.authProperties = authProperties;
        this.jsonArrayUtil = jsonArrayUtil;
        this.metricsService = metricsService;
    }

    @Transactional
    public AuthTokenResponse login(LoginRequest request, String ipAddress, String userAgent) {
        UserCredential userCredential = userCredentialRepository.findByTenantIdAndIdentifier(
                        request.tenantId(),
                        request.usernameOrEmail()
                )
                .orElseThrow(() -> new UnauthorizedException("Invalid username/email or password."));

        ensureUserEligibleForAuthentication(userCredential);

        if (!passwordHashService.matches(request.password(), userCredential.getPasswordHash())) {
            handleFailedLogin(userCredential);
            metricsService.recordAuthFailure("INVALID_PASSWORD");
            throw new UnauthorizedException("Invalid username/email or password.");
        }

        OAuthClient oAuthClient = resolveClient(request.tenantId(), request.clientId());
        resetSuccessfulLoginState(userCredential);

        List<String> roles = jsonArrayUtil.toStringList(userCredential.getRoles());
        List<String> scopes = jsonArrayUtil.toStringList(userCredential.getScopes());
        String clientId = oAuthClient == null ? null : oAuthClient.getClientId();
        String accessToken = jwtService.generateAccessToken(
                userCredential.getId(),
                userCredential.getTenantId(),
                userCredential.getUsername(),
                clientId,
                scopes,
                roles
        );

        String rawRefreshToken = generateRefreshToken();
        OffsetDateTime refreshExpiry = jwtService.resolveRefreshTokenExpiry();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setTenantId(userCredential.getTenantId());
        refreshToken.setUserCredentialId(userCredential.getId());
        refreshToken.setTokenHash(hashToken(rawRefreshToken));
        refreshToken.setExpiresAt(refreshExpiry);
        refreshToken.setIpAddress(ipAddress);
        refreshToken.setUserAgent(userAgent);
        refreshToken.setCreatedBy(userCredential.getUsername());
        refreshToken.setUpdatedBy(userCredential.getUsername());
        refreshTokenRepository.save(refreshToken);

        return buildResponse(userCredential, clientId, scopes, roles, accessToken, rawRefreshToken, refreshExpiry);
    }

    @Transactional
    public AuthTokenResponse refresh(RefreshTokenRequest request, String ipAddress, String userAgent) {
        RefreshToken storedToken = refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(hashToken(request.refreshToken()))
                .orElseThrow(() -> new UnauthorizedException("Refresh token is invalid or expired."));

        if (storedToken.getExpiresAt().isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
            revokeToken(storedToken, "system");
            throw new UnauthorizedException("Refresh token is invalid or expired.");
        }

        UserCredential userCredential = userCredentialRepository.findById(storedToken.getUserCredentialId())
                .orElseThrow(() -> new ResourceNotFoundException("User associated with the refresh token was not found."));

        ensureUserEligibleForAuthentication(userCredential);
        revokeToken(storedToken, userCredential.getUsername());

        List<String> roles = jsonArrayUtil.toStringList(userCredential.getRoles());
        List<String> scopes = jsonArrayUtil.toStringList(userCredential.getScopes());
        String accessToken = jwtService.generateAccessToken(
                userCredential.getId(),
                userCredential.getTenantId(),
                userCredential.getUsername(),
                null,
                scopes,
                roles
        );

        String rotatedRefreshToken = generateRefreshToken();
        OffsetDateTime refreshExpiry = jwtService.resolveRefreshTokenExpiry();

        RefreshToken nextToken = new RefreshToken();
        nextToken.setTenantId(userCredential.getTenantId());
        nextToken.setUserCredentialId(userCredential.getId());
        nextToken.setTokenHash(hashToken(rotatedRefreshToken));
        nextToken.setExpiresAt(refreshExpiry);
        nextToken.setIpAddress(ipAddress);
        nextToken.setUserAgent(userAgent);
        nextToken.setCreatedBy(userCredential.getUsername());
        nextToken.setUpdatedBy(userCredential.getUsername());
        refreshTokenRepository.save(nextToken);

        return buildResponse(userCredential, null, scopes, roles, accessToken, rotatedRefreshToken, refreshExpiry);
    }

    @Transactional
    public LogoutResponse logout(LogoutRequest request) {
        return refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(hashToken(request.refreshToken()))
                .map(token -> {
                    revokeToken(token, "logout");
                    return LogoutResponse.builder().revoked(true).build();
                })
                .orElseGet(() -> LogoutResponse.builder().revoked(false).build());
    }

    private void ensureUserEligibleForAuthentication(UserCredential userCredential) {
        if (userCredential.getLockedUntil() != null
                && userCredential.getLockedUntil().isAfter(OffsetDateTime.now(ZoneOffset.UTC))) {
            throw new UnauthorizedException("User account is temporarily locked.");
        }

        if (userCredential.getStatus() == UserCredentialStatus.LOCKED
                && userCredential.getLockedUntil() != null
                && userCredential.getLockedUntil().isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
            userCredential.setStatus(UserCredentialStatus.ACTIVE);
            userCredential.setLockedUntil(null);
            userCredential.setFailedLoginAttempts(0);
        }

        if (userCredential.getStatus() != UserCredentialStatus.ACTIVE) {
            throw new UnauthorizedException("User account is not active.");
        }
    }

    private OAuthClient resolveClient(UUID tenantId, String clientId) {
        if (clientId == null || clientId.isBlank()) {
            return null;
        }

        OAuthClient oAuthClient = oAuthClientRepository.findByTenantIdAndClientId(tenantId, clientId)
                .orElseThrow(() -> new UnauthorizedException("Client is not valid for this tenant."));

        if (oAuthClient.getStatus() != OAuthClientStatus.ACTIVE) {
            throw new UnauthorizedException("Client is not active.");
        }

        return oAuthClient;
    }

    private void handleFailedLogin(UserCredential userCredential) {
        int attempts = userCredential.getFailedLoginAttempts() == null ? 0 : userCredential.getFailedLoginAttempts();
        attempts += 1;
        userCredential.setFailedLoginAttempts(attempts);
        userCredential.setUpdatedBy(userCredential.getUsername());

        if (attempts >= authProperties.maxFailedLoginAttempts()) {
            userCredential.setStatus(UserCredentialStatus.LOCKED);
            userCredential.setLockedUntil(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(authProperties.lockDurationMinutes()));
        }

        userCredentialRepository.save(userCredential);
    }

    private void resetSuccessfulLoginState(UserCredential userCredential) {
        userCredential.setFailedLoginAttempts(0);
        userCredential.setLockedUntil(null);
        userCredential.setStatus(UserCredentialStatus.ACTIVE);
        userCredential.setLastLoginAt(OffsetDateTime.now(ZoneOffset.UTC));
        userCredential.setUpdatedBy(userCredential.getUsername());
        userCredentialRepository.save(userCredential);
    }

    private AuthTokenResponse buildResponse(
            UserCredential userCredential,
            String clientId,
            List<String> scopes,
            List<String> roles,
            String accessToken,
            String refreshToken,
            OffsetDateTime refreshExpiry
    ) {
        return AuthTokenResponse.builder()
                .userId(userCredential.getId())
                .tenantId(userCredential.getTenantId())
                .username(userCredential.getUsername())
                .clientId(clientId)
                .scopes(scopes)
                .roles(roles)
                .tokenType("Bearer")
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .accessTokenExpiresAt(jwtService.resolveAccessTokenExpiry())
                .refreshTokenExpiresAt(refreshExpiry)
                .build();
    }

    private void revokeToken(RefreshToken refreshToken, String updatedBy) {
        refreshToken.setRevokedAt(OffsetDateTime.now(ZoneOffset.UTC));
        refreshToken.setUpdatedBy(updatedBy);
        refreshTokenRepository.save(refreshToken);
    }

    private String generateRefreshToken() {
        byte[] bytes = (UUID.randomUUID() + ":" + UUID.randomUUID()).getBytes(StandardCharsets.UTF_8);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 hashing is unavailable.", exception);
        }
    }
}
