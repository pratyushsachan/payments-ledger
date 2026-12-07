package com.yourname.ledger.assistant;

import com.yourname.ledger.psp.PspRecord;
import com.yourname.ledger.psp.PspRecordRepository;
import com.yourname.ledger.reconciliation.ReconciliationIssue;
import com.yourname.ledger.reconciliation.ReconciliationIssueRepository;
import com.yourname.ledger.transfer.Transfer;
import com.yourname.ledger.transfer.TransferRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

@Service
public class AnomalyExplainer {

    private static final Logger log = LoggerFactory.getLogger(AnomalyExplainer.class);

    private final ReconciliationIssueRepository issueRepository;
    private final PspRecordRepository pspRecordRepository;
    private final TransferRepository transferRepository;
    private final LlmClient llmClient;

    public AnomalyExplainer(ReconciliationIssueRepository issueRepository,
                            PspRecordRepository pspRecordRepository,
                            TransferRepository transferRepository,
                            LlmClient llmClient) {
        this.issueRepository = issueRepository;
        this.pspRecordRepository = pspRecordRepository;
        this.transferRepository = transferRepository;
        this.llmClient = llmClient;
    }

    public String explain(UUID issueId) {
        ReconciliationIssue issue = issueRepository.findById(issueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "issue not found"));

        Optional<Transfer> transfer = issue.getTransferId() == null
                ? Optional.empty() : transferRepository.findById(issue.getTransferId());
        Optional<PspRecord> pspRecord = issue.getPspRef() == null
                ? Optional.empty() : pspRecordRepository.findByPspRef(issue.getPspRef());

        String prompt = buildPrompt(issue, transfer.orElse(null), pspRecord.orElse(null));
        try {
            return llmClient.complete(prompt);
        } catch (Exception e) {
            log.warn("Groq call failed, using fallback: {}", e.toString());
            return fallback(issue, transfer.orElse(null), pspRecord.orElse(null));
        }
    }

    private String buildPrompt(ReconciliationIssue issue, Transfer transfer, PspRecord pspRecord) {
        StringBuilder sb = new StringBuilder();
        sb.append("A reconciliation issue was detected in a payments ledger.\n");
        sb.append("Issue kind: ").append(issue.getKind()).append("\n");
        sb.append("Issue detail: ").append(issue.getDetail()).append("\n");
        if (transfer != null) {
            sb.append("Internal transfer: amount_minor=").append(transfer.getAmountMinor())
              .append(" status=").append(transfer.getStatus())
              .append(" currency=").append(transfer.getCurrency()).append("\n");
        }
        if (pspRecord != null) {
            sb.append("PSP record: amount_minor=").append(pspRecord.getAmountMinor())
              .append(" status=").append(pspRecord.getStatus()).append("\n");
        }
        sb.append("\nExplain in 2-3 plain-English sentences what probably happened and what a support engineer should check.");
        return sb.toString();
    }

    private String fallback(ReconciliationIssue issue, Transfer transfer, PspRecord pspRecord) {
        return switch (issue.getKind()) {
            case "AMOUNT_MISMATCH" -> String.format(
                    "The internal transfer recorded %s but the payment provider reported %s. This usually means the provider applied a fee, a partial capture, or a different currency conversion. Check the PSP dashboard for the raw charge details.",
                    transfer == null ? "an amount" : minor(transfer.getAmountMinor()),
                    pspRecord == null ? "a different amount" : minor(pspRecord.getAmountMinor()));
            case "STATUS_MISMATCH" -> String.format(
                    "The internal transfer is in state %s but the provider reports %s. Typically the provider's webhook did not reach our system, or our update failed. Check the webhook log and re-sync the transfer status.",
                    transfer == null ? "unknown" : transfer.getStatus(),
                    pspRecord == null ? "unknown" : pspRecord.getStatus());
            case "MISSING_TRANSFER" -> "A provider charge exists but no matching internal transfer was found. This may indicate a charge created outside our system or a deleted transfer. Investigate the psp_ref in the provider dashboard.";
            default -> "An unknown reconciliation mismatch was detected. Review the raw transfer and provider records.";
        };
    }

    private String minor(long amount) {
        return String.format("%.2f", amount / 100.0);
    }
}