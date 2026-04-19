package com.openbanking.platform.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.openbanking.platform.dto.auth.OAuthClientResponse;
import com.openbanking.platform.entity.OAuthClient;
import java.util.Set;
import java.util.Collections;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OAuthClientMapper {

    private final ObjectMapper objectMapper;

    public OAuthClientResponse toDto(OAuthClient entity) {
        if (entity == null) {
            return null;
        }

        OAuthClientResponse dto = new OAuthClientResponse();
        dto.setId(entity.getId());
        dto.setTenantId(entity.getTenantId());
        dto.setClientId(entity.getClientId());
        dto.setClientName(entity.getClientName());
        dto.setStatus(entity.getStatus().name());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        
        dto.setAllowedScopes(parseJson(entity.getScopes()));
        dto.setRedirectUris(parseJson(entity.getRedirectUris()));

        return dto;
    }

    private Set<String> parseJson(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptySet();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Set<String>>() {});
        } catch (JsonProcessingException e) {
            return Collections.emptySet();
        }
    }

    public String toJson(Set<String> set) {
        if (set == null) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(set);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }
}
