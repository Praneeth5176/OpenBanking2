package com.openbanking.platform.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.openbanking.platform.dto.tenant.TenantRequest;
import com.openbanking.platform.dto.tenant.TenantResponse;
import com.openbanking.platform.entity.Tenant;
import com.openbanking.platform.entity.enums.TenantStatus;
import com.openbanking.platform.exception.ConflictException;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.exception.ValidationException;
import com.openbanking.platform.mapper.TenantMapper;
import com.openbanking.platform.repository.TenantConfigRepository;
import com.openbanking.platform.repository.TenantRepository;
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
public class TenantServiceTest {

    @Mock
    private TenantRepository tenantRepository;
    @Mock
    private TenantConfigRepository tenantConfigRepository;
    @Mock
    private TenantMapper tenantMapper;

    @InjectMocks
    private TenantService tenantService;

    private TenantRequest tenantRequest;
    private Tenant tenant;
    private UUID tenantId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        tenantRequest = new TenantRequest();
        tenantRequest.setTenantCode("TESTCODE");
        tenantRequest.setName("Test Tenant");
        tenantRequest.setPlan("BASIC");
        tenantRequest.setRegion("US-EAST-1");
        tenantRequest.setConfigs(Map.of("key1", "value1"));

        tenant = new Tenant();
        tenant.setId(tenantId);
        tenant.setCode("TESTCODE");
        tenant.setName("Test Tenant");
        tenant.setStatus(TenantStatus.ACTIVE);
    }

    @Test
    void createTenant_ShouldCreateTenant_WhenCodeIsUnique() {
        when(tenantRepository.existsByCode(anyString())).thenReturn(false);
        when(tenantRepository.save(any(Tenant.class))).thenReturn(tenant);
        when(tenantMapper.toDto(any(Tenant.class))).thenReturn(new TenantResponse());

        TenantResponse response = tenantService.createTenant(tenantRequest);

        assertNotNull(response);
        verify(tenantRepository).save(any(Tenant.class));
        verify(tenantConfigRepository, atLeastOnce()).save(any());
    }

    @Test
    void createTenant_ShouldThrowConflictException_WhenCodeAlreadyExists() {
        when(tenantRepository.existsByCode(anyString())).thenReturn(true);

        assertThrows(ConflictException.class, () -> tenantService.createTenant(tenantRequest));
    }

    @Test
    void updateTenantStatus_ShouldUpdate_WhenTransitionIsValid() {
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(tenantRepository.save(any(Tenant.class))).thenReturn(tenant);
        when(tenantMapper.toDto(any(Tenant.class))).thenReturn(new TenantResponse());

        TenantResponse response = tenantService.updateTenantStatus(tenantId, "INACTIVE");

        assertNotNull(response);
        assertEquals(TenantStatus.INACTIVE, tenant.getStatus());
    }

    @Test
    void updateTenantStatus_ShouldThrowValidationException_WhenTransitionIsInvalid() {
        tenant.setStatus(TenantStatus.SUSPENDED);
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));

        ValidationException exception = assertThrows(ValidationException.class, () -> tenantService.updateTenantStatus(tenantId, "INACTIVE"));
        assertTrue(exception.getMessage().contains("Reactivate the tenant first"));
    }

    @Test
    void updateTenant_ShouldThrowConflictException_WhenAnotherTenantHasSameCode() {
        TenantRequest updateRequest = new TenantRequest();
        updateRequest.setTenantCode("NEWCODE");
        
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(tenantRepository.existsByCode("NEWCODE")).thenReturn(true);

        assertThrows(ConflictException.class, () -> tenantService.updateTenant(tenantId, updateRequest));
    }

    @Test
    void updateTenant_ShouldSucceed_WhenCodeIsSame() {
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(tenantRepository.save(any(Tenant.class))).thenReturn(tenant);
        when(tenantMapper.toDto(any(Tenant.class))).thenReturn(new TenantResponse());

        tenantRequest.setTenantCode("TESTCODE"); // Same as current
        TenantResponse response = tenantService.updateTenant(tenantId, tenantRequest);

        assertNotNull(response);
        verify(tenantRepository, never()).existsByCode(anyString());
    }

    @Test
    void getTenantById_ShouldReturnTenant_WhenExists() {
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(tenantMapper.toDto(tenant)).thenReturn(new TenantResponse());

        TenantResponse response = tenantService.getTenantById(tenantId);

        assertNotNull(response);
    }

    @Test
    void getTenantById_ShouldThrowNotFound_WhenDoesNotExist() {
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> tenantService.getTenantById(tenantId));
    }
}
