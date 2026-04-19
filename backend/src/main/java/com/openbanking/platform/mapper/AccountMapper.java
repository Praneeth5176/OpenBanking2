package com.openbanking.platform.mapper;

import com.openbanking.platform.dto.account.AccountResponse;
import com.openbanking.platform.entity.Account;
import org.springframework.stereotype.Component;

@Component
public class AccountMapper {

    public AccountResponse toDto(Account account) {
        if (account == null) {
            return null;
        }

        AccountResponse response = new AccountResponse();
        response.setId(account.getId());
        response.setAccountReference(account.getAccountReference());
        response.setMaskedAccountNumber(account.getMaskedAccountNumber());
        response.setAccountType(account.getAccountType());
        response.setCurrency(account.getCurrency());
        response.setAvailableBalance(account.getAvailableBalance());
        response.setCurrentBalance(account.getLedgerBalance()); // Assuming ledgerBalance is currentBalance
        response.setStatus(account.getStatus().name());
        response.setOwnerName(account.getOwnerName());

        return response;
    }
}
