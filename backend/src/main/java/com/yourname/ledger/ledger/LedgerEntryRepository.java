package com.yourname.ledger.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {

    List<LedgerEntry> findByAccountIdOrderByCreatedAtDesc(UUID accountId);

    List<LedgerEntry> findByTransferId(UUID transferId);

    @Query("select coalesce(sum(e.amountMinor), 0) from LedgerEntry e where e.transfer.id = :transferId and e.direction = :direction")
    long sumForTransferByDirection(@Param("transferId") UUID transferId,
                                   @Param("direction") LedgerDirection direction);
}