package com.example.ledger.service;

import com.example.ledger.dto.LedgerEntryResponse;
import com.example.ledger.dto.LedgerSummaryResponse;
import com.example.ledger.entity.LedgerDirection;
import com.example.ledger.entity.LedgerEntry;
import com.example.ledger.repository.LedgerEntryRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final LedgerEntryRepository ledgerEntryRepository;

    public AuditService(LedgerEntryRepository ledgerEntryRepository) {
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    @Transactional(readOnly = true)
    public List<LedgerEntryResponse> recentEntries() {
        return ledgerEntryRepository.findTop200ByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LedgerSummaryResponse summary() {
        BigDecimal totalDebits = ledgerEntryRepository.sumByDirection(LedgerDirection.DEBIT);
        BigDecimal totalCredits = ledgerEntryRepository.sumByDirection(LedgerDirection.CREDIT);
        return new LedgerSummaryResponse(
                totalDebits,
                totalCredits,
                totalDebits.compareTo(totalCredits) == 0,
                ledgerEntryRepository.count()
        );
    }

    private LedgerEntryResponse toResponse(LedgerEntry entry) {
        return new LedgerEntryResponse(
                entry.getId(),
                entry.getTransaction().getId(),
                entry.getTransaction().getType().name(),
                entry.getWallet().getId(),
                entry.getWallet().getOwner().getId(),
                entry.getWallet().getOwner().getUsername(),
                entry.getDirection().name(),
                entry.getAmount(),
                entry.getBalanceAfter(),
                entry.getMemo(),
                entry.getCreatedAt()
        );
    }
}
