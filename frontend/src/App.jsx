import { useEffect, useMemo, useState } from 'react';
import { apiRequest, newIdempotencyKey } from './api.js';

const storedSession = () => {
  try {
    return JSON.parse(localStorage.getItem('ledger-session'));
  } catch {
    return null;
  }
};

function App() {
  const [session, setSession] = useState(storedSession);
  const [authMode, setAuthMode] = useState('login');
  const [authForm, setAuthForm] = useState({ username: 'alice', password: 'password' });
  const [wallet, setWallet] = useState(null);
  const [summary, setSummary] = useState(null);
  const [entries, setEntries] = useState([]);
  const [moneyForm, setMoneyForm] = useState({ amount: '25.0000' });
  const [transferForm, setTransferForm] = useState({ receiverUserId: '2', amount: '10.0000', memo: 'Dinner split' });
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');
  const isAuditor = session?.role === 'AUDITOR';

  const authTitle = useMemo(() => (authMode === 'login' ? 'Sign in' : 'Create account'), [authMode]);

  useEffect(() => {
    if (!session) {
      return;
    }
    localStorage.setItem('ledger-session', JSON.stringify(session));
    refreshWallet();
    if (session.role === 'AUDITOR') {
      refreshAudit();
    }
  }, [session]);

  async function handleAuth(event) {
    event.preventDefault();
    setError('');
    setNotice('');
    try {
      const response = await apiRequest(`/api/auth/${authMode}`, {
        method: 'POST',
        body: authForm,
      });
      setSession(response);
      setNotice(`Authenticated as ${response.username}`);
    } catch (err) {
      setError(err.message);
    }
  }

  function logout() {
    localStorage.removeItem('ledger-session');
    setSession(null);
    setWallet(null);
    setEntries([]);
    setSummary(null);
    setNotice('Signed out');
  }

  async function refreshWallet() {
    try {
      const response = await apiRequest('/api/wallet/me', { token: session.token });
      setWallet(response);
    } catch (err) {
      setError(err.message);
    }
  }

  async function refreshAudit() {
    try {
      const [summaryResponse, entriesResponse] = await Promise.all([
        apiRequest('/api/admin/ledger/summary', { token: session.token }),
        apiRequest('/api/admin/ledger/entries', { token: session.token }),
      ]);
      setSummary(summaryResponse);
      setEntries(entriesResponse);
    } catch (err) {
      setError(err.message);
    }
  }

  async function submitMoney(path) {
    setError('');
    setNotice('');
    try {
      const response = await apiRequest(`/api/wallet/${path}`, {
        method: 'POST',
        token: session.token,
        idempotencyKey: newIdempotencyKey(),
        body: { amount: moneyForm.amount },
      });
      setNotice(`${response.type} posted. Transaction ${response.transactionId}`);
      await refreshWallet();
      if (isAuditor) await refreshAudit();
    } catch (err) {
      setError(err.message);
    }
  }

  async function submitTransfer(event) {
    event.preventDefault();
    setError('');
    setNotice('');
    try {
      const response = await apiRequest('/api/wallet/transfer', {
        method: 'POST',
        token: session.token,
        idempotencyKey: newIdempotencyKey(),
        body: {
          receiverUserId: Number(transferForm.receiverUserId),
          amount: transferForm.amount,
          memo: transferForm.memo,
        },
      });
      setNotice(`Transfer posted. Transaction ${response.transactionId}`);
      await refreshWallet();
      if (isAuditor) await refreshAudit();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <main className="app-shell">
      <section className="hero">
        <div>
          <p className="eyebrow">Finance & Banking</p>
          <h1>Core Payment Ledger & Wallet System</h1>
          <p>
            A Spring Boot and React demo for concurrent wallet payments, Redis idempotency keys,
            JWT security, and a double-entry audit ledger.
          </p>
        </div>
        {session && (
          <button className="secondary" onClick={logout}>Logout</button>
        )}
      </section>

      {notice && <div className="notice">{notice}</div>}
      {error && <div className="error">{error}</div>}

      {!session ? (
        <section className="card auth-card">
          <div className="tabs">
            <button className={authMode === 'login' ? 'active' : ''} onClick={() => setAuthMode('login')}>Login</button>
            <button className={authMode === 'register' ? 'active' : ''} onClick={() => setAuthMode('register')}>Register</button>
          </div>
          <h2>{authTitle}</h2>
          <p className="hint">Demo users: alice/password, bob/password, auditor/password</p>
          <form onSubmit={handleAuth} className="form-grid">
            <label>
              Username
              <input value={authForm.username} onChange={(e) => setAuthForm({ ...authForm, username: e.target.value })} />
            </label>
            <label>
              Password
              <input type="password" value={authForm.password} onChange={(e) => setAuthForm({ ...authForm, password: e.target.value })} />
            </label>
            <button type="submit">{authTitle}</button>
          </form>
        </section>
      ) : (
        <div className="dashboard-grid">
          <section className="card balance-card">
            <p className="eyebrow">Signed in as {session.username}</p>
            <h2>Wallet Balance</h2>
            <div className="balance">{wallet ? Number(wallet.balance).toFixed(4) : 'Loading...'}</div>
            <p>Wallet #{wallet?.walletId} | User #{wallet?.userId}</p>
            <button className="secondary" onClick={refreshWallet}>Refresh balance</button>
          </section>

          <section className="card">
            <h2>Deposit / Withdraw</h2>
            <label>
              Amount
              <input value={moneyForm.amount} onChange={(e) => setMoneyForm({ amount: e.target.value })} />
            </label>
            <div className="button-row">
              <button onClick={() => submitMoney('deposit')}>Deposit</button>
              <button className="danger" onClick={() => submitMoney('withdraw')}>Withdraw</button>
            </div>
          </section>

          <section className="card wide">
            <h2>Peer-to-Peer Transfer</h2>
            <form onSubmit={submitTransfer} className="form-grid three">
              <label>
                Receiver user ID
                <input value={transferForm.receiverUserId} onChange={(e) => setTransferForm({ ...transferForm, receiverUserId: e.target.value })} />
              </label>
              <label>
                Amount
                <input value={transferForm.amount} onChange={(e) => setTransferForm({ ...transferForm, amount: e.target.value })} />
              </label>
              <label>
                Memo
                <input value={transferForm.memo} onChange={(e) => setTransferForm({ ...transferForm, memo: e.target.value })} />
              </label>
              <button type="submit">Send funds</button>
            </form>
          </section>

          {isAuditor && (
            <section className="card wide auditor-card">
              <div className="section-header">
                <div>
                  <p className="eyebrow">Auditor Dashboard</p>
                  <h2>Double-Entry Ledger</h2>
                </div>
                <button className="secondary" onClick={refreshAudit}>Refresh audit</button>
              </div>
              {summary && (
                <div className="summary-grid">
                  <div><span>Total Debits</span><strong>{Number(summary.totalDebits).toFixed(4)}</strong></div>
                  <div><span>Total Credits</span><strong>{Number(summary.totalCredits).toFixed(4)}</strong></div>
                  <div><span>Status</span><strong className={summary.balanced ? 'ok' : 'bad'}>{summary.balanced ? 'Balanced' : 'Out of balance'}</strong></div>
                  <div><span>Entries</span><strong>{summary.entryCount}</strong></div>
                </div>
              )}
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Time</th>
                      <th>Txn</th>
                      <th>User</th>
                      <th>Direction</th>
                      <th>Amount</th>
                      <th>Balance After</th>
                      <th>Memo</th>
                    </tr>
                  </thead>
                  <tbody>
                    {entries.map((entry) => (
                      <tr key={entry.entryId}>
                        <td>{new Date(entry.createdAt).toLocaleString()}</td>
                        <td>{entry.transactionType}<br /><small>{entry.transactionId.slice(0, 8)}</small></td>
                        <td>{entry.username}</td>
                        <td className={entry.direction === 'CREDIT' ? 'credit' : 'debit'}>{entry.direction}</td>
                        <td>{Number(entry.amount).toFixed(4)}</td>
                        <td>{Number(entry.balanceAfter).toFixed(4)}</td>
                        <td>{entry.memo}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </section>
          )}
        </div>
      )}
    </main>
  );
}

export default App;
