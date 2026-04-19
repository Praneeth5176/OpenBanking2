package com.openbanking.platform.dto.settings;

import java.util.Map;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class TenantSettingsResponse {
    private UUID tenantId;
    private String name;
    private String status;
    private String plan;
    private String region;
    
    // Feature Toggles
    private boolean paymentsEnabled;
    private boolean accountsEnabled;
    private boolean transactionsEnabled;
    
    // Key-Value Config Storage (from tenant_configs)
    private Map<String, String> configs;
}
