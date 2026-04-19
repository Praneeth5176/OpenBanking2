package com.openbanking.platform.repository;

import com.openbanking.platform.entity.AccountLink;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountLinkRepository extends JpaRepository<AccountLink, UUID> {
    List<AccountLink> findAllByTenantIdAndAccountId(UUID tenantId, UUID accountId);
    Optional<AccountLink> findByTenantIdAndAccountIdAndProviderName(UUID tenantId, UUID accountId, String providerName);
}
