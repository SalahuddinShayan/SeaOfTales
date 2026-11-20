"use client";

import Link from "next/link";
import { useEffect, useState, type FormEvent } from "react";
import AuthGate from "@/components/auth/AuthGate";
import { SeashellAmount } from "@/components/content/EarlyAccessIndicators";

type UserOption = { id: number; username: string; email: string; role: string };
type LedgerEntry = {
  id: number;
  amount: number;
  balanceAfter: number;
  transactionType: string;
  creditReason: string | null;
  creditNote: string | null;
  createdAt: string;
};
type WalletDetails = {
  userId: number;
  username: string;
  email: string;
  role: string;
  balance: number;
  ledger: LedgerEntry[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};
type PendingCredit = { userId: number; username: string; amount: number; reason: string; note: string; key: string };

const REASONS = [
  ["PROMOTIONAL_EVENT", "Promotional event"],
  ["SUPPORT_ADJUSTMENT", "Support adjustment"],
  ["INTERNAL_TESTING", "Internal testing"],
  ["OTHER", "Other"],
] as const;
const LEDGER_PAGE_SIZE = 20;

function formatDate(value: string) {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Unknown date" : new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(date);
}

function WalletManagement() {
  const [query, setQuery] = useState("");
  const [users, setUsers] = useState<UserOption[]>([]);
  const [searching, setSearching] = useState(false);
  const [selected, setSelected] = useState<UserOption | null>(null);
  const [details, setDetails] = useState<WalletDetails | null>(null);
  const [ledgerPage, setLedgerPage] = useState(0);
  const [amount, setAmount] = useState("");
  const [reason, setReason] = useState("");
  const [note, setNote] = useState("");
  const [pending, setPending] = useState<PendingCredit | null>(null);
  const [loadingDetails, setLoadingDetails] = useState(false);
  const [crediting, setCrediting] = useState(false);
  const [error, setError] = useState("");
  const [feedback, setFeedback] = useState("");

  useEffect(() => {
    const normalized = query.trim();
    const controller = new AbortController();
    const timer = window.setTimeout(async () => {
      if (normalized.length < 2) {
        setUsers([]);
        setSearching(false);
        return;
      }
      setSearching(true);
      setError("");
      try {
        const response = await fetch(`/api/admin/wallet-credits/users/search?query=${encodeURIComponent(normalized)}`, {
          credentials: "same-origin",
          cache: "no-store",
          signal: controller.signal,
        });
        const body = await response.json().catch(() => null);
        if (!response.ok) throw new Error(body?.message ?? "Users could not be searched.");
        setUsers(body as UserOption[]);
      } catch (cause) {
        if (!(cause instanceof Error && cause.name === "AbortError")) {
          setError(cause instanceof Error ? cause.message : "Users could not be searched.");
          setUsers([]);
        }
      } finally {
        if (!controller.signal.aborted) setSearching(false);
      }
    }, normalized.length < 2 ? 0 : 250);
    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [query]);

  async function loadDetails(user: UserOption, page = 0) {
    setSelected(user);
    setLedgerPage(page);
    setDetails(null);
    setLoadingDetails(true);
    setError("");
    setFeedback("");
    try {
      const response = await fetch(`/api/admin/wallet-credits/users/${user.id}?page=${page}&size=${LEDGER_PAGE_SIZE}`, {
        credentials: "same-origin",
        cache: "no-store",
      });
      const body = await response.json().catch(() => null);
      if (!response.ok) throw new Error(body?.message ?? "Wallet details could not be loaded.");
      setDetails(body as WalletDetails);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Wallet details could not be loaded.");
    } finally {
      setLoadingDetails(false);
    }
  }

  async function submitCredit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selected || !details) return;
    setError("");
    setFeedback("");

    let operation = pending;
    if (!operation) {
      const parsedAmount = Number(amount);
      if (!Number.isSafeInteger(parsedAmount) || parsedAmount <= 0) {
        setError("Enter a positive whole number of Seashells.");
        return;
      }
      if (!reason) {
        setError("Select a credit reason.");
        return;
      }
      if (reason === "OTHER" && note.trim().length < 10) {
        setError("For Other, provide a note of at least 10 characters.");
        return;
      }
      operation = { userId: selected.id, username: selected.username, amount: parsedAmount, reason, note: note.trim(), key: crypto.randomUUID() };
      setPending(operation);
    }

    setCrediting(true);
    try {
      const response = await fetch(`/api/admin/wallet-credits/users/${operation.userId}`, {
        method: "POST",
        credentials: "same-origin",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          amount: operation.amount,
          idempotencyKey: operation.key,
          reason: operation.reason,
          note: operation.note || null,
        }),
      });
      const body = await response.json().catch(() => null);
      if (!response.ok) {
        if (response.status >= 400 && response.status < 500 && response.status !== 409) setPending(null);
        throw new Error(body?.message ?? "Wallet credit could not be completed.");
      }
      setPending(null);
      setAmount("");
      setReason("");
      setNote("");
      await loadDetails(selected, ledgerPage);
      setFeedback(`${operation.amount} Seashells credited to ${operation.username}. New balance: ${body.resultingBalance}.`);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Wallet credit could not be completed.");
    } finally {
      setCrediting(false);
    }
  }

  return (
    <main className="admin-contact-page admin-wallet-page">
      <header className="admin-contact-heading">
        <Link href="/" className="site-brand">SEA OF TALES</Link>
        <p className="home-eyebrow">Administration</p>
        <h1>Wallet management</h1>
        <p>Search for a reader, review their Seashell balance and ledger, and record an audited administrative credit.</p>
        <nav className="admin-comment-reports-nav" aria-label="Admin navigation">
          <Link href="/admin/invitations">Invitations</Link>
          <Link href="/admin/contact">Contact inbox</Link>
          <Link href="/admin/comment-reports">Comment reports</Link>
        </nav>
      </header>

      {error && <div className="contact-message contact-message--error" role="alert">{error}</div>}
      {feedback && <p className="admin-wallet-feedback" role="status">{feedback}</p>}

      <section className="admin-wallet-search" aria-labelledby="wallet-search-heading">
        <h2 id="wallet-search-heading">Find a user</h2>
        <label htmlFor="wallet-user-search">Username or email</label>
        <input id="wallet-user-search" type="search" autoComplete="off" minLength={2} disabled={pending !== null}
          value={query} onChange={(event) => setQuery(event.target.value)}
          placeholder="Search by username or email" />
        {searching && <p role="status">Searching…</p>}
        {!searching && query.trim().length >= 2 && users.length === 0 && !error && <p>No matching users found.</p>}
        {users.length > 0 && (
          <ul className="admin-wallet-user-results" aria-label="Matching users">
            {users.map((user) => (
              <li key={user.id}>
                <button type="button" aria-pressed={selected?.id === user.id} disabled={pending !== null || loadingDetails} onClick={() => void loadDetails(user)}>
                  <strong>{user.username}</strong><span>{user.email}</span><small>{user.role}</small>
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>

      {selected && (
        <section className="admin-wallet-panel" aria-labelledby="wallet-panel-heading">
          <header className="admin-wallet-panel__heading">
            <div><p className="home-eyebrow">Selected account</p><h2 id="wallet-panel-heading">{selected.username}</h2><p>{selected.email} · {selected.role}</p></div>
            {details && <div className="admin-wallet-balance"><span>Current balance</span><SeashellAmount amount={details.balance} /></div>}
          </header>

          <form className="admin-wallet-credit-form" onSubmit={(event) => void submitCredit(event)}>
            <h3>Credit Seashells</h3>
            <label htmlFor="wallet-credit-amount">Amount</label>
            <input id="wallet-credit-amount" type="number" min="1" step="1" required inputMode="numeric"
              value={pending?.amount ?? amount} disabled={crediting || pending !== null}
              onChange={(event) => setAmount(event.target.value)} />
            <label htmlFor="wallet-credit-reason">Reason</label>
            <select id="wallet-credit-reason" required value={pending?.reason ?? reason} disabled={crediting || pending !== null}
              onChange={(event) => setReason(event.target.value)}>
              <option value="">Select a reason</option>
              {REASONS.map(([value, label]) => <option value={value} key={value}>{label}</option>)}
            </select>
            {(reason === "OTHER" || pending?.reason === "OTHER") && (
              <>
                <label htmlFor="wallet-credit-note">Audit note</label>
                <textarea id="wallet-credit-note" rows={3} maxLength={500}
                  required minLength={10} value={pending?.note ?? note} disabled={crediting || pending !== null}
                  onChange={(event) => setNote(event.target.value)}
                  placeholder="Explain this administrative adjustment (at least 10 characters)" />
              </>
            )}
            {pending && <p className="admin-wallet-pending" role="status">The previous request may have completed. Retry the same credit safely; its idempotency key is preserved.</p>}
            <button type="submit" disabled={crediting || loadingDetails || !details}>
              {crediting ? "Recording credit…" : pending ? "Retry same credit" : "Credit wallet"}
            </button>
          </form>

          <section className="admin-wallet-ledger" aria-labelledby="wallet-ledger-heading">
            <header><div><h3 id="wallet-ledger-heading">Transaction history</h3><p>{details ? `${details.totalElements} ledger entries` : "Loading wallet history…"}</p></div></header>
            {loadingDetails && <p role="status">Loading wallet details…</p>}
            {!loadingDetails && details?.ledger.length === 0 && <p>No wallet transactions yet.</p>}
            {details && details.ledger.length > 0 && (
              <div className="admin-wallet-ledger__list">
                {details.ledger.map((entry) => (
                  <article key={entry.id}>
                    <div><strong>{entry.transactionType.replaceAll("_", " ")}</strong>
                      <span>{entry.creditReason?.replaceAll("_", " ") ?? "—"}{entry.creditNote ? ` · ${entry.creditNote}` : ""}</span>
                      <time dateTime={entry.createdAt}>{formatDate(entry.createdAt)}</time></div>
                    <div className="admin-wallet-ledger__amount"><span>{entry.amount > 0 ? "+" : ""}{entry.amount}</span><small>Balance {entry.balanceAfter}</small></div>
                  </article>
                ))}
              </div>
            )}
            {details && details.totalPages > 1 && (
              <nav className="admin-wallet-pagination" aria-label="Wallet transaction pages">
                <button type="button" disabled={loadingDetails || ledgerPage === 0} onClick={() => void loadDetails(selected, ledgerPage - 1)}>Previous</button>
                <span>Page {details.page + 1} of {details.totalPages}</span>
                <button type="button" disabled={loadingDetails || ledgerPage + 1 >= details.totalPages} onClick={() => void loadDetails(selected, ledgerPage + 1)}>Next</button>
              </nav>
            )}
          </section>
        </section>
      )}
    </main>
  );
}

export default function AdminWalletPage() {
  return <AuthGate mode="admin"><WalletManagement /></AuthGate>;
}
