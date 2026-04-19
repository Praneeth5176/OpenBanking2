package com.openbanking.platform.dto.dashboard;

import com.openbanking.platform.dto.audit.AuditLogResponse;
import com.openbanking.platform.dto.payment.PaymentResponse;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class DashboardResponse {
    private List<MetricResponse> metrics;
    private List<ChartPointResponse> paymentsTrend;
    private List<ChartPointResponse> transactionVolume;
    private List<PaymentResponse> recentPayments;
    private List<AuditLogResponse> recentAuditLogs;
}
