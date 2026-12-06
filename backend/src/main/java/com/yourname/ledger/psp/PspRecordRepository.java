package com.yourname.ledger.psp;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PspRecordRepository extends JpaRepository<PspRecord, UUID> {
    Optional<PspRecord> findByPspRef(String pspRef);
    List<PspRecord> findByMatchedFalse();
}