package com.yourname.ledger.transfer.dto;

import com.yourname.ledger.transfer.Transfer;

import java.time.Instant;
import java.util.UUID;

public record TransferResponse(
        UUID id,
        UUID fromAccountId,
        UUID toAccountId,
        long amountMinor,
        String currency,
        String status,
        Instant createdAt,
        Instant updatedAt
) {
    public static TransferResponse from(Transfer t) {
        return new TransferResponse(
                t.getId(),
                t.getFromAccount().getId(),
                t.getToAccount().getId(),
                t.getAmountMinor(),
                t.getCurrency(),
                t.getStatus().name(),
                t.getCreatedAt(),
                t.getUpdatedAt()
        );
    }
}