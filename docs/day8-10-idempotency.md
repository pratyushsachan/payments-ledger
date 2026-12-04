# Day 8–10 — Idempotency: exactly-once under retries

## Problem
A client that times out and retries a transfer must not cause a duplicate charge.

## Design
- Client supplies `Idempotency-Key: <uuid>` header on `POST /api/transfers`.
- Server computes `sha256(method + path + canonical JSON body)` as a fingerprint.
- Server atomically claims the key: `INSERT INTO idempotency_keys ... ON CONFLICT (key) DO NOTHING`.
  Returns 1 if claimed, 0 if already present.
- If claimed (inserted = 1): process the transfer, update the record to COMPLETED with the response body stored as JSONB.
- If not claimed (inserted = 0): read the existing record:
  - same fingerprint + COMPLETED → replay the stored response (no new transfer)
  - different fingerprint → `409 Idempotency-Key reused with different payload`
  - still IN_PROGRESS → `409 request in progress`
- Missing key → `400 MISSING_IDEMPOTENCY_KEY`.

## Why atomic claim (`ON CONFLICT DO NOTHING`)
Two concurrent requests with the same key would otherwise race on INSERT; one gets a duplicate-key exception that poisons the transaction. `ON CONFLICT DO NOTHING` makes the claim itself idempotent — exactly one request gets `inserted = 1`.

## JSONB storage
`response_body` column is `jsonb`. The JPA field uses `@JdbcTypeCode(SqlTypes.JSON)` so the string is bound with the right JDBC type. Without that, PostgreSQL rejects `varchar -> jsonb` with SQLState 42804.

## Tests
1. Single request → 201, idempotency record COMPLETED with non-null response_body.
2. Same key + same body → identical response, no second transfer (`COUNT(*) = 1`).
3. Same key + different body → 409 conflict.
4. Two concurrent requests with same key → exactly one transfer created.

## Result
Post-test:
- transfers = 2 (from 4+ requests)
- idempotency_keys = 2 rows, both `COMPLETED`, `has_body = t`
- source INR 97000, destination INR 3000, USD 0
- per-transfer ledger net = 0
- global DEBIT = CREDIT = 3000