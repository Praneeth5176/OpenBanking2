package com.openbanking.platform.mapper;

import com.openbanking.platform.dto.transaction.TransactionResponse;
import com.openbanking.platform.entity.Transaction;
import org.springframework.stereotype.Component;

@Component
public class TransactionMapper {

    public TransactionResponse toDto(Transaction transaction) {
        if (transaction == null) {
            return null;
        }

        TransactionResponse response = new TransactionResponse();
        response.setId(transaction.getId());
        response.setTenantId(transaction.getTenantId());
        response.setAccountId(transaction.getAccountId());
        response.setType(transaction.getTransactionType());
        response.setDirection(transaction.getDirection());
        response.setAmount(transaction.getAmount());
        response.setCurrency(transaction.getCurrency());
        response.setDescription(transaction.getDescription());
        response.setTransactionTime(transaction.getTransactionTime());
        response.setMerchantName(transaction.getMerchantName());
        response.setReferenceNumber(transaction.getReferenceNumber());
        response.setStatus(transaction.getStatus());

        return response;
    }
}
