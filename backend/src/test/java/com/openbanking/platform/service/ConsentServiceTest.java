package com.openbanking.platform.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.openbanking.platform.dto.consent.ConsentRequest;
import com.openbanking.platform.dto.consent.ConsentResponse;
import com.openbanking.platform.entity.Consent;
import com.openbanking.platform.entity.ConsentAudit;
import com.openbanking.platform.entity.OAuthClient;
import com.openbanking.platform.entity.UserCredential;
import com.openbanking.platform.entity.enums.ConsentStatus;
import com.openbanking.platform.entity.enums.OAuthClientStatus;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.exception.ValidationException;
import com.openbanking.platform.mapper.ConsentMapper;
import com.openbanking.platform.repository.ConsentAuditRepository;
import com.openbanking.platform.repository.ConsentRepository;
import com.openbanking.platform.repository.OAuthClientRepository;
import com.openbanking.platform.repository.UserCredentialRepository;
import com.openbanking.platform.security.AuthorizationService;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ConsentServiceTest {

    @Mock
    private ConsentRepository consentRepository;
    @Mock
    private ConsentAuditRepository consentAuditRepository;
    @Mock
    private OAuthClientRepository oauthClientRepository;
    @Mock
    private UserCredentialRepository userCredentialRepository;
    @Mock
    private ConsentMapper consentMapper;
    @Mock
    private AuditService auditService;
    @Mock
    private AuthorizationService authorizationService;
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private ConsentService consentService;

    private UUID tenantId;
    private UUID userId;
    private UUID clientId;
    private ConsentRequest consentRequest;
    private OAuthClient client;
    private UserCredential user;
    private Consent consent;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        userId = UUID.randomUUID();
        clientId = UUID.randomUUID();

        consentRequest = new ConsentRequest();
        consentRequest.setUserId(userId);
        consentRequest.setClientId(clientId);
        consentRequest.setScopes(List.of("accounts.read"));
        consentRequest.setExpiresAt(OffsetDateTime.now(ZoneOffset.UTC).plusDays(30));

        client = new OAuthClient();
        client.setId(clientId);
        client.setStatus(OAuthClientStatus.ACTIVE);
        client.setScopes("[\"accounts.read\", \"transactions.read\"]");

        user = new UserCredential();
        user.setId(userId);

        consent = new Consent();
        consent.setId(UUID.randomUUID());
        consent.setTenantId(tenantId);
        consent.setUserCredentialId(userId);
        consent.setOauthClientId(clientId);
        consent.setStatus(ConsentStatus.ACTIVE);
        consent.setScopes("[\"accounts.read\"]");
    }

    @Test
    void createConsent_ShouldSucceed_WhenValidRequest() {
        when(oauthClientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(userCredentialRepository.findById(userId)).thenReturn(Optional.of(user));
        when(consentRepository.save(any(Consent.class))).thenReturn(consent);
        when(consentMapper.toDto(any(Consent.class))).thenReturn(new ConsentResponse());

        ConsentResponse response = consentService.createConsent(tenantId, consentRequest);

        assertNotNull(response);
        verify(consentRepository).save(any(Consent.class));
        verify(consentAuditRepository).save(any(ConsentAudit.class));
    }

    @Test
    void createConsent_ShouldThrowException_WhenClientInactive() {
        client.setStatus(OAuthClientStatus.INACTIVE);
        when(oauthClientRepository.findById(clientId)).thenReturn(Optional.of(client));

        assertThrows(ValidationException.class, () -> consentService.createConsent(tenantId, consentRequest));
    }

    @Test
    void createConsent_ShouldThrowException_WhenScopeNotAllowed() {
        consentRequest.setScopes(List.of("payments.write"));
        when(oauthClientRepository.findById(clientId)).thenReturn(Optional.of(client));
        when(userCredentialRepository.findById(userId)).thenReturn(Optional.of(user));

        assertThrows(ValidationException.class, () -> consentService.createConsent(tenantId, consentRequest));
    }

    @Test
    void revokeConsent_ShouldUpdateStatus() {
        when(consentRepository.findByTenantIdAndId(tenantId, consent.getId())).thenReturn(Optional.of(consent));
        when(consentRepository.save(any(Consent.class))).thenReturn(consent);
        when(consentMapper.toDto(any(Consent.class))).thenReturn(new ConsentResponse());

        consentService.revokeConsent(tenantId, consent.getId());

        assertEquals(ConsentStatus.REVOKED, consent.getStatus());
        assertNotNull(consent.getRevokedAt());
        verify(consentAuditRepository).save(any(ConsentAudit.class));
    }

    @Test
    void validateConsent_ShouldReturnTrue_WhenActiveAndScopePresent() {
        when(consentRepository.findByTenantIdAndUserCredentialIdAndOauthClientIdAndStatus(
                eq(tenantId), eq(userId), eq(clientId), eq(ConsentStatus.ACTIVE)))
                .thenReturn(Optional.of(consent));

        boolean isValid = consentService.validateConsent(tenantId, userId, clientId, "accounts.read");

        assertTrue(isValid);
    }

    @Test
    void validateConsent_ShouldReturnFalse_WhenExpired() {
        consent.setExpiresAt(OffsetDateTime.now(ZoneOffset.UTC).minusDays(1));
        when(consentRepository.findByTenantIdAndUserCredentialIdAndOauthClientIdAndStatus(
                eq(tenantId), eq(userId), eq(clientId), eq(ConsentStatus.ACTIVE)))
                .thenReturn(Optional.of(consent));

        boolean isValid = consentService.validateConsent(tenantId, userId, clientId, "accounts.read");

        assertFalse(isValid);
    }

    @Test
    void expireConsents_ShouldMarkConsentsAsExpired_WhenExpired() {
        consent.setExpiresAt(OffsetDateTime.now(ZoneOffset.UTC).minusMinutes(1));
        when(consentRepository.findAllByStatusInAndExpiresAtBefore(anyList(), any(OffsetDateTime.class)))
                .thenReturn(List.of(consent));

        consentService.expireConsents();

        assertEquals(ConsentStatus.EXPIRED, consent.getStatus());
        verify(consentRepository).save(consent);
        verify(consentAuditRepository).save(any(ConsentAudit.class));
        verify(auditService).log(eq(tenantId), eq("SYSTEM"), eq("SYSTEM"), eq("CONSENT_EXPIRY"), 
                eq("CONSENT"), eq(consent.getId().toString()), isNull(), anyString());
    }
}
