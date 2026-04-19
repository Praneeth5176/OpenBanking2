package com.openbanking.platform.dto.auth;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OAuthClientResponse {
    private UUID id;
    private UUID tenantId;
    private String clientId;
    private String clientName;
    private Set<String> allowedScopes;
    private Set<String> redirectUris;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
