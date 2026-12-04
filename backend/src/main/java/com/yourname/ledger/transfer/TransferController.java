package com.yourname.ledger.transfer;

import com.yourname.ledger.transfer.dto.CreateTransferRequest;
import com.yourname.ledger.transfer.dto.TransferResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> create(
            Authentication auth,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateTransferRequest req) {

        UUID callerId = UUID.fromString(auth.getName());
        return ResponseEntity.status(201)
                .body(transferService.createIdempotent(callerId, idempotencyKey, req));
    }

    @GetMapping
    public List<TransferResponse> list(Authentication auth) {
        return transferService.listMine(UUID.fromString(auth.getName()));
    }

    @GetMapping("/{id}")
    public TransferResponse get(Authentication auth, @PathVariable UUID id) {
        return transferService.get(UUID.fromString(auth.getName()), id);
    }
}