package com.openbanking.platform.entity;

import com.openbanking.platform.entity.enums.TenantStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

@Getter
@Setter
@Entity
@Table(name = "tenants", uniqueConstraints = {
        @UniqueConstraint(name = "uk_tenants_code", columnNames = "code"),
        @UniqueConstraint(name = "uk_tenants_name", columnNames = "name")
})
public class Tenant extends BaseEntity {

    @Column(name = "code", nullable = false, length = 64)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private TenantStatus status;

    @Column(name = "plan", nullable = false, length = 32)
    private String plan;

    @Column(name = "region", nullable = false, length = 64)
    private String region;

    @Column(name = "payments_enabled", nullable = false)
    private boolean paymentsEnabled;

    @Column(name = "accounts_enabled", nullable = false)
    private boolean accountsEnabled;

    @Column(name = "transactions_enabled", nullable = false)
    private boolean transactionsEnabled;

    @Column(name = "domain_name", length = 255)
    private String domainName;

    @Column(name = "contact_email", length = 255)
    private String contactEmail;
}
