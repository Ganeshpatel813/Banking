package com.example.ledger.repository;

import com.example.ledger.entity.LedgerTransaction;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LedgerTransactionRepository extends JpaRepository<LedgerTransaction, String> {

    List<LedgerTransaction> findTop100ByOrderByOccurredAtDesc();
}
