package com.yourname.ledger.reconciliation;

import com.yourname.ledger.psp.PspRecord;
import com.yourname.ledger.psp.PspRecordRepository;
import com.yourname.ledger.transfer.Transfer;
import com.yourname.ledger.transfer.TransferRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
public class ReconciliationJob {

    private final TransferRepository transferRepository;
    private final PspRecordRepository pspRecordRepository;
    private final ReconciliationIssueRepository issueRepository;

    public ReconciliationJob(TransferRepository transferRepository,
                             PspRecordRepository pspRecordRepository,
                             ReconciliationIssueRepository issueRepository) {
        this.transferRepository = transferRepository;
        this.pspRecordRepository = pspRecordRepository;
        this.issueRepository = issueRepository;
    }

    @Scheduled(fixedDelayString = "PT60S")
    @Transactional
    public void reconcile() {
        List<PspRecord> unmatched = pspRecordRepository.findByMatchedFalse();
        if (unmatched.isEmpty()) return;

        Set<UUID> transferIds = new HashSet<>();
        for (PspRecord p : unmatched) transferIds.add(p.getTransferId());

        var transfersById = transferRepository.findAllById(transferIds).stream()
                .collect(java.util.stream.Collectors.toMap(Transfer::getId, t -> t));

        for (PspRecord p : unmatched) {
            Transfer t = transfersById.get(p.getTransferId());
            if (t == null) {
                issueRepository.save(new ReconciliationIssue(
                        UUID.randomUUID(), p.getTransferId(), p.getPspRef(),
                        "MISSING_TRANSFER", "psp record without matching transfer"));
                p.markMatched();
                continue;
            }
            if (t.getAmountMinor() != p.getAmountMinor()) {
                issueRepository.save(new ReconciliationIssue(
                        UUID.randomUUID(), p.getTransferId(), p.getPspRef(),
                        "AMOUNT_MISMATCH", "transfer=" + t.getAmountMinor() + " psp=" + p.getAmountMinor()));
                p.markMatched();
                continue;
            }
            if (!"COMPLETED".equals(t.getStatus().name())) {
                issueRepository.save(new ReconciliationIssue(
                        UUID.randomUUID(), p.getTransferId(), p.getPspRef(),
                        "STATUS_MISMATCH", "transfer=" + t.getStatus() + " psp=" + p.getStatus()));
                p.markMatched();
                continue;
            }
            p.markMatched();
        }
    }
}