"use client";

import { useEffect, useState } from "react";
import AuthGate from "@/components/auth/AuthGate";
import { listAdminWalletActivity, type AdminWalletActivity, type AdminWalletActivityPage } from "@/components/admin/wallet-activity-api";
import { SeashellAmount } from "@/components/content/EarlyAccessIndicators";

const PAGE_SIZE = 20;

function dateLabel(value: string) {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Unavailable" : new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(date);
}

function WalletActivityRow({ entry }: { entry: AdminWalletActivity }) {
  const direction = entry.amount > 0 ? "Credit" : entry.amount < 0 ? "Debit" : "No change";
  const amountClass = entry.amount > 0 ? "text-emerald-100" : entry.amount < 0 ? "text-rose-100" : "text-white/75";
  const amountSign = entry.amount > 0 ? "+" : entry.amount < 0 ? "−" : "";

  return (
    <li className="grid gap-4 p-5 sm:grid-cols-2 lg:grid-cols-[0.9fr_1.2fr_1.2fr_1.4fr] lg:items-start lg:p-6">
      <div className="min-w-0">
        <p className="text-xs uppercase tracking-wide text-white/55">Ledger #{entry.id}</p>
        <p className="mt-1 break-words font-medium">{entry.owner.username ?? `User #${entry.owner.id}`}</p>
        <p className="text-xs text-white/50">Owner ID {entry.owner.id} · Wallet #{entry.walletId}</p>
        <time className="mt-2 block text-xs text-white/55" dateTime={entry.createdAt}>{dateLabel(entry.createdAt)}</time>
      </div>
      <div>
        <p className="break-words text-sm font-medium text-white/85">{entry.transactionType.replaceAll("_", " ")}</p>
        <p className={`mt-1 font-semibold ${amountClass}`} aria-label={`${direction}: ${entry.amount} Seashells`}>
          {direction}: {amountSign}<SeashellAmount amount={Math.abs(entry.amount)} />
        </p>
        <p className="mt-1 text-xs text-white/55">Balance after: <SeashellAmount amount={entry.balanceAfter} /></p>
      </div>
      <div className="space-y-1 text-sm text-white/70">
        <p>Actor: {entry.actor
          ? `${entry.actor.username ?? `User #${entry.actor.id}`} · ${entry.actor.role ?? "role unavailable"} · ID ${entry.actor.id}`
          : "Owner or not recorded"}</p>
        {entry.transactionType === "ADMINISTRATIVE_CREDIT" && <>
          <p>Credit reason: {entry.creditReason?.replaceAll("_", " ") ?? "Not recorded"}</p>
          {entry.creditNote && <p className="break-words text-xs text-white/55">Note: {entry.creditNote}</p>}
        </>}
      </div>
      <div className="space-y-1 text-sm text-white/70">
        <p>Purchase: {entry.purchase
          ? `#${entry.purchase.id} · ${entry.purchase.status}`
          : entry.relatedPurchaseId ? `#${entry.relatedPurchaseId} · record unavailable` : "None linked"}</p>
        <p>Gift: {entry.gift
          ? `#${entry.gift.id} · ${entry.gift.sourceType.replaceAll("_", " ")}`
          : entry.relatedGiftId ? `#${entry.relatedGiftId} · record unavailable` : "None linked"}</p>
        {entry.gift?.novelId != null && <p className="text-xs text-white/50">Gift novel ID {entry.gift.novelId}</p>}
        {entry.gift?.chapterId != null && <p className="text-xs text-white/50">Gift chapter ID {entry.gift.chapterId}</p>}
      </div>
    </li>
  );
}

function WalletActivityHistory() {
  const [page, setPage] = useState(0);
  const [data, setData] = useState<AdminWalletActivityPage | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    listAdminWalletActivity(page, PAGE_SIZE, controller.signal)
      .then((result) => { setData(result); setError(""); })
      .catch((reason: unknown) => {
        if (!controller.signal.aborted) {
          setError(reason instanceof Error ? reason.message : "Wallet activity could not be loaded.");
        }
      })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [page, retry]);

  function changePage(nextPage: number) {
    setLoading(true);
    setError("");
    setPage(nextPage);
  }

  return (
    <main className="min-h-screen bg-[#07141c] px-4 py-8 text-white sm:px-8 lg:px-12">
      <div className="mx-auto max-w-7xl">
        <header>
          <p className="text-xs font-semibold tracking-[0.24em] text-cyan-100/75">ADMINISTRATION</p>
          <h1 className="mt-3 text-3xl font-semibold tracking-tight sm:text-4xl">Wallet activity</h1>
          <p className="mt-3 max-w-3xl text-sm leading-6 text-white/70">Platform-wide, read-only ledger history. Amount labels identify credits and debits independently of color. This page does not change balances or transaction records.</p>
        </header>

        <section className="mt-6 overflow-hidden rounded-2xl border border-white/15 bg-black/20" aria-label="Platform wallet ledger">
          {loading && <p className="p-6 text-sm text-white/70" role="status">Loading wallet activity…</p>}
          {!loading && error && <div className="p-6" role="alert"><p className="text-sm text-red-100">{error}</p><button type="button" onClick={() => { setLoading(true); setError(""); setRetry((value) => value + 1); }} className="mt-3 text-sm underline">Try again</button></div>}
          {!loading && !error && data?.content.length === 0 && <p className="p-6 text-sm text-white/70">No wallet transactions have been recorded.</p>}
          {!loading && !error && data && data.content.length > 0 && <>
            <ol className="divide-y divide-white/10">
              {data.content.map((entry) => <WalletActivityRow key={entry.id} entry={entry} />)}
            </ol>
            <footer className="flex flex-wrap items-center justify-between gap-3 border-t border-white/10 px-5 py-4 text-sm text-white/65">
              <span>{data.totalElements} {data.totalElements === 1 ? "transaction" : "transactions"}</span>
              {data.totalPages > 1 && <nav aria-label="Wallet activity pages" className="flex items-center gap-3">
                <button type="button" disabled={loading || page === 0} onClick={() => changePage(page - 1)} className="rounded-full border border-white/20 px-3 py-1.5 disabled:opacity-40">Previous</button>
                <span>Page {data.page + 1} of {data.totalPages}</span>
                <button type="button" disabled={loading || page + 1 >= data.totalPages} onClick={() => changePage(page + 1)} className="rounded-full border border-white/20 px-3 py-1.5 disabled:opacity-40">Next</button>
              </nav>}
            </footer>
          </>}
        </section>
      </div>
    </main>
  );
}

export default function AdminWalletActivityPage() {
  return <AuthGate mode="admin"><WalletActivityHistory /></AuthGate>;
}
