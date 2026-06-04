package com.example.ledger.dto;

import java.math.BigDecimal;

public record WalletResponse(
        Long walletId,
        Long userId,
        String username,
        BigDecimal balance
) {
}
