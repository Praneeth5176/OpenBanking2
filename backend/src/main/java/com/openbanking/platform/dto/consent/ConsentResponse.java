package com.openbanking.platform.dto.consent;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ConsentResponse {
    private UUID id;
    private UUID tenantId;
    private UUID userId;
    private UUID clientId;
    private List<String> scopes;
    private String status;
    private OffsetDateTime grantedAt;
    private OffsetDateTime expiresAt;
    private OffsetDateTime revokedAt;
    private OffsetDateTime createdAt;
}
