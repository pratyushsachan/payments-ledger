![CI](https://github.com/pratyushsachan/payments-ledger/actions/workflows/ci.yml/badge.svg)

# Payments Ledger

A production-shaped payments ledger that moves money with **double-entry bookkeeping**, guarantees **exactly-once transfers under retries** (idempotency keys), and reconciles against a **simulated external payment provider**. Includes a React UI, an LLM-backed reconciliation explainer, a k6 load test, and a GitHub Actions CI pipeline.

Built as a portfolio project to demonstrate correctness-first backend engineering for fintech.

## Why this project exists

Most "backend projects" are CRUD apps. Money movement is different:
- A double-spend is a bug that costs real money.
- A retry that double-charges a customer is a bug that costs trust.
- A drift between your ledger and the PSP is a bug that hides until month-end reconciliation.

This project focuses on those three failure modes, with **tests that prove the fixes** and **load-test numbers that show the limits**.

## Demo

![Demo](./docs/demo.gif)

Flow shown:
1. Login
2. Create accounts
3. Transfer money
4. See the idempotency key
5. View the transfer with its two balanced ledger entries
6. Open the reconciliation page and click **Explain** to get a plain-English explanation of a PSP mismatch

## Architecture
┌──────────────┐ HTTP/JWT ┌──────────────────────────────┐
│ React SPA │ ─────────────► │ Spring Boot 3 (Java 17) │
│ Vite + TS │ │ ├─ auth (JWT) │
│ Tailwind │ ◄───────────── │ ├─ accounts │
└──────────────┘ │ ├─ transfers (double-entry) │
│ ├─ idempotency │
│ ├─ psp (simulated) │
│ ├─ reconciliation job │
│ └─ assistant (LLM explainer)│
└──────────────┬───────────────┘
│ JDBC
▼
┌──────────────────────────────┐
│ PostgreSQL 16 (Docker) │
│ users, accounts, transfers, │
│ ledger_entries, │
│ idempotency_keys, │
│ psp_records, │
│ reconciliation_issues │
└──────────────────────────────┘

text

See [`docs/AWS-DEPLOYMENT.md`](./docs/AWS-DEPLOYMENT.md) for how this maps to AWS.

## Features

| Feature | What it demonstrates |
|---|---|
| **Double-entry ledger** | Every transfer writes one `DEBIT` + one `CREDIT`; `sum(DEBIT) == sum(CREDIT)` invariant checked in code and by DB rules |
| **Idempotency** | Client sends `Idempotency-Key`; server atomically claims the key via `INSERT ... ON CONFLICT DO NOTHING`; replays return the stored response |
| **No double-spend** | `SELECT ... FOR UPDATE` on both accounts, ordered by UUID, prevents concurrent conflicting writes and deadlocks |
| **PSP simulation** | External provider can succeed, time out, or fail; retries with the same `pspRef` are deduped at the PSP boundary |
| **Reconciliation job** | Every 60s, compares `psp_records` vs `transfers` and writes a `reconciliation_issues` row for each mismatch (no duplicates) |
| **LLM explainer** | `POST /api/assistant/explain` reads a reconciliation issue and returns a plain-English explanation. Uses Groq (`openai/gpt-oss-120b`) with a **rule-based fallback** so the app works without an API key. Read-only — never touches money |
| **Audit trail** | `ledger_entries` is append-only via Postgres `RULE`s — updates and deletes are silently ignored |

## Tech stack

**Backend:** Java 17, Spring Boot 3.2.5, Spring Security (JWT), Spring Data JPA, Hibernate 6, Flyway, PostgreSQL 16
**Frontend:** React 18, Vite, TypeScript, Tailwind CSS, axios, react-router-dom
**Infra:** Docker Compose, GitHub Actions
**Testing:** JUnit 5, Testcontainers (real Postgres in tests), Mockito
**Load testing:** k6

## Run locally

### Prerequisites
- Java 17
- Maven 3.9+
- Docker Desktop
- Node.js 20+

### 1. Start the database
bash
docker compose up -d db
Wait for healthy (about 10 seconds).

2. Start the backend
bash
cd backend
mvn spring-boot:run
Wait for Started LedgerApplication. Flyway applies migrations automatically (V1 → V2 → V3).

Optional: enable the LLM explainer by setting a Groq key.

bash
# Windows PowerShell
$env:GROQ_API_KEY="gsk_your_key"
mvn spring-boot:run
Without the key, the assistant uses a deterministic rule-based fallback.

3. Start the frontend
bash
cd frontend
npm install
npm run dev
Open http://localhost:5173.

4. Try the demo
Register a user (e.g. alice / password123)

Create two INR accounts

Fund the source account (no deposit endpoint yet):

sql
docker compose exec db psql -U ledger -d ledger \
  -c "UPDATE accounts SET balance_minor = 100000 WHERE id = '<source-id>';"
Go to Transfer, send money, then check History → click the transfer → verify DEBIT and CREDIT are balanced.

API
All endpoints except /auth/**, /api/health, /actuator/** require Authorization: Bearer <jwt>.

Method	Path	Purpose	Notes
POST	/auth/register	Create user	Returns JWT
POST	/auth/login	Login	Returns JWT
GET	/api/me	Current user	401 without token
GET	/api/health	Health check	Public
POST	/api/accounts	Create account	Body: { "currency": "INR" }
GET	/api/accounts	List my accounts	Owner-scoped
GET	/api/accounts/{id}	Get one account	403 if not owner
POST	/api/transfers	Create transfer	Requires Idempotency-Key header
GET	/api/transfers	List my transfers	
GET	/api/transfers/{id}	Get one transfer	
GET	/api/ledger/{accountId}	Ledger entries for account	Owner-scoped
POST	/api/assistant/explain	Explain a reconciliation issue	Body: { "issueId": "<uuid>" }
GET	/api/reconciliation/issues	List open reconciliation issues	
Error codes
400 malformed request, missing Idempotency-Key

401 no/invalid JWT

403 not the account owner

404 not found

409 insufficient funds, idempotency conflict, request in progress

422 currency mismatch

Tests
bash
cd backend
mvn test
Three integration tests run against a real Postgres via Testcontainers:

TransferServiceIntegrationTest.doubleEntryInvariantHolds — a transfer writes balanced DEBIT + CREDIT entries and updates both balances correctly.

IdempotencyIntegrationTest.sameKeySameBodyReturnsSameTransfer — the same key + body returns the same transfer id and does not double-move money.

AnomalyExplainerTest.fallsBackWhenLlmThrows — when the LLM call throws (Groq down, rate limit, network), the deterministic fallback is returned.

CI runs all of these on every push. See the badge at the top.

Load test
bash
cd backend && mvn spring-boot:run &   # start backend
cd ..
k6 run load-test/transfer.js
Scenario: 50 VUs ramping to peak over 35 seconds, each doing a 1-paisa transfer with a unique idempotency key.

Metric	Value
Throughput	28.4 req/s
Success rate	100% (0 failed)
p50	1.38 s
p95	1.74 s
p99	1.92 s
What the numbers mean
All 1022 transfers succeeded; the ledger's global DEBIT == CREDIT invariant held under load.

The system is correct but not horizontally scalable on a single hot account pair.

The bottleneck is SELECT ... FOR UPDATE on the two accounts — all 50 VUs serialize on the same row locks.

Scaling levers (planned, not built)
Partition accounts across shards by account_id hash.

Move idempotency store to Redis (SET NX) to remove DB contention.

Async ledger writes via an event log (Kafka) with per-account sequential consumers.

Batch transfers to amortize lock-acquisition cost.

Read replicas for query endpoints.

Security and safety notes
Passwords hashed with BCrypt.

JWT-based stateless auth; no sessions in DB.

The LLM explainer is strictly read-only and has a deterministic fallback. It never authorizes money movement.

Ledger entries are append-only at the database level.

Idempotency-Key is required on POST /api/transfers — a missing header is rejected with 400.

The project stores no real money and integrates no real payment provider; the "PSP" is a simulated in-process class. See psp/SimulatedPspClient.java.

Known limitations / next steps
This is a portfolio project, not production. The gaps are intentional and documented so the design decisions are visible.

No deposit or withdrawal endpoints. Balances are funded directly via SQL for tests.

Single Postgres instance. No read replicas, no sharding. Load-test numbers reflect this.

In-process PSP. The simulated provider never leaves the JVM. A real integration would add webhooks, retry queues, and signature verification.

No multi-currency FX. Transfers require both accounts to share a currency.

LocalStorage JWT. Convenient for demos; a production app would use HttpOnly cookies with refresh tokens.

No observability beyond /actuator. Production would add OpenTelemetry traces and Prometheus metrics.

LLM prompt not evaluated for quality. A regression suite of labelled anomalies would be the next step.

Author
<Pratyush Sachan> — GitHub


