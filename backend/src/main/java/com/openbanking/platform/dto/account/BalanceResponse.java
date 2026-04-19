package com.openbanking.platform.dto.account;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class BalanceResponse {
    private UUID accountId;
    private String currency;
    private BigDecimal availableBalance;
    private BigDecimal currentBalance;
    private OffsetDateTime updatedAt;
}
