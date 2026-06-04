package com.example.ledger.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record LedgerEntryResponse(
        Long entryId,
        String transactionId,
        String transactionType,
        Long walletId,
        Long userId,
        String username,
        String direction,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String memo,
        Instant createdAt
) {
}
