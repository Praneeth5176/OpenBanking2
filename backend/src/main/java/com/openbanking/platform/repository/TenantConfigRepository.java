package com.openbanking.platform.repository;

import com.openbanking.platform.entity.TenantConfig;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TenantConfigRepository extends JpaRepository<TenantConfig, UUID> {
    List<TenantConfig> findByTenantId(UUID tenantId);
    Optional<TenantConfig> findByTenantIdAndConfigKey(UUID tenantId, String configKey);
}
