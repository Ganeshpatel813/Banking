package com.example.ledger.repository;

import com.example.ledger.entity.LedgerDirection;
import com.example.ledger.entity.LedgerEntry;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    List<LedgerEntry> findTop200ByOrderByCreatedAtDesc();

    @Query("select coalesce(sum(e.amount), 0) from LedgerEntry e where e.direction = :direction")
    BigDecimal sumByDirection(@Param("direction") LedgerDirection direction);
}
