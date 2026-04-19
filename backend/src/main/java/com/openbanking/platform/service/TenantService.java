package com.openbanking.platform.service;

import com.openbanking.platform.dto.tenant.TenantConfigResponse;
import com.openbanking.platform.dto.tenant.TenantRequest;
import com.openbanking.platform.dto.tenant.TenantResponse;
import com.openbanking.platform.entity.Tenant;
import com.openbanking.platform.entity.TenantConfig;
import com.openbanking.platform.entity.enums.TenantStatus;
import com.openbanking.platform.exception.ConflictException;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.exception.ValidationException;
import com.openbanking.platform.mapper.TenantMapper;
import com.openbanking.platform.repository.TenantConfigRepository;
import com.openbanking.platform.repository.TenantRepository;
import com.openbanking.platform.security.AuthorizationService;
import com.openbanking.platform.service.AuditService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;
    private final TenantConfigRepository tenantConfigRepository;
    private final TenantMapper tenantMapper;
    private final AuditService auditService;
    private final AuthorizationService authorizationService;

    @Transactional
    public TenantResponse createTenant(TenantRequest request) {
        authorizationService.verifyRole("ADMIN");
        
        if (tenantRepository.existsByCode(request.getTenantCode())) {
            throw new ConflictException("Tenant with code " + request.getTenantCode() + " already exists");
        }

        Tenant tenant = new Tenant();
        tenant.setCode(request.getTenantCode());
        tenant.setName(request.getName());
        tenant.setStatus(TenantStatus.ACTIVE);
        tenant.setPlan(request.getPlan());
        tenant.setRegion(request.getRegion());
        tenant.setPaymentsEnabled(request.isPaymentsEnabled());
        tenant.setAccountsEnabled(request.isAccountsEnabled());
        tenant.setTransactionsEnabled(request.isTransactionsEnabled());
        tenant.setDomainName(request.getDomainName());
        tenant.setContactEmail(request.getContactEmail());

        Tenant savedTenant = tenantRepository.save(tenant);

        auditService.log(savedTenant.getId(), "SYSTEM", "SYSTEM", "TENANT_CREATE", 
                "TENANT", savedTenant.getId().toString(), null, request);

        if (request.getConfigs() != null && !request.getConfigs().isEmpty()) {
            saveConfigs(savedTenant, request.getConfigs());
        }

        return tenantMapper.toDto(savedTenant);
    }

    public TenantResponse getTenantById(UUID tenantId) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyRole("ADMIN", "TENANT_ADMIN");
        
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found with id: " + tenantId));
        return tenantMapper.toDto(tenant);
    }

    @Transactional
    public TenantResponse updateTenant(UUID tenantId, TenantRequest request) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyRole("ADMIN", "TENANT_ADMIN");
        
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found with id: " + tenantId));

        if (!tenant.getCode().equals(request.getTenantCode()) && tenantRepository.existsByCode(request.getTenantCode())) {
            throw new ConflictException("Tenant with code " + request.getTenantCode() + " already exists");
        }

        tenant.setCode(request.getTenantCode());
        tenant.setName(request.getName());
        tenant.setPlan(request.getPlan());
        tenant.setRegion(request.getRegion());
        tenant.setPaymentsEnabled(request.isPaymentsEnabled());
        tenant.setAccountsEnabled(request.isAccountsEnabled());
        tenant.setTransactionsEnabled(request.isTransactionsEnabled());
        tenant.setDomainName(request.getDomainName());
        tenant.setContactEmail(request.getContactEmail());

        Tenant updatedTenant = tenantRepository.save(tenant);

        auditService.log(updatedTenant.getId(), "SYSTEM", "SYSTEM", "TENANT_UPDATE", 
                "TENANT", updatedTenant.getId().toString(), null, request);

        if (request.getConfigs() != null) {
            saveConfigs(updatedTenant, request.getConfigs());
        }

        return tenantMapper.toDto(updatedTenant);
    }

    @Transactional
    public TenantResponse updateTenantStatus(UUID tenantId, String statusName) {
        authorizationService.verifyRole("ADMIN");
        
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found with id: " + tenantId));

        TenantStatus newStatus;
        try {
            newStatus = TenantStatus.valueOf(statusName.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Invalid status: " + statusName);
        }

        TenantStatus oldStatus = tenant.getStatus();
        validateStatusTransition(oldStatus, newStatus);

        tenant.setStatus(newStatus);
        Tenant savedTenant = tenantRepository.save(tenant);

        auditService.log(savedTenant.getId(), "SYSTEM", "SYSTEM", "TENANT_STATUS_CHANGE", 
                "TENANT", savedTenant.getId().toString(), null, Map.of("oldStatus", oldStatus, "newStatus", newStatus));

        return tenantMapper.toDto(savedTenant);
    }

    public List<TenantConfigResponse> getTenantConfigs(UUID tenantId) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyRole("ADMIN", "TENANT_ADMIN");
        
        if (!tenantRepository.existsById(tenantId)) {
            throw new ResourceNotFoundException("Tenant not found with id: " + tenantId);
        }

        return tenantConfigRepository.findByTenantId(tenantId).stream()
                .map(config -> new TenantConfigResponse(config.getConfigKey(), config.getConfigValue()))
                .collect(Collectors.toList());
    }

    private void saveConfigs(Tenant tenant, Map<String, String> configs) {
        configs.forEach((key, value) -> {
            TenantConfig config = tenantConfigRepository.findByTenantIdAndConfigKey(tenant.getId(), key)
                    .orElse(new TenantConfig());
            config.setTenantId(tenant.getId());
            config.setConfigKey(key);
            config.setConfigValue(value);
            tenantConfigRepository.save(config);
        });
    }

    private void validateStatusTransition(TenantStatus current, TenantStatus next) {
        if (current == next) {
            return;
        }

        // ACTIVE -> INACTIVE (Allowed)
        // ACTIVE -> SUSPENDED (Allowed)
        // INACTIVE -> ACTIVE (Allowed)
        // INACTIVE -> SUSPENDED (Allowed)
        // SUSPENDED -> ACTIVE (Allowed - maybe for reactivation)
        // SUSPENDED -> INACTIVE (Not allowed directly - usually needs to be reactivated first or is a terminal state)

        if (current == TenantStatus.SUSPENDED && next == TenantStatus.INACTIVE) {
            throw new ValidationException("Cannot transition from SUSPENDED to INACTIVE directly. Reactivate the tenant first.");
        }

        if (current == TenantStatus.INACTIVE && next == TenantStatus.ACTIVE) {
            // Additional checks could be here (e.g., check if all configs are valid)
        }
    }
}
