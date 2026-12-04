package com.yourname.ledger.account;

import com.yourname.ledger.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "balance_minor", nullable = false)
    private long balanceMinor;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Account() {}

    public Account(UUID id, User owner, String currency) {
        this.id = id;
        this.owner = owner;
        this.currency = currency;
        this.balanceMinor = 0L;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public User getOwner() { return owner; }
    public String getCurrency() { return currency; }
    public long getBalanceMinor() { return balanceMinor; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }

    public void debit(long amountMinor) { this.balanceMinor -= amountMinor; }
    public void credit(long amountMinor) { this.balanceMinor += amountMinor; }
}