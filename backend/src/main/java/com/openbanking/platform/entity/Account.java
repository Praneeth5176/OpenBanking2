package com.openbanking.platform.entity;

import com.openbanking.platform.entity.enums.AccountStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "accounts", uniqueConstraints = {
        @UniqueConstraint(name = "uk_accounts_reference", columnNames = {"tenant_id", "account_reference"})
})
public class Account extends BaseEntity {

    @Column(name = "user_credential_id", nullable = false)
    private UUID userCredentialId;

    @Column(name = "account_reference", nullable = false, length = 128)
    private String accountReference;

    @Column(name = "masked_account_number", nullable = false, length = 64)
    private String maskedAccountNumber;

    @Column(name = "account_type", nullable = false, length = 64)
    private String accountType;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "available_balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal availableBalance;

    @Column(name = "ledger_balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal ledgerBalance;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private AccountStatus status;

    @Column(name = "owner_name", length = 150)
    private String ownerName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "account_metadata", columnDefinition = "jsonb")
    private String accountMetadata;
}
