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
import com.yourname.ledger.psp.PspClient;
import com.yourname.ledger.psp.PspRecord;
import com.yourname.ledger.psp.PspRecordRepository;
import com.yourname.ledger.psp.PspResult;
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
    private final PspClient pspClient;
    private final PspRecordRepository pspRecordRepository;

    public TransferService(TransferRepository transferRepository,
                           AccountRepository accountRepository,
                           LedgerEntryRepository ledgerEntryRepository,
                           IdempotencyKeyRepository idempotencyKeyRepository,
                           IdempotencyService idempotencyService,
                           ObjectMapper objectMapper,
                           PspClient pspClient,
                           PspRecordRepository pspRecordRepository) {
        this.transferRepository = transferRepository;
        this.accountRepository = accountRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.idempotencyService = idempotencyService;
        this.objectMapper = objectMapper;
        this.pspClient = pspClient;
        this.pspRecordRepository = pspRecordRepository;
    }

    @Transactional
    public TransferResponse createIdempotent(UUID callerId, String idempotencyKey, CreateTransferRequest req) {
        String fingerprint = idempotencyService.fingerprint("POST", "/api/transfers", canonicalize(req));

        int inserted = idempotencyKeyRepository.tryInsert(
                idempotencyKey, fingerprint, Instant.now().plus(24, ChronoUnit.HOURS));

        if (inserted == 0) {
            IdempotencyKey existing = idempotencyKeyRepository.findById(idempotencyKey)
                    .orElseThrow(() -> new IllegalStateException("key vanished"));
            return replayOrConflict(existing, fingerprint);
        }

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
        transferRepository.save(transfer);
        // PSP: simulate an external charge. Retries with the same pspRef dedupe at the PSP.
        String pspRef = "psp-" + transfer.getId();
        PspResult pspResult = pspClient.charge(pspRef, req.amountMinor(), from.getCurrency());

        if (pspResult.status() == PspResult.Status.FAILED) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "psp failed");
        }
        if (pspResult.status() == PspResult.Status.SUCCESS) {
            pspRecordRepository.save(new PspRecord(
                    UUID.randomUUID(), pspRef, transfer.getId(), req.amountMinor(), "SUCCESS"));
        }
        // TIMEOUT: leave pending; reconciliation flags any divergence

        IdempotencyKey record = idempotencyKeyRepository.findById(idempotencyKey)
                .orElseThrow(() -> new IllegalStateException("our claim vanished"));
        try {
            record.complete(201, objectMapper.writeValueAsString(TransferResponse.from(transfer)));
        } catch (Exception e) {
            throw new IllegalStateException("failed to serialize response", e);
        }

        return TransferResponse.from(transfer);
    }

    private TransferResponse replayOrConflict(IdempotencyKey record, String fingerprint) {
        if (!record.getRequestFingerprint().equals(fingerprint)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency-Key reused with different payload");
        }
        if (record.getStatus() == IdempotencyStatus.COMPLETED) {
            return readStoredResponse(record);
        }
        if (record.getStatus() == IdempotencyStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "request in progress");
        }
        throw new ResponseStatusException(HttpStatus.valueOf(record.getResponseStatus()), record.getResponseBody());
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