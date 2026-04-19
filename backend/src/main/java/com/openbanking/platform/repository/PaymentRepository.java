package com.openbanking.platform.repository;

import com.openbanking.platform.entity.Payment;
import com.openbanking.platform.entity.enums.PaymentStatus;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID>, JpaSpecificationExecutor<Payment> {
    Optional<Payment> findByTenantIdAndIdempotencyKey(UUID tenantId, String idempotencyKey);

    List<Payment> findAllByTenantIdAndDebtorAccountIdAndStatusInAndCreatedAtAfter(
            UUID tenantId, UUID debtorAccountId, List<PaymentStatus> statuses, OffsetDateTime since);
}
