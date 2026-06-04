package com.example.ledger.service;

import com.example.ledger.dto.TransactionResponse;
import com.example.ledger.dto.TransferRequest;
import com.example.ledger.entity.LedgerDirection;
import com.example.ledger.entity.LedgerEntry;
import com.example.ledger.entity.LedgerTransaction;
import com.example.ledger.entity.TransactionType;
import com.example.ledger.entity.Wallet;
import com.example.ledger.exception.BadRequestException;
import com.example.ledger.exception.ResourceNotFoundException;
import com.example.ledger.repository.LedgerTransactionRepository;
import com.example.ledger.repository.UserRepository;
import com.example.ledger.repository.WalletRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FinancialPostingService {

    private static final String TREASURY_USERNAME = "treasury";

    private final WalletRepository walletRepository;
    private final UserRepository userRepository;
    private final LedgerTransactionRepository ledgerTransactionRepository;

    public FinancialPostingService(
            WalletRepository walletRepository,
            UserRepository userRepository,
            LedgerTransactionRepository ledgerTransactionRepository
    ) {
        this.walletRepository = walletRepository;
        this.userRepository = userRepository;
        this.ledgerTransactionRepository = ledgerTransactionRepository;
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public TransactionResponse postDeposit(String username, BigDecimal amount, String idempotencyKey, String requestHash) {
        Wallet treasury = treasuryWalletForUpdate();
        Wallet wallet = walletRepository.findByOwnerUsernameForUpdate(username)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        treasury.debit(amount);
        wallet.credit(amount);

        LedgerTransaction transaction = new LedgerTransaction(TransactionType.DEPOSIT, idempotencyKey, requestHash, "Wallet deposit");
        transaction.addEntry(new LedgerEntry(treasury, LedgerDirection.DEBIT, amount, treasury.getBalance(), "Treasury funding source"));
        transaction.addEntry(new LedgerEntry(wallet, LedgerDirection.CREDIT, amount, wallet.getBalance(), "Deposit to " + username));
        ledgerTransactionRepository.save(transaction);
        return new TransactionResponse(transaction.getId(), transaction.getType().name(), amount, wallet.getBalance(), transaction.getOccurredAt());
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public TransactionResponse postWithdrawal(String username, BigDecimal amount, String idempotencyKey, String requestHash) {
        Wallet treasury = treasuryWalletForUpdate();
        Wallet wallet = walletRepository.findByOwnerUsernameForUpdate(username)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        wallet.debit(amount);
        treasury.credit(amount);

        LedgerTransaction transaction = new LedgerTransaction(TransactionType.WITHDRAWAL, idempotencyKey, requestHash, "Wallet withdrawal");
        transaction.addEntry(new LedgerEntry(wallet, LedgerDirection.DEBIT, amount, wallet.getBalance(), "Withdrawal from " + username));
        transaction.addEntry(new LedgerEntry(treasury, LedgerDirection.CREDIT, amount, treasury.getBalance(), "Treasury settlement"));
        ledgerTransactionRepository.save(transaction);
        return new TransactionResponse(transaction.getId(), transaction.getType().name(), amount, wallet.getBalance(), transaction.getOccurredAt());
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public TransactionResponse postTransfer(String username, TransferRequest request, String idempotencyKey, String requestHash) {
        Wallet senderSnapshot = walletRepository.findByOwnerUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Sender wallet not found"));
        Long senderWalletId = senderSnapshot.getId();
        Long receiverWalletId = userRepository.findById(request.receiverUserId())
                .flatMap(receiver -> walletRepository.findByOwnerUsername(receiver.getUsername()))
                .map(Wallet::getId)
                .orElseThrow(() -> new ResourceNotFoundException("Receiver wallet not found"));

        if (senderWalletId.equals(receiverWalletId)) {
            throw new BadRequestException("Cannot transfer funds to the same wallet");
        }

        Wallet firstLocked = walletRepository.findByIdForUpdate(Math.min(senderWalletId, receiverWalletId))
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));
        Wallet secondLocked = walletRepository.findByIdForUpdate(Math.max(senderWalletId, receiverWalletId))
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));

        Wallet sender = firstLocked.getId().equals(senderWalletId) ? firstLocked : secondLocked;
        Wallet receiver = firstLocked.getId().equals(receiverWalletId) ? firstLocked : secondLocked;
        String memo = request.memo() == null ? "Peer-to-peer transfer" : request.memo();

        sender.debit(request.amount());
        receiver.credit(request.amount());

        LedgerTransaction transaction = new LedgerTransaction(TransactionType.TRANSFER, idempotencyKey, requestHash, memo);
        transaction.addEntry(new LedgerEntry(sender, LedgerDirection.DEBIT, request.amount(), sender.getBalance(), "Transfer to " + receiver.getOwner().getUsername()));
        transaction.addEntry(new LedgerEntry(receiver, LedgerDirection.CREDIT, request.amount(), receiver.getBalance(), "Transfer from " + sender.getOwner().getUsername()));
        ledgerTransactionRepository.save(transaction);
        return new TransactionResponse(transaction.getId(), transaction.getType().name(), request.amount(), sender.getBalance(), transaction.getOccurredAt());
    }

    private Wallet treasuryWalletForUpdate() {
        return walletRepository.findSystemWalletForUpdate(TREASURY_USERNAME)
                .orElseThrow(() -> new ResourceNotFoundException("Treasury wallet not configured"));
    }
}
