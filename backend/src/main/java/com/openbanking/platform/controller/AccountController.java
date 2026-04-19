package com.openbanking.platform.controller;

import com.openbanking.platform.dto.account.AccountResponse;
import com.openbanking.platform.dto.account.BalanceResponse;
import com.openbanking.platform.dto.response.ApiResponse;
import com.openbanking.platform.dto.transaction.TransactionResponse;
import com.openbanking.platform.entity.enums.TransactionDirection;
import com.openbanking.platform.service.AccountService;
import com.openbanking.platform.service.TransactionService;
import com.openbanking.platform.util.ApiResponses;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final TransactionService transactionService;

    @GetMapping
    public ApiResponse<List<AccountResponse>> getAccounts(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @RequestParam UUID userId,
            @RequestParam UUID clientId) {
        List<AccountResponse> response = accountService.getAccounts(tenantId, userId, clientId);
        return ApiResponses.success("Accounts retrieved successfully", response);
    }

    @GetMapping("/{accountId}")
    public ApiResponse<AccountResponse> getAccount(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @PathVariable UUID accountId,
            @RequestParam UUID userId,
            @RequestParam UUID clientId) {
        AccountResponse response = accountService.getAccountById(tenantId, userId, clientId, accountId);
        return ApiResponses.success("Account retrieved successfully", response);
    }

    @GetMapping("/{accountId}/balances")
    public ApiResponse<BalanceResponse> getBalances(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @PathVariable UUID accountId,
            @RequestParam UUID userId,
            @RequestParam UUID clientId) {
        BalanceResponse response = accountService.getBalances(tenantId, userId, clientId, accountId);
        return ApiResponses.success("Balances retrieved successfully", response);
    }

    @GetMapping("/{accountId}/transactions")
    public ApiResponse<Page<TransactionResponse>> getAccountTransactions(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @PathVariable UUID accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime toDate,
            @RequestParam(required = false) TransactionDirection type,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<TransactionResponse> response = transactionService.getAccountTransactions(tenantId, accountId, fromDate, toDate, type, pageable);
        return ApiResponses.success("Transactions retrieved successfully", response);
    }
}
