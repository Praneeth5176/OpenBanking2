package com.openbanking.platform.mapper;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.openbanking.platform.dto.consent.ConsentResponse;
import com.openbanking.platform.entity.Consent;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConsentMapper {

    private final ObjectMapper objectMapper;

    public ConsentResponse toDto(Consent consent) {
        if (consent == null) {
            return null;
        }

        ConsentResponse response = new ConsentResponse();
        response.setId(consent.getId());
        response.setTenantId(consent.getTenantId());
        response.setUserId(consent.getUserCredentialId());
        response.setClientId(consent.getOauthClientId());
        response.setStatus(consent.getStatus().name());
        response.setGrantedAt(consent.getGrantedAt());
        response.setExpiresAt(consent.getExpiresAt());
        response.setRevokedAt(consent.getRevokedAt());
        response.setCreatedAt(consent.getCreatedAt());
        response.setScopes(parseScopes(consent.getScopes()));

        return response;
    }

    private List<String> parseScopes(String scopesJson) {
        if (scopesJson == null || scopesJson.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(scopesJson, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.error("Failed to parse scopes JSON: {}", scopesJson, e);
            return Collections.emptyList();
        }
    }
}
