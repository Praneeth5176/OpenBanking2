package com.openbanking.platform.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.openbanking.platform.dto.audit.AuditLogResponse;
import com.openbanking.platform.entity.AuditLog;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.repository.AuditLogRepository;
import com.openbanking.platform.security.AuthorizationService;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;
    private final AuthorizationService authorizationService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(UUID tenantId, String actorType, String actorId, String action, 
                    String resourceType, String resourceId, String requestId, Object details) {
        try {
            AuditLog auditLog = new AuditLog();
            auditLog.setTenantId(tenantId != null ? tenantId : new UUID(0L, 0L));
            auditLog.setActorType(actorType);
            auditLog.setActorId(actorId);
            auditLog.setAction(action);
            auditLog.setResourceType(resourceType);
            auditLog.setResourceId(resourceId);
            auditLog.setRequestId(requestId);
            auditLog.setEventTime(OffsetDateTime.now(ZoneOffset.UTC));
            
            if (details != null) {
                auditLog.setDetailsJson(objectMapper.writeValueAsString(details));
            }

            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            log.error("Failed to write audit log: {}", e.getMessage(), e);
        }
    }

    public Page<AuditLogResponse> getAuditLogs(UUID tenantId, Specification<AuditLog> spec, Pageable pageable) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyRole("ADMIN", "TENANT_ADMIN", "SUPPORT");
        
        Specification<AuditLog> tenantSpec = (root, query, cb) -> cb.equal(root.get("tenantId"), tenantId);
        return auditLogRepository.findAll(Specification.where(tenantSpec).and(spec), pageable)
                .map(this::toResponse);
    }

    public AuditLogResponse getAuditLogById(UUID tenantId, UUID id) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyRole("ADMIN", "TENANT_ADMIN", "SUPPORT");
        
        return auditLogRepository.findById(id)
                .filter(log -> log.getTenantId().equals(tenantId))
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Audit log not found with id: " + id));
    }

    private AuditLogResponse toResponse(AuditLog auditLog) {
        AuditLogResponse response = new AuditLogResponse();
        response.setId(auditLog.getId());
        response.setTenantId(auditLog.getTenantId());
        response.setActorType(auditLog.getActorType());
        response.setActorId(auditLog.getActorId());
        response.setAction(auditLog.getAction());
        response.setResourceType(auditLog.getResourceType());
        response.setResourceId(auditLog.getResourceId());
        response.setRequestId(auditLog.getRequestId());
        response.setDetailsJson(auditLog.getDetailsJson());
        response.setEventTime(auditLog.getEventTime());
        return response;
    }
}
