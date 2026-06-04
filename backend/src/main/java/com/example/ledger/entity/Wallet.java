package com.example.ledger.entity;

import com.example.ledger.exception.InsufficientFundsException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "wallets")
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false, unique = true)
    private AppUser owner;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal balance = BigDecimal.ZERO.setScale(4);

    @Column(nullable = false)
    private boolean systemWallet;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    @Version
    private long version;

    protected Wallet() {
    }

    public Wallet(boolean systemWallet) {
        this.systemWallet = systemWallet;
    }

    public Long getId() {
        return id;
    }

    public AppUser getOwner() {
        return owner;
    }

    void setOwner(AppUser owner) {
        this.owner = owner;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public boolean isSystemWallet() {
        return systemWallet;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void credit(BigDecimal amount) {
        balance = balance.add(amount).setScale(4);
        updatedAt = Instant.now();
    }

    public void debit(BigDecimal amount) {
        if (!systemWallet && balance.compareTo(amount) < 0) {
            throw new InsufficientFundsException("Wallet does not have sufficient funds");
        }
        balance = balance.subtract(amount).setScale(4);
        updatedAt = Instant.now();
    }
}
