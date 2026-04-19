package com.openbanking.platform.security;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AuthorizationService {

    public void verifyTenant(UUID tenantId) {
        AuthenticatedUserPrincipal principal = getPrincipal();
        // ADMIN can access any tenant (for platform management)
        // Others are restricted to their own tenant
        if (!hasRole("ADMIN") && !principal.tenantId().equals(tenantId)) {
            throw new AccessDeniedException("Access denied: Tenant mismatch");
        }
    }

    public void verifyRole(String... requiredRoles) {
        if (Arrays.stream(requiredRoles).noneMatch(this::hasRole)) {
            throw new AccessDeniedException("Access denied: Missing required role");
        }
    }

    public void verifyScope(String requiredScope) {
        AuthenticatedUserPrincipal principal = getPrincipal();
        if (!principal.scopes().contains(requiredScope)) {
            throw new AccessDeniedException("Access denied: Missing required scope " + requiredScope);
        }
    }

    public boolean hasRole(String role) {
        return getPrincipal().roles().contains(role);
    }

    public AuthenticatedUserPrincipal getPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUserPrincipal)) {
            throw new AccessDeniedException("User not authenticated");
        }
        return (AuthenticatedUserPrincipal) authentication.getPrincipal();
    }
}
