package com.openbanking.platform.entity;

import com.openbanking.platform.entity.enums.TransactionDirection;
import com.openbanking.platform.entity.enums.TransactionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_transactions_tenant_account_time", columnList = "tenant_id, account_id, transaction_time"),
        @Index(name = "idx_transactions_tenant_reference", columnList = "tenant_id, reference_number")
})
public class Transaction extends BaseEntity {

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "reference_number", length = 128)
    private String referenceNumber;

    @Column(name = "transaction_type", nullable = false, length = 64)
    private String transactionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 32)
    private TransactionDirection direction;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private TransactionStatus status;

    @Column(name = "amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "transaction_time", nullable = false)
    private OffsetDateTime transactionTime;

    @Column(name = "value_time")
    private OffsetDateTime valueTime;

    @Column(name = "merchant_name", length = 255)
    private String merchantName;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "running_balance", precision = 19, scale = 4)
    private BigDecimal runningBalance;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "transaction_metadata", columnDefinition = "jsonb")
    private String transactionMetadata;
}
