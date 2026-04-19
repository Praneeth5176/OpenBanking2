package com.openbanking.platform.dto.consent;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ConsentRequest {
    @NotNull(message = "User ID is required")
    private UUID userId;

    @NotNull(message = "Client ID is required")
    private UUID clientId;

    @NotEmpty(message = "Scopes are required")
    private List<String> scopes;

    @Future(message = "Expiry date must be in the future")
    private OffsetDateTime expiresAt;
}
