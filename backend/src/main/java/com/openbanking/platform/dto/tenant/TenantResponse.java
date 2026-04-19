package com.openbanking.platform.dto.tenant;

import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TenantResponse {
    private UUID id;
    private String tenantCode;
    private String name;
    private String status;
    private String plan;
    private String region;
    private boolean paymentsEnabled;
    private boolean accountsEnabled;
    private boolean transactionsEnabled;
    private String domainName;
    private String contactEmail;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
