# Day 7 — Concurrency test: no double-spend

## Goal
Prove that two simultaneous transfers cannot both succeed when the combined amount exceeds the source balance.

## Setup
- Source INR account: `596c2edb-2757-4e1d-a2cd-9ab635094b6a` — balance set to 50,000 paise
- Destination INR account: `399652db-6835-43e5-a93c-e2789560ac97` — balance 0
- Two transfers of 40,000 paise fired in parallel (total 80,000 against 50,000)

## How
The transfer path acquires `SELECT ... FOR UPDATE` on both accounts in deterministic order (lower UUID first), so concurrent transactions serialize on the account rows.

Two parallel `curl` requests were issued via PowerShell `Start-Job`.

## Observed result
- Transfer 1: `409 CONFLICT — insufficient funds`
- Transfer 2: `201 COMPLETED`

Exactly one succeeded.

## Post-state
- Source INR: 10,000 (50,000 − 40,000)
- Destination INR: 40,000
- USD: 0
- Sum of INR balances = 50,000 (money conserved)

## Ledger invariant
- Per-transfer net (`SUM(DEBIT) − SUM(CREDIT)`) = 0 for every `transfer_id`
- Global `SUM(DEBIT)` = `SUM(CREDIT)`

## Why this works
1. `findByIdForUpdate` issues `SELECT ... FOR UPDATE`, row-locking both accounts.
2. The first transaction to acquire locks runs to commit; the second blocks on `FOR UPDATE` until then.
3. When the second resumes, it re-reads the balance (now 10,000), which is less than 40,000 → throws `409`.
4. Locking in UUID order prevents deadlocks between A→B and B→A.