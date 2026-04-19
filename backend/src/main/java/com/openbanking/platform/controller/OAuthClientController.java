package com.openbanking.platform.controller;

import com.openbanking.platform.dto.auth.OAuthClientRequest;
import com.openbanking.platform.dto.auth.OAuthClientResponse;
import com.openbanking.platform.dto.response.ApiResponse;
import com.openbanking.platform.service.OAuthClientService;
import com.openbanking.platform.util.ApiResponses;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth/clients")
@RequiredArgsConstructor
public class OAuthClientController {

    private final OAuthClientService oAuthClientService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OAuthClientResponse> createClient(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @Valid @RequestBody OAuthClientRequest request) {
        OAuthClientResponse response = oAuthClientService.createClient(tenantId, request);
        return ApiResponses.success("OAuth client created successfully", response);
    }

    @GetMapping
    public ApiResponse<List<OAuthClientResponse>> listClients(@RequestHeader("X-Tenant-Id") UUID tenantId) {
        List<OAuthClientResponse> response = oAuthClientService.listClients(tenantId);
        return ApiResponses.success("OAuth clients retrieved successfully", response);
    }

    @GetMapping("/{clientId}")
    public ApiResponse<OAuthClientResponse> getClient(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @PathVariable String clientId) {
        OAuthClientResponse response = oAuthClientService.getClient(tenantId, clientId);
        return ApiResponses.success("OAuth client retrieved successfully", response);
    }

    @PutMapping("/{clientId}")
    public ApiResponse<OAuthClientResponse> updateClient(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @PathVariable String clientId,
            @Valid @RequestBody OAuthClientRequest request) {
        OAuthClientResponse response = oAuthClientService.updateClient(tenantId, clientId, request);
        return ApiResponses.success("OAuth client updated successfully", response);
    }

    @PatchMapping("/{clientId}/deactivate")
    public ApiResponse<Void> deactivateClient(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @PathVariable String clientId) {
        oAuthClientService.deactivateClient(tenantId, clientId);
        return ApiResponses.success("OAuth client deactivated successfully", null);
    }
}
