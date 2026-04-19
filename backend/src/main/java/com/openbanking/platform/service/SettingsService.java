package com.openbanking.platform.service;

import com.openbanking.platform.dto.settings.TenantSettingsResponse;
import com.openbanking.platform.dto.settings.TenantSettingsUpdateRequest;
import com.openbanking.platform.entity.Tenant;
import com.openbanking.platform.entity.TenantConfig;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.repository.TenantConfigRepository;
import com.openbanking.platform.repository.TenantRepository;
import com.openbanking.platform.security.AuthorizationService;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SettingsService {

    private final TenantRepository tenantRepository;
    private final TenantConfigRepository tenantConfigRepository;
    private final AuthorizationService authorizationService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public TenantSettingsResponse getTenantSettings(UUID tenantId) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyRole("ADMIN", "TENANT_ADMIN", "SUPPORT");

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found with id: " + tenantId));

        Map<String, String> configs = tenantConfigRepository.findByTenantId(tenantId)
                .stream()
                .collect(Collectors.toMap(TenantConfig::getConfigKey, TenantConfig::getConfigValue));

        return TenantSettingsResponse.builder()
                .tenantId(tenant.getId())
                .name(tenant.getName())
                .status(tenant.getStatus().name())
                .plan(tenant.getPlan())
                .region(tenant.getRegion())
                .paymentsEnabled(tenant.isPaymentsEnabled())
                .accountsEnabled(tenant.isAccountsEnabled())
                .transactionsEnabled(tenant.isTransactionsEnabled())
                .configs(configs)
                .build();
    }

    @Transactional
    public TenantSettingsResponse updateTenantSettings(UUID tenantId, TenantSettingsUpdateRequest request) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyRole("ADMIN", "TENANT_ADMIN");

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found with id: " + tenantId));

        tenant.setName(request.getName());
        tenant.setPlan(request.getPlan());
        tenant.setRegion(request.getRegion());

        if (request.getPaymentsEnabled() != null) {
            tenant.setPaymentsEnabled(request.getPaymentsEnabled());
        }
        if (request.getAccountsEnabled() != null) {
            tenant.setAccountsEnabled(request.getAccountsEnabled());
        }
        if (request.getTransactionsEnabled() != null) {
            tenant.setTransactionsEnabled(request.getTransactionsEnabled());
        }

        tenantRepository.save(tenant);

        if (request.getConfigs() != null) {
            request.getConfigs().forEach((key, value) -> {
                TenantConfig config = tenantConfigRepository.findByTenantIdAndConfigKey(tenantId, key)
                        .orElseGet(() -> {
                            TenantConfig newConfig = new TenantConfig();
                            newConfig.setTenantId(tenantId);
                            newConfig.setConfigKey(key);
                            return newConfig;
                        });
                config.setConfigValue(value);
                tenantConfigRepository.save(config);
            });
        }

        auditService.log(tenantId, "SYSTEM", "SYSTEM", "SETTINGS_UPDATE", 
                "TENANT_SETTINGS", tenantId.toString(), null, request);

        return getTenantSettings(tenantId);
    }
}
