package com.yourname.ledger.auth.dto;

public record AuthResponse(String token, String username, String role) {}