package com.openbanking.platform.dto.tenant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TenantRequest {
    @NotBlank(message = "Tenant code is required")
    @Size(max = 64)
    private String tenantCode;

    @NotBlank(message = "Name is required")
    @Size(max = 150)
    private String name;

    @NotBlank(message = "Plan is required")
    @Size(max = 32)
    private String plan;

    @NotBlank(message = "Region is required")
    @Size(max = 64)
    private String region;

    private boolean paymentsEnabled;
    private boolean accountsEnabled;
    private boolean transactionsEnabled;

    private String domainName;
    private String contactEmail;

    private Map<String, String> configs;
}
