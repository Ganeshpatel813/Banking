package com.example.ledger.controller;

import com.example.ledger.dto.MoneyRequest;
import com.example.ledger.dto.TransactionResponse;
import com.example.ledger.dto.TransferRequest;
import com.example.ledger.dto.WalletResponse;
import com.example.ledger.security.UserPrincipal;
import com.example.ledger.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping("/me")
    public WalletResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return walletService.currentWallet(principal.getUsername());
    }

    @PostMapping("/deposit")
    public TransactionResponse deposit(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody MoneyRequest request
    ) {
        return walletService.deposit(principal.getUsername(), idempotencyKey, request);
    }

    @PostMapping("/withdraw")
    public TransactionResponse withdraw(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody MoneyRequest request
    ) {
        return walletService.withdraw(principal.getUsername(), idempotencyKey, request);
    }

    @PostMapping("/transfer")
    public TransactionResponse transfer(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody TransferRequest request
    ) {
        return walletService.transfer(principal.getUsername(), idempotencyKey, request);
    }
}
