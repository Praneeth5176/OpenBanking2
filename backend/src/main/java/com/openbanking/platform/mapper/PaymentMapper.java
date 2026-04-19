package com.openbanking.platform.mapper;

import com.openbanking.platform.dto.payment.PaymentResponse;
import com.openbanking.platform.entity.Payment;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {

    public PaymentResponse toDto(Payment payment) {
        if (payment == null) {
            return null;
        }

        PaymentResponse response = new PaymentResponse();
        response.setId(payment.getId());
        response.setTenantId(payment.getTenantId());
        response.setDebtorAccountId(payment.getDebtorAccountId());
        response.setCreditorAccountNumberMasked(payment.getCreditorAccountNumberMasked());
        response.setCreditorName(payment.getCreditorName());
        response.setAmount(payment.getAmount());
        response.setCurrency(payment.getCurrency());
        response.setStatus(payment.getStatus());
        response.setExternalReference(payment.getExternalReference());
        response.setFailureReason(payment.getFailureReason());
        response.setIdempotencyKey(payment.getIdempotencyKey());
        response.setInitiatedAt(payment.getInitiatedAt());
        response.setCompletedAt(payment.getCompletedAt());
        response.setCreatedAt(payment.getCreatedAt());

        return response;
    }
}
