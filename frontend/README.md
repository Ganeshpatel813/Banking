# Frontend - Wallet UI

React + Vite frontend for the payment ledger backend.

## Run

```bash
cd frontend
npm install
npm run dev
```

The app expects the backend at `http://localhost:8080`. Override with:

```bash
VITE_API_BASE_URL=http://localhost:8080 npm run dev
```

## Screens

- Login/register form with demo credentials.
- User wallet balance with deposit and withdrawal actions.
- Peer-to-peer transfer form using receiver user ID.
- Auditor dashboard showing total debits, total credits, balance status, and recent ledger entries.

Each money movement generates a fresh `Idempotency-Key` header before calling the backend.
