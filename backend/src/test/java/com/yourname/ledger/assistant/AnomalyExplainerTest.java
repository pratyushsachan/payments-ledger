package com.yourname.ledger.assistant;

import com.yourname.ledger.psp.PspRecordRepository;
import com.yourname.ledger.reconciliation.ReconciliationIssue;
import com.yourname.ledger.reconciliation.ReconciliationIssueRepository;
import com.yourname.ledger.transfer.TransferRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AnomalyExplainerTest {

    @Test
    void fallsBackWhenLlmThrows() {
        var issueRepo = mock(ReconciliationIssueRepository.class);
        var pspRepo   = mock(PspRecordRepository.class);
        var txRepo    = mock(TransferRepository.class);
        var llm       = mock(LlmClient.class);

        UUID issueId = UUID.randomUUID();
        var issue = new ReconciliationIssue(issueId, null, "psp-x",
                "AMOUNT_MISMATCH", "transfer=1000 psp=999999");
        when(issueRepo.findById(issueId)).thenReturn(Optional.of(issue));
        when(llm.complete(anyString())).thenThrow(new RuntimeException("groq down"));

        var explainer = new AnomalyExplainer(issueRepo, pspRepo, txRepo, llm);
        String explanation = explainer.explain(issueId);

        assertThat(explanation).contains("internal transfer recorded");
        verify(llm, times(1)).complete(anyString());
    }
}