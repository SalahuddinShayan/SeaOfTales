"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { SeashellAmount } from "@/components/content/EarlyAccessIndicators";

type WalletView = { balance: number };
type WalletTransaction = {
  id: number;
  amount: number;
  balanceAfter: number;
  transactionType: string;
  creditReason: string | null;
  creditNote: string | null;
  createdAt: string;
};
type WalletLedgerPage = { content: WalletTransaction[] };
type Purchase = {
  id: number;
  novelId: number;
  novelTitle: string;
  chapterId: number;
  chapterNumber: string;
  chapterTitle: string;
  purchasedAt: string;
  amountPaid: number;
  status: string;
  readable: boolean;
};
type PurchasePage = { content: Purchase[] };
type Summary = { balance: number; transactions: WalletTransaction[]; purchases: Purchase[] };

function formatDate(value: string) {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Unknown date" : new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(date);
}

function ProfileWalletSummary() {
  const [summary, setSummary] = useState<Summary | null>(null);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    let active = true;
    async function load() {
      try {
        const [walletResponse, ledgerResponse, purchasesResponse] = await Promise.all([
          fetch("/api/wallet", { credentials: "same-origin", cache: "no-store", signal: controller.signal }),
          fetch("/api/wallet/ledger?page=0&size=3", { credentials: "same-origin", cache: "no-store", signal: controller.signal }),
          fetch("/api/chapters/purchases/me?page=0&size=3", { credentials: "same-origin", cache: "no-store", signal: controller.signal }),
        ]);
        if (!walletResponse.ok || !ledgerResponse.ok || !purchasesResponse.ok) {
          throw new Error("Wallet and purchase history could not be loaded.");
        }
        const [wallet, ledger, purchases] = await Promise.all([
          walletResponse.json() as Promise<WalletView>,
          ledgerResponse.json() as Promise<WalletLedgerPage>,
          purchasesResponse.json() as Promise<PurchasePage>,
        ]);
        if (active) {
          setSummary({ balance: wallet.balance, transactions: ledger.content, purchases: purchases.content });
          setError("");
        }
      } catch (reason) {
        if (active && !(reason instanceof Error && reason.name === "AbortError")) {
          setError(reason instanceof Error ? reason.message : "Wallet and purchase history could not be loaded.");
        }
      }
    }
    void load();
    return () => { active = false; controller.abort(); };
  }, [retry]);

  return (
    <section className="profile-financial" aria-labelledby="profile-financial-heading">
      <header className="profile-financial__heading">
        <div><p className="home-eyebrow">Your account</p><h2 id="profile-financial-heading">Wallet &amp; purchases</h2></div>
        <nav aria-label="Wallet and purchase history">
          <Link href="/account/wallet">Wallet history</Link>
          <Link href="/account/purchases">Purchase history</Link>
        </nav>
      </header>
      {error && <div className="profile-financial__state" role="alert"><p>{error}</p><button type="button" onClick={() => setRetry((value) => value + 1)}>Try again</button></div>}
      {!summary && !error && <p className="profile-financial__state" role="status">Loading wallet and purchases…</p>}
      {summary && (
        <div className="profile-financial__grid">
          <section aria-labelledby="profile-wallet-balance-heading">
            <header><h3 id="profile-wallet-balance-heading">Wallet balance</h3><SeashellAmount amount={summary.balance} /></header>
            {summary.transactions.length === 0 ? <p className="profile-financial__empty">No wallet transactions yet.</p> : (
              <ul>{summary.transactions.map((transaction) => (
                <li key={transaction.id}>
                  <span>{transaction.transactionType.replaceAll("_", " ")}<small>{formatDate(transaction.createdAt)}</small></span>
                  <strong className={transaction.amount > 0 ? "profile-financial__credit" : "profile-financial__debit"}>
                    {transaction.amount > 0 ? "+" : "−"}<SeashellAmount amount={Math.abs(transaction.amount)} />
                  </strong>
                </li>
              ))}</ul>
            )}
            <Link className="profile-financial__more" href="/account/wallet">View all transactions</Link>
          </section>
          <section aria-labelledby="profile-purchases-heading">
            <header><h3 id="profile-purchases-heading">Recent chapter purchases</h3></header>
            {summary.purchases.length === 0 ? <p className="profile-financial__empty">No chapter purchases yet.</p> : (
              <ul>{summary.purchases.map((purchase) => (
                <li key={purchase.id}>
                  <span>
                    <Link href={`/novels/${purchase.novelId}`}>{purchase.novelTitle}</Link>
                    <small>Chapter {purchase.chapterNumber}: {purchase.chapterTitle} · {formatDate(purchase.purchasedAt)}</small>
                  </span>
                  <SeashellAmount amount={purchase.amountPaid} />
                </li>
              ))}</ul>
            )}
            <Link className="profile-financial__more" href="/account/purchases">View all purchases</Link>
          </section>
        </div>
      )}
    </section>
  );
}

export default ProfileWalletSummary;
