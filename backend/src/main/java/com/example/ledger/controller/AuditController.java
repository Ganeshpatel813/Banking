package com.example.ledger.controller;

import com.example.ledger.dto.LedgerEntryResponse;
import com.example.ledger.dto.LedgerSummaryResponse;
import com.example.ledger.service.AuditService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/ledger")
@PreAuthorize("hasRole('AUDITOR')")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/entries")
    public List<LedgerEntryResponse> entries() {
        return auditService.recentEntries();
    }

    @GetMapping("/summary")
    public LedgerSummaryResponse summary() {
        return auditService.summary();
    }
}
