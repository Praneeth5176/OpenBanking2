package com.openbanking.platform.repository;

import com.openbanking.platform.entity.PaymentStatusHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentStatusHistoryRepository extends JpaRepository<PaymentStatusHistory, UUID> {
    List<PaymentStatusHistory> findByPaymentIdOrderByChangedAtAsc(UUID paymentId);
}
