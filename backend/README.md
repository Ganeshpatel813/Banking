# Backend - Core Payment Ledger

Spring Boot backend for a concurrent digital wallet and double-entry ledger.

## Key modules

- `AuthController` - JWT login and user registration.
- `WalletController` - balance, deposit, withdrawal, and peer-to-peer transfer APIs.
- `AuditController` - auditor-only ledger summary and immutable entry listing.
- `FinancialPostingService` - transactional wallet balance updates and double-entry ledger posting.
- `IdempotencyService` - Redis-backed idempotency key processing and replay.

## Concurrency and integrity design

- Money movement is wrapped in `@Transactional(isolation = Isolation.REPEATABLE_READ)`.
- Wallet rows are loaded with JPA `PESSIMISTIC_WRITE` locks before debit/credit mutation.
- Transfers lock the two wallet rows in ascending wallet ID order to reduce deadlock risk under load.
- Every posted movement creates paired ledger entries:
  - transfers: sender debit + receiver credit;
  - deposits: treasury debit + user credit;
  - withdrawals: user debit + treasury credit.
- Ledger entry columns are marked `updatable = false` to preserve immutable audit history.
- Redis `Idempotency-Key` values are stored per user and payload hash for 24 hours by default.

## Configuration

Defaults are in `src/main/resources/application.yml` and can be overridden with environment variables:

| Variable | Default |
| --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/payment_ledger?...` |
| `DB_USERNAME` | `ledger` |
| `DB_PASSWORD` | `ledger` |
| `REDIS_HOST` | `localhost` |
| `REDIS_PORT` | `6379` |
| `JWT_SECRET` | development placeholder |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` |

## Run

```bash
cd backend
./mvnw spring-boot:run
```

If Maven Wrapper is not present, use local Maven:

```bash
cd backend
mvn spring-boot:run
```

Demo users are seeded on first startup:

| Username | Password | Role |
| --- | --- | --- |
| `alice` | `password` | USER |
| `bob` | `password` | USER |
| `auditor` | `password` | AUDITOR |

## Important endpoints

- `POST /api/auth/login`
- `POST /api/auth/register`
- `GET /api/wallet/me`
- `POST /api/wallet/deposit` with `Idempotency-Key`
- `POST /api/wallet/withdraw` with `Idempotency-Key`
- `POST /api/wallet/transfer` with `Idempotency-Key`
- `GET /api/admin/ledger/summary` as AUDITOR
- `GET /api/admin/ledger/entries` as AUDITOR
