package com.openbanking.platform.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String headerValue = request.getHeader("Authorization");
        if (headerValue == null || !headerValue.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = headerValue.substring(BEARER_PREFIX.length());
        if (!jwtService.isTokenValid(token) || SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }

        Claims claims = jwtService.parseClaims(token);
        List<String> scopes = claims.get("scopes", List.class);
        List<String> roles = claims.get("roles", List.class);

        AuthenticatedUserPrincipal principal = AuthenticatedUserPrincipal.builder()
                .userId(UUID.fromString(claims.getSubject()))
                .tenantId(UUID.fromString(claims.get("tenant_id", String.class)))
                .username(claims.get("username", String.class))
                .clientId(claims.get("client_id", String.class))
                .scopes(scopes == null ? List.of() : scopes)
                .roles(roles == null ? List.of() : roles)
                .authorities(buildAuthorities(scopes, roles))
                .build();

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, token, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }

    private Collection<? extends GrantedAuthority> buildAuthorities(List<String> scopes, List<String> roles) {
        Stream<SimpleGrantedAuthority> scopeAuthorities = scopes == null
                ? Stream.empty()
                : scopes.stream().map(scope -> new SimpleGrantedAuthority("SCOPE_" + scope));
        Stream<SimpleGrantedAuthority> roleAuthorities = roles == null
                ? Stream.empty()
                : roles.stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role));
        return Stream.concat(scopeAuthorities, roleAuthorities).toList();
    }
}
