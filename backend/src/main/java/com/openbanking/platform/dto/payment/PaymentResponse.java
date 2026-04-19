package com.openbanking.platform.dto.payment;

import com.openbanking.platform.entity.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentResponse {
    private UUID id;
    private UUID tenantId;
    private UUID debtorAccountId;
    private String creditorAccountNumberMasked;
    private String creditorName;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus status;
    private String externalReference;
    private String failureReason;
    private String idempotencyKey;
    private OffsetDateTime initiatedAt;
    private OffsetDateTime completedAt;
    private OffsetDateTime createdAt;
}
