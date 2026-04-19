package com.openbanking.platform.dto.audit;

import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuditLogResponse {
    private UUID id;
    private UUID tenantId;
    private String actorType;
    private String actorId;
    private String action;
    private String resourceType;
    private String resourceId;
    private String requestId;
    private String detailsJson;
    private OffsetDateTime eventTime;
}
