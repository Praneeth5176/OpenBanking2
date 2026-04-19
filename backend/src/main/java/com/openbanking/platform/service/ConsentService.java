package com.openbanking.platform.service;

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
import com.openbanking.platform.service.AuditService;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConsentService {

    private final ConsentRepository consentRepository;
    private final ConsentAuditRepository consentAuditRepository;
    private final OAuthClientRepository oauthClientRepository;
    private final UserCredentialRepository userCredentialRepository;
    private final ConsentMapper consentMapper;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;
    private final AuthorizationService authorizationService;

    @Transactional
    public ConsentResponse createConsent(UUID tenantId, ConsentRequest request) {
        authorizationService.verifyTenant(tenantId);
        
        // 1. Validate Client
        OAuthClient client = oauthClientRepository.findById(request.getClientId())
                .orElseThrow(() -> new ResourceNotFoundException("OAuth Client not found with id: " + request.getClientId()));
        
        if (client.getStatus() != OAuthClientStatus.ACTIVE) {
            throw new ValidationException("OAuth Client is not active");
        }

        // 2. Validate User
        UserCredential user = userCredentialRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + request.getUserId()));

        // 3. Validate Scopes
        validateScopes(client, request.getScopes());

        // 4. Validate Expiry
        if (request.getExpiresAt() != null && request.getExpiresAt().isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
            throw new ValidationException("Expiry date must be in the future");
        }

        // 5. Create Consent
        Consent consent = new Consent();
        consent.setTenantId(tenantId);
        consent.setOauthClientId(client.getId());
        consent.setUserCredentialId(user.getId());
        consent.setConsentReference(UUID.randomUUID().toString());
        consent.setScopes(serializeScopes(request.getScopes()));
        consent.setStatus(ConsentStatus.ACTIVE);
        consent.setGrantedAt(OffsetDateTime.now(ZoneOffset.UTC));
        consent.setExpiresAt(request.getExpiresAt());

        Consent savedConsent = consentRepository.save(consent);

        // 6. Audit Logging
        createAuditEntry(savedConsent, "CREATE", null, ConsentStatus.ACTIVE, "Consent created");

        auditService.log(tenantId, "USER", request.getUserId().toString(), "CONSENT_CREATE", 
                "CONSENT", savedConsent.getId().toString(), null, request);

        return consentMapper.toDto(savedConsent);
    }

    public ConsentResponse getConsentById(UUID tenantId, UUID consentId) {
        authorizationService.verifyTenant(tenantId);
        
        Consent consent = consentRepository.findByTenantIdAndId(tenantId, consentId)
                .orElseThrow(() -> new ResourceNotFoundException("Consent not found with id: " + consentId));
        return consentMapper.toDto(consent);
    }

    @Transactional
    public ConsentResponse revokeConsent(UUID tenantId, UUID consentId) {
        authorizationService.verifyTenant(tenantId);
        
        Consent consent = consentRepository.findByTenantIdAndId(tenantId, consentId)
                .orElseThrow(() -> new ResourceNotFoundException("Consent not found with id: " + consentId));

        if (consent.getStatus() == ConsentStatus.REVOKED) {
            return consentMapper.toDto(consent);
        }

        ConsentStatus previousStatus = consent.getStatus();
        consent.setStatus(ConsentStatus.REVOKED);
        consent.setRevokedAt(OffsetDateTime.now(ZoneOffset.UTC));

        Consent updatedConsent = consentRepository.save(consent);

        createAuditEntry(updatedConsent, "REVOKE", previousStatus, ConsentStatus.REVOKED, "Consent revoked by user/client");

        auditService.log(tenantId, "USER", updatedConsent.getUserCredentialId().toString(), "CONSENT_REVOKE", 
                "CONSENT", updatedConsent.getId().toString(), null, null);

        return consentMapper.toDto(updatedConsent);
    }

    public boolean validateConsent(UUID tenantId, UUID userId, UUID clientId, String scope) {
        return consentRepository.findByTenantIdAndUserCredentialIdAndOauthClientIdAndStatus(
                tenantId, userId, clientId, ConsentStatus.ACTIVE)
                .map(consent -> {
                    if (consent.getExpiresAt() != null && consent.getExpiresAt().isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
                        // Ideally we should move it to EXPIRED state here or via a job
                        return false;
                    }
                    List<String> grantedScopes = parseScopes(consent.getScopes());
                    return grantedScopes.contains(scope);
                })
                .orElse(false);
    }

    @Transactional
    public void expireConsents() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        List<ConsentStatus> statuses = Arrays.asList(ConsentStatus.CREATED, ConsentStatus.ACTIVE);
        List<Consent> expiredConsents = consentRepository.findAllByStatusInAndExpiresAtBefore(statuses, now);

        if (expiredConsents.isEmpty()) {
            return;
        }

        log.info("Found {} expired consents to process", expiredConsents.size());

        for (Consent consent : expiredConsents) {
            ConsentStatus previousStatus = consent.getStatus();
            consent.setStatus(ConsentStatus.EXPIRED);
            consentRepository.save(consent);

            createAuditEntry(consent, "EXPIRY", previousStatus, ConsentStatus.EXPIRED, "Consent expired by scheduled job");

            auditService.log(consent.getTenantId(), "SYSTEM", "SYSTEM", "CONSENT_EXPIRY", 
                    "CONSENT", consent.getId().toString(), null, "Consent expired automatically");
        }
    }

    private void validateScopes(OAuthClient client, List<String> requestedScopes) {
        List<String> allowedScopes = parseScopes(client.getScopes());
        for (String scope : requestedScopes) {
            if (!allowedScopes.contains(scope)) {
                throw new ValidationException("Scope '" + scope + "' is not allowed for this client");
            }
        }
    }

    private String serializeScopes(List<String> scopes) {
        try {
            return objectMapper.writeValueAsString(scopes);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize scopes", e);
        }
    }

    private List<String> parseScopes(String scopesJson) {
        try {
            if (scopesJson == null || scopesJson.isBlank()) {
                return List.of();
            }
            return Arrays.asList(objectMapper.readValue(scopesJson, String[].class));
        } catch (Exception e) {
            log.error("Failed to parse scopes: {}", scopesJson, e);
            return List.of();
        }
    }

    private void createAuditEntry(Consent consent, String action, ConsentStatus prevStatus, ConsentStatus newStatus, String reason) {
        ConsentAudit audit = new ConsentAudit();
        audit.setTenantId(consent.getTenantId());
        audit.setConsentId(consent.getId());
        audit.setAction(action);
        audit.setPreviousStatus(prevStatus);
        audit.setNewStatus(newStatus);
        audit.setReason(reason);
        audit.setChangedAt(OffsetDateTime.now(ZoneOffset.UTC));
        audit.setCreatedBy("system"); // Should be current user if available
        audit.setUpdatedBy("system");
        consentAuditRepository.save(audit);
    }
}
