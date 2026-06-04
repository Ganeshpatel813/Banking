package com.example.ledger.dto;

import java.math.BigDecimal;

public record LedgerSummaryResponse(
        BigDecimal totalDebits,
        BigDecimal totalCredits,
        boolean balanced,
        long entryCount
) {
}
