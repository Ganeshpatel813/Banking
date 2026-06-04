package com.example.ledger.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(
        String transactionId,
        String type,
        BigDecimal amount,
        BigDecimal resultingBalance,
        Instant occurredAt
) {
}
