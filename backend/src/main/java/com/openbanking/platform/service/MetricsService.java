package com.openbanking.platform.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class MetricsService {

    private final Counter paymentSuccessCounter;
    private final Counter paymentFailedCounter;
    private final Counter accountCreatedCounter;
    private final Counter authFailureCounter;

    public MetricsService(MeterRegistry registry) {
        this.paymentSuccessCounter = Counter.builder("banking.payments.success.total")
                .description("Total number of successful payments")
                .register(registry);

        this.paymentFailedCounter = Counter.builder("banking.payments.failed.total")
                .description("Total number of failed payments")
                .register(registry);

        this.accountCreatedCounter = Counter.builder("banking.accounts.created.total")
                .description("Total number of accounts created")
                .register(registry);

        this.authFailureCounter = Counter.builder("banking.auth.failures.total")
                .description("Total number of authentication failures")
                .register(registry);
    }

    public void recordPaymentSuccess(UUID tenantId) {
        paymentSuccessCounter.increment();
    }

    public void recordPaymentFailure(UUID tenantId, String reason) {
        paymentFailedCounter.increment();
    }

    public void recordAccountCreated(UUID tenantId) {
        accountCreatedCounter.increment();
    }

    public void recordAuthFailure(String type) {
        authFailureCounter.increment();
    }
}
