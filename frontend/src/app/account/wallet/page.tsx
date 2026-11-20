"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import AuthGate from "@/components/auth/AuthGate";
import SiteFooter from "@/components/site/SiteFooter";
import SiteNavbar from "@/components/site/SiteNavbar";
import { SeashellAmount } from "@/components/content/EarlyAccessIndicators";
import { useAuth } from "@/components/auth/AuthProvider";

type Transaction = {
  id: number;
  amount: number;
  balanceAfter: number;
  transactionType: string;
  creditReason: string | null;
  creditNote: string | null;
  createdAt: string;
};
type WalletPageData = { content: Transaction[]; page: number; size: number; totalElements: number; totalPages: number };
type WalletView = { balance: number };
const PAGE_SIZE = 20;

function formatDate(value: string) {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Unknown date" : new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(date);
}

function WalletHistory() {
  const { user } = useAuth();
  const [page, setPage] = useState(0);
  const [data, setData] = useState<WalletPageData | null>(null);
  const [balance, setBalance] = useState<number | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    let active = true;
    Promise.all([
      fetch(`/api/wallet/ledger?page=${page}&size=${PAGE_SIZE}`, { credentials: "same-origin", cache: "no-store", signal: controller.signal }),
      fetch("/api/wallet", { credentials: "same-origin", cache: "no-store", signal: controller.signal }),
    ]).then(async ([ledgerResponse, walletResponse]) => {
      if (!ledgerResponse.ok || !walletResponse.ok) throw new Error("Wallet history could not be loaded.");
      const [ledger, wallet] = await Promise.all([
        ledgerResponse.json() as Promise<WalletPageData>,
        walletResponse.json() as Promise<WalletView>,
      ]);
      if (active) { setData(ledger); setBalance(wallet.balance); setError(""); }
    }).catch((reason: unknown) => {
      if (active && !(reason instanceof Error && reason.name === "AbortError")) {
        setError(reason instanceof Error ? reason.message : "Wallet history could not be loaded.");
      }
    }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; controller.abort(); };
  }, [page, retry]);
  const isLoading = loading || (data !== null && data.page !== page && !error);

  return (
    <div className="min-h-screen"><SiteNavbar /><main className="account-history-page">
      <header className="account-history-heading"><p className="home-eyebrow">Your account</p><h1>Wallet history</h1><p>Review your Seashell balance and every wallet transaction.</p>
        <nav aria-label="Account history navigation"><Link href={`/profiles/${encodeURIComponent(user?.username ?? "")}`}>Profile</Link><Link href="/account/purchases">Purchase history</Link></nav>
        {balance !== null && <div className="account-history-balance"><span>Current balance</span><SeashellAmount amount={balance} /></div>}
      </header>
      {error && <div className="account-history-error" role="alert"><p>{error}</p><button type="button" onClick={() => { setLoading(true); setError(""); setRetry((value) => value + 1); }}>Try again</button></div>}
      <section className="account-history-list" aria-label="Wallet transactions">
        {isLoading && <p className="account-history-state" role="status">Loading transactions…</p>}
        {!loading && !error && data?.content.length === 0 && <p className="account-history-state">No wallet transactions yet.</p>}
        {data?.content.map((transaction) => (
          <article className="account-history-transaction" key={transaction.id}>
            <div className="account-history-transaction__details">
              <h2>{transaction.transactionType.replaceAll("_", " ")}</h2>
              <time dateTime={transaction.createdAt}>{formatDate(transaction.createdAt)}</time>
              {(transaction.creditReason || transaction.creditNote) && <p>{transaction.creditReason?.replaceAll("_", " ")}{transaction.creditNote ? ` · ${transaction.creditNote}` : ""}</p>}
            </div>
            <div className={`account-history-transaction__amount ${transaction.amount > 0 ? "is-credit" : "is-debit"}`}>
              <span>{transaction.amount > 0 ? "Credit" : "Debit"}</span><SeashellAmount amount={Math.abs(transaction.amount)} />
              <small>Balance after: {transaction.balanceAfter} Seashells</small>
            </div>
          </article>
        ))}
        {data && data.totalPages > 1 && <nav className="account-history-pagination" aria-label="Wallet transaction pages">
          <button type="button" disabled={isLoading || page === 0} onClick={() => setPage((value) => value - 1)}>Previous</button>
          <span>Page {page + 1} of {data.totalPages}</span>
          <button type="button" disabled={isLoading || page + 1 >= data.totalPages} onClick={() => setPage((value) => value + 1)}>Next</button>
        </nav>}
      </section>
    </main><SiteFooter /></div>
  );
}

export default function WalletHistoryPage() {
  return <AuthGate mode="authenticated"><WalletHistory /></AuthGate>;
}
