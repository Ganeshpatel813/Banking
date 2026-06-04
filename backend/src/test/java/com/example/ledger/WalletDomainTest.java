package com.example.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ledger.entity.AppUser;
import com.example.ledger.entity.LedgerDirection;
import com.example.ledger.entity.LedgerEntry;
import com.example.ledger.entity.LedgerTransaction;
import com.example.ledger.entity.Role;
import com.example.ledger.entity.TransactionType;
import com.example.ledger.entity.Wallet;
import com.example.ledger.exception.InsufficientFundsException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class WalletDomainTest {

    @Test
    void userWalletCannotSpendBelowZero() {
        AppUser user = new AppUser("alice", "hash", Role.USER);
        Wallet wallet = new Wallet(false);
        user.attachWallet(wallet);

        assertThatThrownBy(() -> wallet.debit(new BigDecimal("1.0000")))
                .isInstanceOf(InsufficientFundsException.class)
                .hasMessageContaining("sufficient funds");
    }

    @Test
    void systemWalletCanBalanceExternalDeposits() {
        AppUser treasury = new AppUser("treasury", "hash", Role.AUDITOR);
        Wallet systemWallet = new Wallet(true);
        treasury.attachWallet(systemWallet);

        systemWallet.debit(new BigDecimal("25.0000"));

        assertThat(systemWallet.getBalance()).isEqualByComparingTo(new BigDecimal("-25.0000"));
    }

    @Test
    void ledgerTransactionStoresDebitAndCreditEntries() {
        AppUser senderUser = new AppUser("alice", "hash", Role.USER);
        Wallet sender = new Wallet(false);
        senderUser.attachWallet(sender);
        sender.credit(new BigDecimal("100.0000"));

        AppUser receiverUser = new AppUser("bob", "hash", Role.USER);
        Wallet receiver = new Wallet(false);
        receiverUser.attachWallet(receiver);

        sender.debit(new BigDecimal("10.0000"));
        receiver.credit(new BigDecimal("10.0000"));

        LedgerTransaction transaction = new LedgerTransaction(
                TransactionType.TRANSFER,
                "idem-key",
                "request-hash",
                "test transfer"
        );
        transaction.addEntry(new LedgerEntry(sender, LedgerDirection.DEBIT, new BigDecimal("10.0000"), sender.getBalance(), "debit"));
        transaction.addEntry(new LedgerEntry(receiver, LedgerDirection.CREDIT, new BigDecimal("10.0000"), receiver.getBalance(), "credit"));

        assertThat(transaction.getEntries()).hasSize(2);
        assertThat(transaction.getEntries()).extracting(LedgerEntry::getDirection)
                .containsExactly(LedgerDirection.DEBIT, LedgerDirection.CREDIT);
    }
}
