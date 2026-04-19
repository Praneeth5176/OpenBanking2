package com.openbanking.platform.controller;

import com.openbanking.platform.dto.response.ApiResponse;
import com.openbanking.platform.dto.settings.TenantSettingsResponse;
import com.openbanking.platform.dto.settings.TenantSettingsUpdateRequest;
import com.openbanking.platform.security.AuthenticatedUserPrincipal;
import com.openbanking.platform.service.SettingsService;
import com.openbanking.platform.util.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/settings")
@RequiredArgsConstructor
public class SettingsController {

    private final SettingsService settingsService;

    @GetMapping
    public ApiResponse<TenantSettingsResponse> getSettings(@AuthenticationPrincipal AuthenticatedUserPrincipal principal) {
        TenantSettingsResponse response = settingsService.getTenantSettings(principal.tenantId());
        return ApiResponses.success("Settings retrieved successfully", response);
    }

    @PutMapping
    public ApiResponse<TenantSettingsResponse> updateSettings(
            @AuthenticationPrincipal AuthenticatedUserPrincipal principal,
            @Valid @RequestBody TenantSettingsUpdateRequest request) {
        TenantSettingsResponse response = settingsService.updateTenantSettings(principal.tenantId(), request);
        return ApiResponses.success("Settings updated successfully", response);
    }
}
