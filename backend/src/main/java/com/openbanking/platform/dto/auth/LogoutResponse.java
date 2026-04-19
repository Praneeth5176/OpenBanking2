package com.openbanking.platform.dto.auth;

import lombok.Builder;

@Builder
public record LogoutResponse(
        boolean revoked
) {
}
