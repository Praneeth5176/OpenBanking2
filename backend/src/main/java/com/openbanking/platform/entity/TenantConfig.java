package com.openbanking.platform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "tenant_configs", uniqueConstraints = {
        @UniqueConstraint(name = "uk_tenant_configs_key", columnNames = {"tenant_id", "config_key"})
})
public class TenantConfig extends BaseEntity {

    @Column(name = "config_key", nullable = false, length = 120)
    private String configKey;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "config_value", nullable = false, columnDefinition = "jsonb")
    private String configValue;

    @Column(name = "encrypted", nullable = false)
    private boolean encrypted;

    @Column(name = "description", length = 255)
    private String description;
}
