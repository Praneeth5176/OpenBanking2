package com.openbanking.platform.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OAuthClientRequest {

    @NotBlank(message = "Client ID is required")
    @Size(max = 128)
    private String clientId;

    @NotBlank(message = "Client Name is required")
    @Size(max = 150)
    private String clientName;

    @NotBlank(message = "Client Secret is required")
    @Size(min = 8, max = 128)
    private String clientSecret;

    @NotEmpty(message = "At least one redirect URI is required")
    private Set<String> redirectUris;

    @NotEmpty(message = "At least one scope is required")
    private Set<String> allowedScopes;
}
