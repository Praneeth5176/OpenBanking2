package com.openbanking.platform.controller;

import com.openbanking.platform.dto.consent.ConsentRequest;
import com.openbanking.platform.dto.consent.ConsentResponse;
import com.openbanking.platform.dto.response.ApiResponse;
import com.openbanking.platform.service.ConsentService;
import com.openbanking.platform.util.ApiResponses;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/consents")
@RequiredArgsConstructor
public class ConsentController {

    private final ConsentService consentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ConsentResponse> createConsent(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @Valid @RequestBody ConsentRequest request) {
        ConsentResponse response = consentService.createConsent(tenantId, request);
        return ApiResponses.success("Consent created successfully", response);
    }

    @GetMapping("/{id}")
    public ApiResponse<ConsentResponse> getConsent(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @PathVariable UUID id) {
        ConsentResponse response = consentService.getConsentById(tenantId, id);
        return ApiResponses.success("Consent retrieved successfully", response);
    }

    @PostMapping("/{id}/revoke")
    public ApiResponse<ConsentResponse> revokeConsent(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @PathVariable UUID id) {
        ConsentResponse response = consentService.revokeConsent(tenantId, id);
        return ApiResponses.success("Consent revoked successfully", response);
    }

    @GetMapping("/validate")
    public ApiResponse<Boolean> validateConsent(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @RequestParam UUID userId,
            @RequestParam UUID clientId,
            @RequestParam String scope) {
        boolean isValid = consentService.validateConsent(tenantId, userId, clientId, scope);
        return ApiResponses.success("Consent validation completed", isValid);
    }
}
