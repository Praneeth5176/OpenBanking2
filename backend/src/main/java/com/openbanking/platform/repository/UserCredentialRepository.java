package com.openbanking.platform.repository;

import com.openbanking.platform.entity.UserCredential;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserCredentialRepository extends BaseRepository<UserCredential> {

    @Query("""
            select uc
            from UserCredential uc
            where uc.tenantId = :tenantId
              and (lower(uc.username) = lower(:identifier) or lower(uc.email) = lower(:identifier))
            """)
    Optional<UserCredential> findByTenantIdAndIdentifier(
            @Param("tenantId") UUID tenantId,
            @Param("identifier") String identifier
    );
}
