package com.openbanking.platform.repository;

import com.openbanking.platform.entity.OAuthClient;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OAuthClientRepository extends BaseRepository<OAuthClient> {

    Optional<OAuthClient> findByTenantIdAndClientId(UUID tenantId, String clientId);

    List<OAuthClient> findAllByTenantId(UUID tenantId);

    long countByTenantId(UUID tenantId);
}
