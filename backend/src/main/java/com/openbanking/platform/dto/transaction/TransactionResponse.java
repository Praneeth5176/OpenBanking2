package com.openbanking.platform.dto.transaction;

import com.openbanking.platform.entity.enums.TransactionDirection;
import com.openbanking.platform.entity.enums.TransactionStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TransactionResponse {
    private UUID id;
    private UUID tenantId;
    private UUID accountId;
    private String type; // maps to Transaction.transactionType
    private TransactionDirection direction;
    private BigDecimal amount;
    private String currency;
    private String description;
    private OffsetDateTime transactionTime;
    private String merchantName;
    private String referenceNumber;
    private TransactionStatus status;
}
