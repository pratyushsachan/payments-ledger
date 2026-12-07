package com.yourname.ledger.assistant;

import com.yourname.ledger.assistant.dto.ExplainRequest;
import com.yourname.ledger.assistant.dto.ExplainResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final AnomalyExplainer anomalyExplainer;

    public AssistantController(AnomalyExplainer anomalyExplainer) {
        this.anomalyExplainer = anomalyExplainer;
    }

    @PostMapping("/explain")
    public ExplainResponse explain(@Valid @RequestBody ExplainRequest req) {
        return new ExplainResponse(anomalyExplainer.explain(UUID.fromString(req.issueId())));
    }
}