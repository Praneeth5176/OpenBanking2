package com.openbanking.platform.entity;

import com.openbanking.platform.entity.enums.AccountLinkStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "account_links", uniqueConstraints = {
        @UniqueConstraint(name = "uk_account_links_external", columnNames = {"tenant_id", "provider_name", "external_account_id"})
})
public class AccountLink extends BaseEntity {

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "provider_name", nullable = false, length = 120)
    private String providerName;

    @Column(name = "external_account_id", nullable = false, length = 128)
    private String externalAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "link_status", nullable = false, length = 32)
    private AccountLinkStatus linkStatus;

    @Column(name = "linked_at", nullable = false)
    private OffsetDateTime linkedAt;

    @Column(name = "unlinked_at")
    private OffsetDateTime unlinkedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "provider_metadata", columnDefinition = "jsonb")
    private String providerMetadata;
}
