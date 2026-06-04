# Finance & Banking - Core Payment Ledger & Wallet System

Full-stack digital wallet project with separate backend and frontend folders.

- `backend/` - Java 21, Spring Boot, Spring Security JWT, Spring Data JPA, MySQL, Redis idempotency.
- `frontend/` - React + Vite wallet and auditor dashboard.
- `docker-compose.yml` - local MySQL and Redis services.

## Business goal

The system demonstrates a zero-fault core payment ledger pattern for deposits, withdrawals, and peer-to-peer transfers. It protects financial integrity with:

1. double-entry ledger postings;
2. database transactions and pessimistic row locks;
3. Redis idempotency keys to prevent duplicate charges;
4. JWT-protected user and auditor APIs.

## Start locally

Start infrastructure:

```bash
docker compose up -d mysql redis
```

Run backend:

```bash
cd backend
mvn spring-boot:run
```

Run frontend in another terminal:

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

## Demo accounts

| Username | Password | Purpose |
| --- | --- | --- |
| `alice` | `password` | End user with seeded balance |
| `bob` | `password` | Transfer recipient |
| `auditor` | `password` | Admin ledger audit dashboard |

## API example

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"alice","password":"password"}'
```

Use the returned JWT as `Authorization: Bearer <token>` and include an `Idempotency-Key` header for every money movement request.

## Ledger model

Every posted transaction writes immutable debit and credit entries in the same database transaction as wallet balance updates. The auditor summary verifies `Total Debits == Total Credits` across the ledger.

## Load testing note

For JMeter or other concurrent load tools, target `POST /api/wallet/transfer` with unique idempotency keys per logical transfer. Reusing the same idempotency key with the same payload will replay the first result; reusing it with a different payload returns `409 Conflict`.
