package com.yourname.ledger.assistant.dto;

import jakarta.validation.constraints.NotBlank;

public record ExplainRequest(@NotBlank String issueId) {}