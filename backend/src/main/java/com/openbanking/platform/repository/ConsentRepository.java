package com.openbanking.platform.repository;

import com.openbanking.platform.entity.Consent;
import com.openbanking.platform.entity.enums.ConsentStatus;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public interface ConsentRepository extends BaseRepository<Consent> {
    Optional<Consent> findByTenantIdAndId(UUID tenantId, UUID id);
    
    Optional<Consent> findByTenantIdAndUserCredentialIdAndOauthClientIdAndStatus(
            UUID tenantId, UUID userCredentialId, UUID oauthClientId, ConsentStatus status);

    List<Consent> findAllByStatusInAndExpiresAtBefore(Collection<ConsentStatus> statuses, OffsetDateTime now);

    long countByTenantId(UUID tenantId);
}
