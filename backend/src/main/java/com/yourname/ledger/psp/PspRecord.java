package com.yourname.ledger.psp;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "psp_records")
public class PspRecord {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "psp_ref", nullable = false, unique = true, length = 64)
    private String pspRef;

    @Column(name = "transfer_id", nullable = false)
    private UUID transferId;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private boolean matched;

    protected PspRecord() {}

    public PspRecord(UUID id, String pspRef, UUID transferId, long amountMinor, String status) {
        this.id = id;
        this.pspRef = pspRef;
        this.transferId = transferId;
        this.amountMinor = amountMinor;
        this.status = status;
        this.createdAt = Instant.now();
        this.matched = false;
    }

    public UUID getId() { return id; }
    public String getPspRef() { return pspRef; }
    public UUID getTransferId() { return transferId; }
    public long getAmountMinor() { return amountMinor; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isMatched() { return matched; }
    public void markMatched() { this.matched = true; }
}