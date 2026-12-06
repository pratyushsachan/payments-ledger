package com.yourname.ledger.reconciliation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReconciliationIssueRepository extends JpaRepository<ReconciliationIssue, UUID> {
}