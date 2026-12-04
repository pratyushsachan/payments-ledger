package com.yourname.ledger.account.dto;

import com.yourname.ledger.account.Account;

import java.time.Instant;
import java.util.UUID;

public record AccountResponse(
        UUID id,
        String currency,
        long balanceMinor,
        long version,
        Instant createdAt
) {
    public static AccountResponse from(Account a) {
        return new AccountResponse(a.getId(), a.getCurrency(), a.getBalanceMinor(), a.getVersion(), a.getCreatedAt());
    }
}