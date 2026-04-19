package com.openbanking.platform.service;

import com.openbanking.platform.dto.account.AccountResponse;
import com.openbanking.platform.dto.account.BalanceResponse;
import com.openbanking.platform.entity.Account;
import com.openbanking.platform.exception.ForbiddenException;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.mapper.AccountMapper;
import com.openbanking.platform.repository.AccountRepository;
import com.openbanking.platform.security.AuthorizationService;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountMapper accountMapper;
    private final ConsentService consentService;
    private final AuthorizationService authorizationService;

    public List<AccountResponse> getAccounts(UUID tenantId, UUID userId, UUID clientId) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyScope("accounts.read");
        
        validateConsent(tenantId, userId, clientId);

        return accountRepository.findAllByTenantIdAndUserCredentialIdOrderByCreatedAtDesc(tenantId, userId)
                .stream()
                .map(accountMapper::toDto)
                .collect(Collectors.toList());
    }

    public AccountResponse getAccountById(UUID tenantId, UUID userId, UUID clientId, UUID accountId) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyScope("accounts.read");
        
        validateConsent(tenantId, userId, clientId);

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id: " + accountId));

        validateOwnership(account, tenantId, userId);

        return accountMapper.toDto(account);
    }

    public BalanceResponse getBalances(UUID tenantId, UUID userId, UUID clientId, UUID accountId) {
        authorizationService.verifyTenant(tenantId);
        authorizationService.verifyScope("accounts.read");
        
        validateConsent(tenantId, userId, clientId);

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id: " + accountId));

        validateOwnership(account, tenantId, userId);

        return BalanceResponse.builder()
                .accountId(account.getId())
                .currency(account.getCurrency())
                .availableBalance(account.getAvailableBalance())
                .currentBalance(account.getLedgerBalance())
                .updatedAt(account.getUpdatedAt())
                .build();
    }

    private void validateConsent(UUID tenantId, UUID userId, UUID clientId) {
        boolean hasConsent = consentService.validateConsent(tenantId, userId, clientId, "accounts.read");
        if (!hasConsent) {
            throw new ForbiddenException("No active consent for accounts.read");
        }
    }

    private void validateOwnership(Account account, UUID tenantId, UUID userId) {
        if (!account.getTenantId().equals(tenantId)) {
            throw new ForbiddenException("Access denied: Tenant mismatch");
        }
        if (!account.getUserCredentialId().equals(userId)) {
            throw new ForbiddenException("Access denied: User does not own this account");
        }
    }
}
