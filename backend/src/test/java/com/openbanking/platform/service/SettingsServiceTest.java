package com.openbanking.platform.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.openbanking.platform.dto.settings.TenantSettingsResponse;
import com.openbanking.platform.dto.settings.TenantSettingsUpdateRequest;
import com.openbanking.platform.entity.Tenant;
import com.openbanking.platform.entity.TenantConfig;
import com.openbanking.platform.entity.enums.TenantStatus;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.repository.TenantConfigRepository;
import com.openbanking.platform.repository.TenantRepository;
import com.openbanking.platform.security.AuthorizationService;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class SettingsServiceTest {

    @Mock
    private TenantRepository tenantRepository;
    @Mock
    private TenantConfigRepository tenantConfigRepository;
    @Mock
    private AuthorizationService authorizationService;
    @Mock
    private AuditService auditService;

    @InjectMocks
    private SettingsService settingsService;

    private UUID tenantId;
    private Tenant tenant;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        tenant = new Tenant();
        tenant.setId(tenantId);
        tenant.setName("Test Tenant");
        tenant.setStatus(TenantStatus.ACTIVE);
        tenant.setPlan("Starter");
        tenant.setRegion("US");
        tenant.setPaymentsEnabled(true);
        tenant.setAccountsEnabled(true);
        tenant.setTransactionsEnabled(true);
    }

    @Test
    void getTenantSettings_ShouldReturnSettings() {
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(tenantConfigRepository.findByTenantId(tenantId)).thenReturn(Collections.emptyList());

        TenantSettingsResponse response = settingsService.getTenantSettings(tenantId);

        assertNotNull(response);
        assertEquals(tenant.getName(), response.getName());
        assertEquals(tenant.getPlan(), response.getPlan());
        assertTrue(response.isPaymentsEnabled());
        verify(authorizationService).verifyTenant(tenantId);
    }

    @Test
    void updateTenantSettings_ShouldUpdateFields() {
        TenantSettingsUpdateRequest request = new TenantSettingsUpdateRequest();
        request.setName("Updated Name");
        request.setPlan("Growth");
        request.setRegion("EU");
        request.setPaymentsEnabled(false);
        request.setConfigs(Map.of("theme", "dark"));

        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(tenantConfigRepository.findByTenantIdAndConfigKey(eq(tenantId), eq("theme")))
                .thenReturn(Optional.empty());

        TenantSettingsResponse response = settingsService.updateTenantSettings(tenantId, request);

        assertNotNull(response);
        assertEquals("Updated Name", tenant.getName());
        assertEquals("Growth", tenant.getPlan());
        assertFalse(tenant.isPaymentsEnabled());
        verify(tenantRepository).save(tenant);
        verify(tenantConfigRepository).save(any(TenantConfig.class));
        verify(auditService).log(any(), any(), any(), eq("SETTINGS_UPDATE"), any(), any(), any(), any());
    }

    @Test
    void getTenantSettings_ShouldThrow_WhenNotFound() {
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> settingsService.getTenantSettings(tenantId));
    }
}
