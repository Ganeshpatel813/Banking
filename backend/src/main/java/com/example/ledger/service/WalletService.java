package com.example.ledger.service;

import com.example.ledger.dto.MoneyRequest;
import com.example.ledger.dto.TransactionResponse;
import com.example.ledger.dto.TransferRequest;
import com.example.ledger.dto.WalletResponse;
import com.example.ledger.entity.Wallet;
import com.example.ledger.exception.BadRequestException;
import com.example.ledger.exception.ResourceNotFoundException;
import com.example.ledger.repository.WalletRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final IdempotencyService idempotencyService;
    private final FinancialPostingService financialPostingService;

    public WalletService(
            WalletRepository walletRepository,
            IdempotencyService idempotencyService,
            FinancialPostingService financialPostingService
    ) {
        this.walletRepository = walletRepository;
        this.idempotencyService = idempotencyService;
        this.financialPostingService = financialPostingService;
    }

    @Transactional(readOnly = true)
    public WalletResponse currentWallet(String username) {
        Wallet wallet = walletRepository.findByOwnerUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));
        return toWalletResponse(wallet);
    }

    public TransactionResponse deposit(String username, String idempotencyKey, MoneyRequest request) {
        MoneyRequest normalized = new MoneyRequest(normalize(request.amount()));
        String hash = idempotencyService.requestHash(username, "deposit", normalized);
        return idempotencyService.execute(
                username,
                idempotencyKey,
                hash,
                TransactionResponse.class,
                () -> financialPostingService.postDeposit(username, normalized.amount(), idempotencyKey, hash)
        );
    }

    public TransactionResponse withdraw(String username, String idempotencyKey, MoneyRequest request) {
        MoneyRequest normalized = new MoneyRequest(normalize(request.amount()));
        String hash = idempotencyService.requestHash(username, "withdraw", normalized);
        return idempotencyService.execute(
                username,
                idempotencyKey,
                hash,
                TransactionResponse.class,
                () -> financialPostingService.postWithdrawal(username, normalized.amount(), idempotencyKey, hash)
        );
    }

    public TransactionResponse transfer(String username, String idempotencyKey, TransferRequest request) {
        TransferRequest normalized = new TransferRequest(request.receiverUserId(), normalize(request.amount()), cleanMemo(request.memo()));
        String hash = idempotencyService.requestHash(username, "transfer", normalized);
        return idempotencyService.execute(
                username,
                idempotencyKey,
                hash,
                TransactionResponse.class,
                () -> financialPostingService.postTransfer(username, normalized, idempotencyKey, hash)
        );
    }

    private WalletResponse toWalletResponse(Wallet wallet) {
        return new WalletResponse(
                wallet.getId(),
                wallet.getOwner().getId(),
                wallet.getOwner().getUsername(),
                wallet.getBalance()
        );
    }

    private BigDecimal normalize(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new BadRequestException("Amount must be positive");
        }
        return amount.setScale(4, RoundingMode.UNNECESSARY);
    }

    private String cleanMemo(String memo) {
        if (memo == null || memo.isBlank()) {
            return null;
        }
        return memo.trim();
    }
}
