package com.yourname.ledger.transfer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourname.ledger.account.Account;
import com.yourname.ledger.account.AccountRepository;
import com.yourname.ledger.idempotency.IdempotencyKey;
import com.yourname.ledger.idempotency.IdempotencyKeyRepository;
import com.yourname.ledger.idempotency.IdempotencyService;
import com.yourname.ledger.idempotency.IdempotencyStatus;
import com.yourname.ledger.ledger.LedgerDirection;
import com.yourname.ledger.ledger.LedgerEntry;
import com.yourname.ledger.ledger.LedgerEntryRepository;
import com.yourname.ledger.transfer.dto.CreateTransferRequest;
import com.yourname.ledger.transfer.dto.TransferResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class TransferService {

    private final TransferRepository transferRepository;
    private final AccountRepository accountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    public TransferService(TransferRepository transferRepository,
                           AccountRepository accountRepository,
                           LedgerEntryRepository ledgerEntryRepository,
                           IdempotencyKeyRepository idempotencyKeyRepository,
                           IdempotencyService idempotencyService,
                           ObjectMapper objectMapper) {
        this.transferRepository = transferRepository;
        this.accountRepository = accountRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.idempotencyService = idempotencyService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public TransferResponse createIdempotent(UUID callerId, String idempotencyKey, CreateTransferRequest req) {
        String fingerprint = idempotencyService.fingerprint(
                "POST", "/api/transfers", canonicalize(req));

        // Try to find an existing record (with row lock so concurrent same-key requests serialize)
        var existing = idempotencyKeyRepository.findByKeyForUpdate(idempotencyKey);
        if (existing.isPresent()) {
            IdempotencyKey record = existing.get();
            if (!record.getRequestFingerprint().equals(fingerprint)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Idempotency-Key reused with different payload");
            }
            if (record.getStatus() == IdempotencyStatus.COMPLETED) {
                return readStoredResponse(record);
            }
            if (record.getStatus() == IdempotencyStatus.IN_PROGRESS) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "request in progress");
            }
            // FAILED — treat as replay of the failure
            throw new ResponseStatusException(HttpStatus.valueOf(record.getResponseStatus()),
                    record.getResponseBody());
        }

        // First time we see this key — insert IN_PROGRESS
        IdempotencyKey record = new IdempotencyKey(
                idempotencyKey, fingerprint,
                Instant.now().plus(24, ChronoUnit.HOURS));
        idempotencyKeyRepository.save(record);

        // Validate + move money
        validate(req);
        Account from = lock(callerId, req.fromAccountId());
        Account to = lock(callerId, req.toAccountId(), true);

        if (!from.getCurrency().equals(to.getCurrency())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "currency mismatch");
        }
        if (from.getBalanceMinor() < req.amountMinor()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "insufficient funds");
        }

        from.debit(req.amountMinor());
        to.credit(req.amountMinor());

        Transfer transfer = new Transfer(
                UUID.randomUUID(), from, to, req.amountMinor(), from.getCurrency(), idempotencyKey);
        transferRepository.save(transfer);

        ledgerEntryRepository.save(new LedgerEntry(
                UUID.randomUUID(), transfer, from, LedgerDirection.DEBIT, req.amountMinor()));
        ledgerEntryRepository.save(new LedgerEntry(
                UUID.randomUUID(), transfer, to, LedgerDirection.CREDIT, req.amountMinor()));

        long debits = ledgerEntryRepository.sumForTransferByDirection(transfer.getId(), LedgerDirection.DEBIT);
        long credits = ledgerEntryRepository.sumForTransferByDirection(transfer.getId(), LedgerDirection.CREDIT);
        if (debits != credits) {
            throw new IllegalStateException("double-entry invariant violated");
        }

        transfer.markCompleted();

        // Store the response in the idempotency record (same transaction)
        TransferResponse response = TransferResponse.from(transfer);
        try {
            record.complete(201, objectMapper.writeValueAsString(response));
        } catch (Exception e) {
            throw new IllegalStateException("failed to serialize response", e);
        }
        return response;
    }

    private Account lock(UUID callerId, UUID accountId) {
        return lock(callerId, accountId, false);
    }

    private Account lock(UUID callerId, UUID accountId, boolean skipOwnershipCheck) {
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "account not found: " + accountId));
        if (!skipOwnershipCheck && !account.getOwner().getId().equals(callerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "source account not owned by caller");
        }
        return account;
    }

    private void validate(CreateTransferRequest req) {
        if (req.fromAccountId().equals(req.toAccountId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "source and destination must differ");
        }
    }

    private String canonicalize(CreateTransferRequest req) {
        try {
            return objectMapper.writeValueAsString(req);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private TransferResponse readStoredResponse(IdempotencyKey record) {
        try {
            return objectMapper.readValue(record.getResponseBody(), TransferResponse.class);
        } catch (Exception e) {
            throw new IllegalStateException("failed to deserialize stored response", e);
        }
    }

    @Transactional(readOnly = true)
    public TransferResponse get(UUID callerId, UUID transferId) {
        Transfer t = transferRepository.findById(transferId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "transfer not found"));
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