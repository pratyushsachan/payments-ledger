package com.yourname.ledger.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateAccountRequest(
        @NotBlank
        @Pattern(regexp = "[A-Z]{3}", message = "currency must be 3 uppercase letters, e.g. USD, INR")
        String currency
) {}