package com.openbanking.platform.dto.payment;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentRequest {

    @NotNull(message = "Debtor account ID is required")
    private UUID debtorAccountId;

    @NotBlank(message = "Creditor account number is required")
    @Size(max = 64)
    private String creditorAccountNumberMasked;

    @NotBlank(message = "Creditor name is required")
    @Size(max = 150)
    private String creditorName;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    private BigDecimal amount;

    @NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3)
    private String currency;

    @Size(max = 128)
    private String externalReference;

    @NotBlank(message = "Idempotency key is required")
    @Size(max = 128)
    private String idempotencyKey;
}
