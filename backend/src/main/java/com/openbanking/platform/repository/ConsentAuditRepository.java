package com.openbanking.platform.repository;

import com.openbanking.platform.entity.ConsentAudit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public interface ConsentAuditRepository extends BaseRepository<ConsentAudit> {
    List<ConsentAudit> findAllByConsentIdOrderByChangedAtDesc(UUID consentId);
}
