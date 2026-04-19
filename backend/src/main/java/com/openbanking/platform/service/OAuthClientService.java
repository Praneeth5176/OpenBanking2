package com.openbanking.platform.service;

import com.openbanking.platform.dto.auth.OAuthClientRequest;
import com.openbanking.platform.dto.auth.OAuthClientResponse;
import com.openbanking.platform.entity.OAuthClient;
import com.openbanking.platform.entity.enums.OAuthClientStatus;
import com.openbanking.platform.exception.ConflictException;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.exception.ValidationException;
import com.openbanking.platform.mapper.OAuthClientMapper;
import com.openbanking.platform.repository.OAuthClientRepository;
import com.openbanking.platform.security.AuthorizationService;
import com.openbanking.platform.security.PasswordHashService;
import com.openbanking.platform.service.AuditService;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OAuthClientService {

    private final OAuthClientRepository oAuthClientRepository;
    private final OAuthClientMapper oAuthClientMapper;
    private final PasswordHashService passwordHashService;
    private final AuditService auditService;
    private final AuthorizationService authorizationService;

    @Transactional
    public OAuthClientResponse createClient(UUID tenantId, OAuthClientRequest request) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyRole("ADMIN", "TENANT_ADMIN");
        
        if (oAuthClientRepository.findByTenantIdAndClientId(tenantId, request.getClientId()).isPresent()) {
            throw new ConflictException("OAuth client with ID " + request.getClientId() + " already exists for this tenant");
        }

        validateRedirectUris(request.getRedirectUris());
        validateScopes(request.getAllowedScopes());

        OAuthClient client = new OAuthClient();
        client.setTenantId(tenantId);
        client.setClientId(request.getClientId());
        client.setClientName(request.getClientName());
        client.setClientSecretHash(passwordHashService.hash(request.getClientSecret()));
        client.setScopes(oAuthClientMapper.toJson(request.getAllowedScopes()));
        client.setRedirectUris(oAuthClientMapper.toJson(request.getRedirectUris()));
        client.setStatus(OAuthClientStatus.ACTIVE);
        
        // Setting defaults as they are nullable=false in entity but not in request
        client.setGrantTypes("[\"authorization_code\", \"refresh_token\"]");
        client.setAuthenticationMethod("client_secret_basic");
        client.setAccessTokenTtlSeconds(3600);
        client.setRefreshTokenTtlSeconds(86400);

        OAuthClient savedClient = oAuthClientRepository.save(client);

        auditService.log(tenantId, "SYSTEM", "SYSTEM", "CLIENT_CREATE", 
                "CLIENT", savedClient.getClientId(), null, request);

        return oAuthClientMapper.toDto(savedClient);
    }

    public List<OAuthClientResponse> listClients(UUID tenantId) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyRole("ADMIN", "TENANT_ADMIN", "SUPPORT");
        
        return oAuthClientRepository.findAllByTenantId(tenantId).stream()
                .map(oAuthClientMapper::toDto)
                .collect(Collectors.toList());
    }

    public OAuthClientResponse getClient(UUID tenantId, String clientId) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyRole("ADMIN", "TENANT_ADMIN", "SUPPORT");
        
        OAuthClient client = oAuthClientRepository.findByTenantIdAndClientId(tenantId, clientId)
                .orElseThrow(() -> new ResourceNotFoundException("OAuth client not found: " + clientId));
        return oAuthClientMapper.toDto(client);
    }

    @Transactional
    public OAuthClientResponse updateClient(UUID tenantId, String clientId, OAuthClientRequest request) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyRole("ADMIN", "TENANT_ADMIN");
        
        OAuthClient client = oAuthClientRepository.findByTenantIdAndClientId(tenantId, clientId)
                .orElseThrow(() -> new ResourceNotFoundException("OAuth client not found: " + clientId));

        if (!client.getClientId().equals(request.getClientId())) {
             if (oAuthClientRepository.findByTenantIdAndClientId(tenantId, request.getClientId()).isPresent()) {
                throw new ConflictException("OAuth client with ID " + request.getClientId() + " already exists for this tenant");
            }
        }

        validateRedirectUris(request.getRedirectUris());
        validateScopes(request.getAllowedScopes());

        client.setClientId(request.getClientId());
        client.setClientName(request.getClientName());
        if (request.getClientSecret() != null && !request.getClientSecret().isBlank()) {
            client.setClientSecretHash(passwordHashService.hash(request.getClientSecret()));
        }
        client.setScopes(oAuthClientMapper.toJson(request.getAllowedScopes()));
        client.setRedirectUris(oAuthClientMapper.toJson(request.getRedirectUris()));

        OAuthClient savedClient = oAuthClientRepository.save(client);

        auditService.log(tenantId, "SYSTEM", "SYSTEM", "CLIENT_UPDATE", 
                "CLIENT", savedClient.getClientId(), null, request);

        return oAuthClientMapper.toDto(savedClient);
    }

    @Transactional
    public void deactivateClient(UUID tenantId, String clientId) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyRole("ADMIN", "TENANT_ADMIN");
        
        OAuthClient client = oAuthClientRepository.findByTenantIdAndClientId(tenantId, clientId)
                .orElseThrow(() -> new ResourceNotFoundException("OAuth client not found: " + clientId));
        client.setStatus(OAuthClientStatus.INACTIVE);
        oAuthClientRepository.save(client);

        auditService.log(tenantId, "SYSTEM", "SYSTEM", "CLIENT_DEACTIVATE", 
                "CLIENT", clientId, null, null);
    }

    private void validateRedirectUris(java.util.Set<String> uris) {
        for (String uri : uris) {
            if (!uri.startsWith("http://") && !uri.startsWith("https://")) {
                throw new ValidationException("Invalid redirect URI: " + uri + ". Must be absolute URL.");
            }
        }
    }

    private void validateScopes(java.util.Set<String> scopes) {
        // Simple validation for now, could be checked against a master list
        if (scopes == null || scopes.isEmpty()) {
            throw new ValidationException("At least one scope must be provided");
        }
    }
}
