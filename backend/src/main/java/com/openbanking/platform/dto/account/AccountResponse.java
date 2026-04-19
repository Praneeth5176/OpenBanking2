package com.openbanking.platform.dto.account;

import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AccountResponse {
    private UUID id;
    private String accountReference;
    private String maskedAccountNumber;
    private String accountType;
    private String currency;
    private BigDecimal availableBalance;
    private BigDecimal currentBalance;
    private String status;
    private String ownerName;
}
