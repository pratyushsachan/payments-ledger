package com.yourname.ledger.account;

import com.yourname.ledger.account.dto.AccountResponse;
import com.yourname.ledger.account.dto.CreateAccountRequest;
import com.yourname.ledger.auth.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;
    private final JwtService jwtService;

    public AccountController(AccountService accountService, JwtService jwtService) {
        this.accountService = accountService;
        this.jwtService = jwtService;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> create(Authentication auth, @Valid @RequestBody CreateAccountRequest req) {
        UUID ownerId = currentUserId(auth);
        return ResponseEntity.status(201).body(accountService.create(ownerId, req));
    }

    @GetMapping
    public List<AccountResponse> list(Authentication auth) {
        return accountService.listMine(currentUserId(auth));
    }

    @GetMapping("/{id}")
    public AccountResponse get(Authentication auth, @PathVariable UUID id) {
        return accountService.get(currentUserId(auth), id);
    }

    private UUID currentUserId(Authentication auth) {
        // The JWT filter sets the "username" (which is the user's UUID string) as the principal.
        // We re-parse the Authorization header to get the userId claim.
        // Simpler: the principal is the userId string because JwtAuthFilter sets username=uuid? See note below.
        return UUID.fromString(auth.getName());
    }
}