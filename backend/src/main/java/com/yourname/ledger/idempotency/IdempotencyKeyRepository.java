package com.yourname.ledger.idempotency;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from IdempotencyKey i where i.key = :key")
    Optional<IdempotencyKey> findByKeyForUpdate(@Param("key") String key);

    @Modifying
    @Transactional
    @Query(value = """
        INSERT INTO idempotency_keys (key, request_fingerprint, status, created_at, expires_at)
        VALUES (:key, :fingerprint, 'IN_PROGRESS', now(), :expiresAt)
        ON CONFLICT (key) DO NOTHING
        """, nativeQuery = true)
    int tryInsert(@Param("key") String key,
                  @Param("fingerprint") String fingerprint,
                  @Param("expiresAt") Instant expiresAt);
}