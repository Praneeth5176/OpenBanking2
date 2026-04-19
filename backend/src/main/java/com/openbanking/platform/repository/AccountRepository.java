package com.openbanking.platform.repository;

import com.openbanking.platform.entity.Account;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID> {
    List<Account> findAllByTenantIdAndUserCredentialIdOrderByCreatedAtDesc(UUID tenantId, UUID userCredentialId);
    Optional<Account> findByTenantIdAndId(UUID tenantId, UUID id);
    long countByTenantId(UUID tenantId);
}
