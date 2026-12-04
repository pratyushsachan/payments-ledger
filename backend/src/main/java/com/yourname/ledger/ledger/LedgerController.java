package com.yourname.ledger.ledger;

import com.yourname.ledger.account.Account;
import com.yourname.ledger.account.AccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/ledger")
public class LedgerController {

    private final LedgerEntryRepository ledgerEntryRepository;
    private final AccountRepository accountRepository;

    public LedgerController(LedgerEntryRepository ledgerEntryRepository, AccountRepository accountRepository) {
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.accountRepository = accountRepository;
    }

    @GetMapping("/{accountId}")
    public List<Map<String, Object>> listForAccount(Authentication auth, @PathVariable UUID accountId) {
        UUID callerId = UUID.fromString(auth.getName());
        Account account = accountRepository.findByIdAndOwnerId(accountId, callerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "account not found"));
        return ledgerEntryRepository.findByAccountIdOrderByCreatedAtDesc(account.getId()).stream()
                .map(e -> Map.<String, Object>of(
                        "id", e.getId(),
                        "transferId", e.getTransfer().getId(),
                        "direction", e.getDirection().name(),
                        "amountMinor", e.getAmountMinor(),
                        "createdAt", e.getCreatedAt()))
                .toList();
    }
}