package com.yourname.ledger.transfer;

import com.yourname.ledger.account.Account;
import com.yourname.ledger.account.AccountRepository;
import com.yourname.ledger.ledger.LedgerDirection;
import com.yourname.ledger.ledger.LedgerEntry;
import com.yourname.ledger.ledger.LedgerEntryRepository;
import com.yourname.ledger.transfer.dto.CreateTransferRequest;
import com.yourname.ledger.transfer.dto.TransferResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class TransferService {

    private final TransferRepository transferRepository;
    private final AccountRepository accountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    public TransferService(TransferRepository transferRepository,
                           AccountRepository accountRepository,
                           LedgerEntryRepository ledgerEntryRepository) {
        this.transferRepository = transferRepository;
        this.accountRepository = accountRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    @Transactional
    public TransferResponse create(UUID callerId, CreateTransferRequest req) {
        if (req.fromAccountId().equals(req.toAccountId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "source and destination must differ");
        }

        // Lock both accounts in a deterministic order (lower UUID first) to avoid deadlocks
        UUID a = req.fromAccountId();
        UUID b = req.toAccountId();
        UUID first = a.compareTo(b) < 0 ? a : b;
        UUID second = a.compareTo(b) < 0 ? b : a;

        Account firstAcc = accountRepository.findByIdForUpdate(first)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "account not found: " + first));
        Account secondAcc = accountRepository.findByIdForUpdate(second)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "account not found: " + second));

        Account from = firstAcc.getId().equals(a) ? firstAcc : secondAcc;
        Account to   = firstAcc.getId().equals(a) ? secondAcc : firstAcc;

        // Ownership: caller must own the source account
        if (!from.getOwner().getId().equals(callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "source account not owned by caller");
        }

        // Currency must match on both sides
        if (!from.getCurrency().equals(to.getCurrency())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "currency mismatch");
        }

        // Insufficient funds (checked while row is locked)
        if (from.getBalanceMinor() < req.amountMinor()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "insufficient funds");
        }

        // Apply balances
        from.debit(req.amountMinor());
        to.credit(req.amountMinor());

        // Persist transfer (status PENDING initially)
        // Idempotency-Key placeholder: random UUID for now (Day 8–10 replaces this)
        Transfer transfer = new Transfer(
                UUID.randomUUID(),
                from,
                to,
                req.amountMinor(),
                from.getCurrency(),
                UUID.randomUUID().toString()
        );
        transferRepository.save(transfer);

        // Double-entry: one DEBIT on source, one CREDIT on destination
        ledgerEntryRepository.save(new LedgerEntry(
                UUID.randomUUID(), transfer, from, LedgerDirection.DEBIT, req.amountMinor()));
        ledgerEntryRepository.save(new LedgerEntry(
                UUID.randomUUID(), transfer, to, LedgerDirection.CREDIT, req.amountMinor()));

        // Sanity check the invariant inside the transaction
        long debits = ledgerEntryRepository.sumForTransferByDirection(transfer.getId(), LedgerDirection.DEBIT);
        long credits = ledgerEntryRepository.sumForTransferByDirection(transfer.getId(), LedgerDirection.CREDIT);
        if (debits != credits) {
            throw new IllegalStateException("double-entry invariant violated: debits=" + debits + " credits=" + credits);
        }

        transfer.markCompleted();
        return TransferResponse.from(transfer);
    }

    @Transactional(readOnly = true)
    public TransferResponse get(UUID callerId, UUID transferId) {
        Transfer t = transferRepository.findById(transferId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "transfer not found"));
        // caller must be involved in the transfer
        if (!t.getFromAccount().getOwner().getId().equals(callerId)
                && !t.getToAccount().getOwner().getId().equals(callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "not involved in transfer");
        }
        return TransferResponse.from(t);
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> listMine(UUID callerId) {
        return transferRepository.findByFromAccountIdOrToAccountIdOrderByCreatedAtDesc(callerId, callerId)
                .stream().map(TransferResponse::from).toList();
    }
}