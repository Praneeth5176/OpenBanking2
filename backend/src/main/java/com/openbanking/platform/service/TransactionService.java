package com.openbanking.platform.service;

import com.openbanking.platform.dto.transaction.TransactionResponse;
import com.openbanking.platform.entity.Transaction;
import com.openbanking.platform.entity.enums.TransactionDirection;
import com.openbanking.platform.exception.ForbiddenException;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.mapper.TransactionMapper;
import com.openbanking.platform.repository.TransactionRepository;
import com.openbanking.platform.security.AuthorizationService;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final TransactionMapper transactionMapper;
    private final AuthorizationService authorizationService;

    public Page<TransactionResponse> getTransactions(UUID tenantId, OffsetDateTime fromDate, OffsetDateTime toDate, TransactionDirection type, Pageable pageable) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyScope("transactions.read");
        
        Specification<Transaction> spec = buildSpecification(tenantId, null, fromDate, toDate, type);
        return transactionRepository.findAll(spec, pageable).map(transactionMapper::toDto);
    }

    public TransactionResponse getTransactionById(UUID tenantId, UUID transactionId) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyScope("transactions.read");
        
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found with id: " + transactionId));

        return transactionMapper.toDto(transaction);
    }

    public Page<TransactionResponse> getAccountTransactions(UUID tenantId, UUID accountId, OffsetDateTime fromDate, OffsetDateTime toDate, TransactionDirection type, Pageable pageable) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyScope("transactions.read");
        
        Specification<Transaction> spec = buildSpecification(tenantId, accountId, fromDate, toDate, type);
        return transactionRepository.findAll(spec, pageable).map(transactionMapper::toDto);
    }

    private Specification<Transaction> buildSpecification(UUID tenantId, UUID accountId, OffsetDateTime fromDate, OffsetDateTime toDate, TransactionDirection type) {
        return (root, query, cb) -> {
            Specification<Transaction> spec = Specification.where((r, q, c) -> c.equal(r.get("tenantId"), tenantId));

            if (accountId != null) {
                spec = spec.and((r, q, c) -> c.equal(r.get("accountId"), accountId));
            }

            if (fromDate != null) {
                spec = spec.and((r, q, c) -> c.greaterThanOrEqualTo(r.get("transactionTime"), fromDate));
            }

            if (toDate != null) {
                spec = spec.and((r, q, c) -> c.lessThanOrEqualTo(r.get("transactionTime"), toDate));
            }

            if (type != null) {
                spec = spec.and((r, q, c) -> c.equal(r.get("direction"), type));
            }

            return spec.toPredicate(root, query, cb);
        };
    }
}
