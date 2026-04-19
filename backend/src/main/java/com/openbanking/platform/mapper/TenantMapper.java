package com.openbanking.platform.mapper;

import com.openbanking.platform.dto.tenant.TenantResponse;
import com.openbanking.platform.entity.Tenant;
import org.springframework.stereotype.Component;

@Component
public class TenantMapper {

    public TenantResponse toDto(Tenant tenant) {
        if (tenant == null) {
            return null;
        }

        TenantResponse response = new TenantResponse();
        response.setId(tenant.getId());
        response.setTenantCode(tenant.getCode());
        response.setName(tenant.getName());
        response.setStatus(tenant.getStatus().name());
        response.setPlan(tenant.getPlan());
        response.setRegion(tenant.getRegion());
        response.setPaymentsEnabled(tenant.isPaymentsEnabled());
        response.setAccountsEnabled(tenant.isAccountsEnabled());
        response.setTransactionsEnabled(tenant.isTransactionsEnabled());
        response.setDomainName(tenant.getDomainName());
        response.setContactEmail(tenant.getContactEmail());
        response.setCreatedAt(tenant.getCreatedAt());
        response.setUpdatedAt(tenant.getUpdatedAt());

        return response;
    }
}
