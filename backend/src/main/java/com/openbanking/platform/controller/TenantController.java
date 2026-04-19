package com.openbanking.platform.controller;

import com.openbanking.platform.dto.response.ApiResponse;
import com.openbanking.platform.dto.tenant.TenantConfigResponse;
import com.openbanking.platform.dto.tenant.TenantRequest;
import com.openbanking.platform.dto.tenant.TenantResponse;
import com.openbanking.platform.dto.tenant.TenantStatusUpdateRequest;
import com.openbanking.platform.service.TenantService;
import com.openbanking.platform.util.ApiResponses;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TenantResponse> createTenant(@Valid @RequestBody TenantRequest request) {
        TenantResponse response = tenantService.createTenant(request);
        return ApiResponses.success("Tenant created successfully", response);
    }

    @GetMapping("/{tenantId}")
    public ApiResponse<TenantResponse> getTenant(@PathVariable UUID tenantId) {
        TenantResponse response = tenantService.getTenantById(tenantId);
        return ApiResponses.success("Tenant retrieved successfully", response);
    }

    @PutMapping("/{tenantId}")
    public ApiResponse<TenantResponse> updateTenant(
            @PathVariable UUID tenantId,
            @Valid @RequestBody TenantRequest request) {
        TenantResponse response = tenantService.updateTenant(tenantId, request);
        return ApiResponses.success("Tenant updated successfully", response);
    }

    @PatchMapping("/{tenantId}/status")
    public ApiResponse<TenantResponse> updateTenantStatus(
            @PathVariable UUID tenantId,
            @Valid @RequestBody TenantStatusUpdateRequest request) {
        TenantResponse response = tenantService.updateTenantStatus(tenantId, request.getStatus());
        return ApiResponses.success("Tenant status updated successfully", response);
    }

    @GetMapping("/{tenantId}/configs")
    public ApiResponse<List<TenantConfigResponse>> getTenantConfigs(@PathVariable UUID tenantId) {
        List<TenantConfigResponse> response = tenantService.getTenantConfigs(tenantId);
        return ApiResponses.success("Tenant configs retrieved successfully", response);
    }
}
