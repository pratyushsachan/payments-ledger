package com.yourname.ledger.reconciliation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reconciliation")
public class ReconciliationController {

    private final ReconciliationIssueRepository issueRepository;

    public ReconciliationController(ReconciliationIssueRepository issueRepository) {
        this.issueRepository = issueRepository;
    }

    @GetMapping("/issues")
    public List<Map<String, Object>> issues() {
        return issueRepository.findAll().stream()
                .map(i -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", i.getId());
                    m.put("transferId", i.getTransferId());
                    m.put("pspRef", i.getPspRef());
                    m.put("kind", i.getKind());
                    m.put("detail", i.getDetail());
                    m.put("createdAt", i.getCreatedAt());
                    return m;
                })
                .toList();
    }
}