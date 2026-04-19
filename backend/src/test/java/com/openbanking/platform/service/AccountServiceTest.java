package com.openbanking.platform.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import com.openbanking.platform.dto.account.AccountResponse;
import com.openbanking.platform.dto.account.BalanceResponse;
import com.openbanking.platform.entity.Account;
import com.openbanking.platform.entity.enums.AccountStatus;
import com.openbanking.platform.exception.ForbiddenException;
import com.openbanking.platform.exception.ResourceNotFoundException;
import com.openbanking.platform.mapper.AccountMapper;
import com.openbanking.platform.repository.AccountRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private AccountMapper accountMapper;
    @Mock
    private ConsentService consentService;

    @InjectMocks
    private AccountService accountService;

    private UUID tenantId;
    private UUID userId;
    private UUID clientId;
    private UUID accountId;
    private Account account;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        userId = UUID.randomUUID();
        clientId = UUID.randomUUID();
        accountId = UUID.randomUUID();

        account = new Account();
        account.setId(accountId);
        account.setTenantId(tenantId);
        account.setUserCredentialId(userId);
        account.setAccountReference("REF123");
        account.setMaskedAccountNumber("****1234");
        account.setAccountType("SAVINGS");
        account.setCurrency("USD");
        account.setAvailableBalance(new BigDecimal("1000.00"));
        account.setLedgerBalance(new BigDecimal("1100.00"));
        account.setStatus(AccountStatus.ACTIVE);
    }

    @Test
    void getAccounts_ShouldReturnAccounts_WhenConsentExists() {
        when(consentService.validateConsent(tenantId, userId, clientId, "accounts.read")).thenReturn(true);
        when(accountRepository.findAllByTenantIdAndUserCredentialIdOrderByCreatedAtDesc(tenantId, userId))
                .thenReturn(List.of(account));
        when(accountMapper.toDto(account)).thenReturn(new AccountResponse());

        List<AccountResponse> result = accountService.getAccounts(tenantId, userId, clientId);

        assertNotNull(result);
        assertEquals(1, result.size());
    }

    @Test
    void getAccounts_ShouldThrowForbidden_WhenNoConsent() {
        when(consentService.validateConsent(tenantId, userId, clientId, "accounts.read")).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> accountService.getAccounts(tenantId, userId, clientId));
    }

    @Test
    void getAccountById_ShouldReturnAccount_WhenValid() {
        when(consentService.validateConsent(tenantId, userId, clientId, "accounts.read")).thenReturn(true);
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
        when(accountMapper.toDto(account)).thenReturn(new AccountResponse());

        AccountResponse result = accountService.getAccountById(tenantId, userId, clientId, accountId);

        assertNotNull(result);
    }

    @Test
    void getAccountById_ShouldThrowForbidden_WhenTenantMismatch() {
        account.setTenantId(UUID.randomUUID());
        when(consentService.validateConsent(tenantId, userId, clientId, "accounts.read")).thenReturn(true);
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        assertThrows(ForbiddenException.class, () -> accountService.getAccountById(tenantId, userId, clientId, accountId));
    }

    @Test
    void getBalances_ShouldReturnBalances_WhenValid() {
        when(consentService.validateConsent(tenantId, userId, clientId, "accounts.read")).thenReturn(true);
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

        BalanceResponse result = accountService.getBalances(tenantId, userId, clientId, accountId);

        assertNotNull(result);
        assertEquals(account.getAvailableBalance(), result.getAvailableBalance());
        assertEquals(account.getLedgerBalance(), result.getCurrentBalance());
    }
}
