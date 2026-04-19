package com.openbanking.platform.controller;

import com.openbanking.platform.dto.response.ApiResponse;
import com.openbanking.platform.dto.transaction.TransactionResponse;
import com.openbanking.platform.entity.enums.TransactionDirection;
import com.openbanking.platform.service.TransactionService;
import com.openbanking.platform.util.ApiResponses;
import java.time.OffsetDateTime;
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
@RequestMapping("/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping
    public ApiResponse<Page<TransactionResponse>> getTransactions(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime toDate,
            @RequestParam(required = false) TransactionDirection type,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<TransactionResponse> response = transactionService.getTransactions(tenantId, fromDate, toDate, type, pageable);
        return ApiResponses.success("Transactions retrieved", response);
    }

    @GetMapping("/{transactionId}")
    public ApiResponse<TransactionResponse> getTransaction(
            @RequestHeader("X-Tenant-Id") UUID tenantId,
            @PathVariable UUID transactionId) {
        TransactionResponse response = transactionService.getTransactionById(tenantId, transactionId);
        return ApiResponses.success("Transaction retrieved", response);
    }
}
