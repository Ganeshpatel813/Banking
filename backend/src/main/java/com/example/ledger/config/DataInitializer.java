package com.example.ledger.config;

import com.example.ledger.entity.AppUser;
import com.example.ledger.entity.LedgerDirection;
import com.example.ledger.entity.LedgerEntry;
import com.example.ledger.entity.LedgerTransaction;
import com.example.ledger.entity.Role;
import com.example.ledger.entity.TransactionType;
import com.example.ledger.entity.Wallet;
import com.example.ledger.repository.LedgerTransactionRepository;
import com.example.ledger.repository.UserRepository;
import java.math.BigDecimal;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer {

    private final UserRepository userRepository;
    private final LedgerTransactionRepository ledgerTransactionRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepository,
            LedgerTransactionRepository ledgerTransactionRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.ledgerTransactionRepository = ledgerTransactionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seedDemoData() {
        AppUser treasury = userRepository.findByUsername("treasury")
                .orElseGet(() -> createUser("treasury", "password", Role.AUDITOR, true));
        AppUser alice = userRepository.findByUsername("alice")
                .orElseGet(() -> createUser("alice", "password", Role.USER, false));
        AppUser bob = userRepository.findByUsername("bob")
                .orElseGet(() -> createUser("bob", "password", Role.USER, false));
        userRepository.findByUsername("auditor")
                .orElseGet(() -> createUser("auditor", "password", Role.AUDITOR, false));

        if (ledgerTransactionRepository.count() == 0) {
            postOpeningBalance(treasury.getWallet(), alice.getWallet(), new BigDecimal("1000.0000"), "seed-alice");
            postOpeningBalance(treasury.getWallet(), bob.getWallet(), new BigDecimal("500.0000"), "seed-bob");
        }
    }

    private AppUser createUser(String username, String password, Role role, boolean systemWallet) {
        AppUser user = new AppUser(username, passwordEncoder.encode(password), role);
        user.attachWallet(new Wallet(systemWallet));
        return userRepository.save(user);
    }

    private void postOpeningBalance(Wallet treasury, Wallet userWallet, BigDecimal amount, String seedKey) {
        treasury.debit(amount);
        userWallet.credit(amount);
        LedgerTransaction transaction = new LedgerTransaction(
                TransactionType.DEPOSIT,
                seedKey,
                seedKey,
                "Seed opening balance"
        );
        transaction.addEntry(new LedgerEntry(treasury, LedgerDirection.DEBIT, amount, treasury.getBalance(), "Opening balance funding"));
        transaction.addEntry(new LedgerEntry(userWallet, LedgerDirection.CREDIT, amount, userWallet.getBalance(), "Opening balance"));
        ledgerTransactionRepository.save(transaction);
    }
}
