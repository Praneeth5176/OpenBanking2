package com.openbanking.platform.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record LoginRequest(
        @NotNull UUID tenantId,
        @NotBlank String usernameOrEmail,
        @NotBlank String password,
        String clientId
) {
}
