package com.openbanking.platform.dto.settings;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TenantSettingsUpdateRequest {
    @NotBlank
    private String name;
    
    @NotBlank
    private String plan;
    
    @NotBlank
    private String region;
    
    // Feature Toggles
    private Boolean paymentsEnabled;
    private Boolean accountsEnabled;
    private Boolean transactionsEnabled;
    
    // Key-Value Config Storage (to be updated/upserted in tenant_configs)
    private Map<String, String> configs;
}
