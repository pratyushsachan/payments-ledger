package com.yourname.ledger.reconciliation;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_issues")
public class ReconciliationIssue {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "transfer_id")
    private UUID transferId;

    @Column(name = "psp_ref", length = 64)
    private String pspRef;

    @Column(nullable = false, length = 32)
    private String kind;

    @Column(length = 255)
    private String detail;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ReconciliationIssue() {}

    public ReconciliationIssue(UUID id, UUID transferId, String pspRef, String kind, String detail) {
        this.id = id;
        this.transferId = transferId;
        this.pspRef = pspRef;
        this.kind = kind;
        this.detail = detail;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getTransferId() { return transferId; }
    public String getPspRef() { return pspRef; }
    public String getKind() { return kind; }
    public String getDetail() { return detail; }
    public Instant getCreatedAt() { return createdAt; }
}