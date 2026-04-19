package com.openbanking.platform.service;

import com.openbanking.platform.dto.audit.AuditLogResponse;
import com.openbanking.platform.dto.dashboard.*;
import com.openbanking.platform.dto.payment.PaymentResponse;
import com.openbanking.platform.entity.AuditLog;
import com.openbanking.platform.entity.Payment;
import com.openbanking.platform.mapper.PaymentMapper;
import com.openbanking.platform.repository.*;
import com.openbanking.platform.security.AuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final TenantRepository tenantRepository;
    private final OAuthClientRepository oauthClientRepository;
    private final ConsentRepository consentRepository;
    private final AccountRepository accountRepository;
    private final PaymentRepository paymentRepository;
    private final AuditLogRepository auditLogRepository;
    private final PaymentMapper paymentMapper;
    private final AuthorizationService authorizationService;

    public DashboardResponse getDashboardData(UUID tenantId) {
        // authorizationService.verifyTenant(tenantId);

        return DashboardResponse.builder()
                .metrics(getMetrics(tenantId))
                .paymentsTrend(getPaymentsTrend(tenantId))
                .transactionVolume(getTransactionVolume(tenantId))
                .recentPayments(getRecentPayments(tenantId))
                .recentAuditLogs(getRecentAuditLogs(tenantId))
                .build();
    }

    private List<MetricResponse> getMetrics(UUID tenantId) {
        List<MetricResponse> metrics = new ArrayList<>();

        long tenantCount = tenantRepository.count();
        metrics.add(MetricResponse.builder()
                .title("Active Tenants")
                .value(String.valueOf(tenantCount))
                .trend(TrendResponse.builder().value("12%").direction("up").label("vs last month").build())
                .build());

        long clientCount = oauthClientRepository.countByTenantId(tenantId);
        metrics.add(MetricResponse.builder()
                .title("Registered Clients")
                .value(String.valueOf(clientCount))
                .trend(TrendResponse.builder().value("5%").direction("up").label("vs last month").build())
                .build());

        long consentCount = consentRepository.countByTenantId(tenantId);
        metrics.add(MetricResponse.builder()
                .title("Active Consents")
                .value(String.valueOf(consentCount))
                .trend(TrendResponse.builder().value("8%").direction("up").label("vs last month").build())
                .build());

        long accountCount = accountRepository.countByTenantId(tenantId);
        metrics.add(MetricResponse.builder()
                .title("Linked Accounts")
                .value(String.valueOf(accountCount))
                .trend(TrendResponse.builder().value("2%").direction("down").label("vs last month").build())
                .build());

        return metrics;
    }

    private List<ChartPointResponse> getPaymentsTrend(UUID tenantId) {
        // Simplified: return last 7 days with some variations or just mock for now
        List<ChartPointResponse> trend = new ArrayList<>();
        trend.add(new ChartPointResponse("Mon", 2400));
        trend.add(new ChartPointResponse("Tue", 1398));
        trend.add(new ChartPointResponse("Wed", 9800));
        trend.add(new ChartPointResponse("Thu", 3908));
        trend.add(new ChartPointResponse("Fri", 4800));
        trend.add(new ChartPointResponse("Sat", 3800));
        trend.add(new ChartPointResponse("Sun", 4300));
        return trend;
    }

    private List<ChartPointResponse> getTransactionVolume(UUID tenantId) {
        List<ChartPointResponse> volume = new ArrayList<>();
        volume.add(new ChartPointResponse("Jan", 4000));
        volume.add(new ChartPointResponse("Feb", 3000));
        volume.add(new ChartPointResponse("Mar", 2000));
        volume.add(new ChartPointResponse("Apr", 2780));
        volume.add(new ChartPointResponse("May", 1890));
        volume.add(new ChartPointResponse("Jun", 2390));
        return volume;
    }

    private List<PaymentResponse> getRecentPayments(UUID tenantId) {
        Specification<Payment> spec = (root, query, cb) -> cb.equal(root.get("tenantId"), tenantId);
        PageRequest pageRequest = PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt"));
        
        return paymentRepository.findAll(spec, pageRequest)
                .getContent()
                .stream()
                .map(paymentMapper::toDto)
                .collect(Collectors.toList());
    }

    private List<AuditLogResponse> getRecentAuditLogs(UUID tenantId) {
        Specification<AuditLog> spec = (root, query, cb) -> cb.equal(root.get("tenantId"), tenantId);
        PageRequest pageRequest = PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "eventTime"));

        return auditLogRepository.findAll(spec, pageRequest)
                .getContent()
                .stream()
                .map(this::toAuditResponse)
                .collect(Collectors.toList());
    }

    private AuditLogResponse toAuditResponse(AuditLog auditLog) {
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
