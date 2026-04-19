package com.openbanking.platform.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import com.openbanking.platform.dto.auth.OAuthClientRequest;
import com.openbanking.platform.dto.auth.OAuthClientResponse;
import com.openbanking.platform.entity.OAuthClient;
import com.openbanking.platform.entity.enums.OAuthClientStatus;
import com.openbanking.platform.exception.ConflictException;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.exception.ValidationException;
import com.openbanking.platform.mapper.OAuthClientMapper;
import com.openbanking.platform.repository.OAuthClientRepository;
import com.openbanking.platform.security.PasswordHashService;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class OAuthClientServiceTest {

    @Mock
    private OAuthClientRepository oAuthClientRepository;
    @Mock
    private OAuthClientMapper oAuthClientMapper;
    @Mock
    private PasswordHashService passwordHashService;

    @InjectMocks
    private OAuthClientService oAuthClientService;

    private UUID tenantId;
    private OAuthClientRequest clientRequest;
    private OAuthClient client;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        clientRequest = new OAuthClientRequest();
        clientRequest.setClientId("test-client");
        clientRequest.setClientName("Test Client");
        clientRequest.setClientSecret("secret123");
        clientRequest.setAllowedScopes(Set.of("read", "write"));
        clientRequest.setRedirectUris(Set.of("https://example.com/callback"));

        client = new OAuthClient();
        client.setId(UUID.randomUUID());
        client.setTenantId(tenantId);
        client.setClientId("test-client");
        client.setStatus(OAuthClientStatus.ACTIVE);
    }

    @Test
    void createClient_ShouldSucceed_WhenValidRequest() {
        when(oAuthClientRepository.findByTenantIdAndClientId(eq(tenantId), anyString())).thenReturn(Optional.empty());
        when(passwordHashService.hash(anyString())).thenReturn("hashed-secret");
        when(oAuthClientMapper.toJson(any())).thenReturn("[]");
        when(oAuthClientRepository.save(any(OAuthClient.class))).thenReturn(client);
        when(oAuthClientMapper.toDto(any(OAuthClient.class))).thenReturn(new OAuthClientResponse());

        OAuthClientResponse response = oAuthClientService.createClient(tenantId, clientRequest);

        assertNotNull(response);
        verify(oAuthClientRepository).save(any(OAuthClient.class));
    }

    @Test
    void createClient_ShouldThrowConflict_WhenClientIdAlreadyExists() {
        when(oAuthClientRepository.findByTenantIdAndClientId(eq(tenantId), anyString())).thenReturn(Optional.of(client));

        assertThrows(ConflictException.class, () -> oAuthClientService.createClient(tenantId, clientRequest));
    }

    @Test
    void createClient_ShouldThrowValidation_WhenInvalidRedirectUri() {
        clientRequest.setRedirectUris(Set.of("invalid-uri"));

        assertThrows(ValidationException.class, () -> oAuthClientService.createClient(tenantId, clientRequest));
    }

    @Test
    void getClient_ShouldReturnClient_WhenExists() {
        when(oAuthClientRepository.findByTenantIdAndClientId(tenantId, "test-client")).thenReturn(Optional.of(client));
        when(oAuthClientMapper.toDto(client)).thenReturn(new OAuthClientResponse());

        OAuthClientResponse response = oAuthClientService.getClient(tenantId, "test-client");

        assertNotNull(response);
    }

    @Test
    void getClient_ShouldThrowNotFound_WhenDoesNotExist() {
        when(oAuthClientRepository.findByTenantIdAndClientId(tenantId, "test-client")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> oAuthClientService.getClient(tenantId, "test-client"));
    }

    @Test
    void deactivateClient_ShouldSetStatusToInactive() {
        when(oAuthClientRepository.findByTenantIdAndClientId(tenantId, "test-client")).thenReturn(Optional.of(client));

        oAuthClientService.deactivateClient(tenantId, "test-client");

        assertEquals(OAuthClientStatus.INACTIVE, client.getStatus());
        verify(oAuthClientRepository).save(client);
    }
}
