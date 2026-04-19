package com.openbanking.platform.entity;

import com.openbanking.platform.entity.enums.OAuthClientStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "oauth_clients", uniqueConstraints = {
        @UniqueConstraint(name = "uk_oauth_clients_client_id", columnNames = {"tenant_id", "client_id"})
})
public class OAuthClient extends BaseEntity {

    @Column(name = "client_id", nullable = false, length = 128)
    private String clientId;

    @Column(name = "client_name", nullable = false, length = 150)
    private String clientName;

    @Column(name = "client_secret_hash", nullable = false, length = 255)
    private String clientSecretHash;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "redirect_uris", nullable = false, columnDefinition = "jsonb")
    private String redirectUris;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "scopes", nullable = false, columnDefinition = "jsonb")
    private String scopes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "grant_types", nullable = false, columnDefinition = "jsonb")
    private String grantTypes;

    @Column(name = "authentication_method", nullable = false, length = 64)
    private String authenticationMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private OAuthClientStatus status;

    @Column(name = "access_token_ttl_seconds", nullable = false)
    private Integer accessTokenTtlSeconds;

    @Column(name = "refresh_token_ttl_seconds", nullable = false)
    private Integer refreshTokenTtlSeconds;
}
