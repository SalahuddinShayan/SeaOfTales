"use client";

import { useEffect, useState } from "react";
import AuthGate from "@/components/auth/AuthGate";
import { listAdminPurchases, type AdminPurchasePage } from "@/components/admin/purchases-api";
import { SeashellAmount } from "@/components/content/EarlyAccessIndicators";

const PAGE_SIZE = 20;

function dateLabel(value: string) {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Unavailable" : new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(date);
}

function PurchasesHistory() {
  const [page, setPage] = useState(0);
  const [data, setData] = useState<AdminPurchasePage | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    listAdminPurchases(page, PAGE_SIZE, controller.signal)
      .then((result) => { setData(result); setError(""); })
      .catch((reason: unknown) => {
        if (!controller.signal.aborted) {
          setError(reason instanceof Error ? reason.message : "Purchases could not be loaded.");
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
          <h1 className="mt-3 text-3xl font-semibold tracking-tight sm:text-4xl">Chapter purchases</h1>
          <p className="mt-3 max-w-2xl text-sm leading-6 text-white/70">Inspect completed chapter purchases and their recorded wallet and entitlement references.</p>
        </header>

        <section className="mt-6 overflow-hidden rounded-2xl border border-white/15 bg-black/20" aria-label="Chapter purchase history">
          {loading && <p className="p-6 text-sm text-white/70" role="status">Loading purchases…</p>}
          {!loading && error && <div className="p-6" role="alert"><p className="text-sm text-red-100">{error}</p><button type="button" onClick={() => { setLoading(true); setError(""); setRetry((value) => value + 1); }} className="mt-3 text-sm underline">Try again</button></div>}
          {!loading && !error && data?.content.length === 0 && <p className="p-6 text-sm text-white/70">No chapter purchases have been recorded.</p>}
          {!loading && !error && data && data.content.length > 0 && (
            <>
              <ol className="divide-y divide-white/10">
                {data.content.map((purchase) => (
                  <li key={purchase.id} className="grid gap-4 p-5 sm:grid-cols-2 lg:grid-cols-[1.1fr_1.4fr_0.8fr_1fr] lg:items-start lg:p-6">
                    <div className="min-w-0">
                      <p className="text-xs uppercase tracking-wide text-white/55">Purchase #{purchase.id}</p>
                      <p className="mt-1 break-words font-medium">{purchase.buyer.username ?? "Unknown user"}</p>
                      <p className="break-all text-sm text-white/60">{purchase.buyer.email ?? `User #${purchase.buyer.id}`}</p>
                      <p className="text-xs text-white/50">User ID {purchase.buyer.id}</p>
                    </div>
                    <div className="min-w-0">
                      <p className="break-words font-medium">{purchase.novelTitle ?? `Novel #${purchase.novelId}`}</p>
                      <p className="text-sm text-white/70">Novel #{purchase.novelId} · Chapter {purchase.chapterNumber}: {purchase.chapterTitle}</p>
                      <p className="text-xs text-white/50">Chapter ID {purchase.chapterId}</p>
                    </div>
                    <div>
                      <p className="font-semibold"><SeashellAmount amount={purchase.amountCharged} /></p>
                      <p className="mt-1 inline-flex rounded-full border border-white/20 px-2.5 py-1 text-xs text-white/75">{purchase.status}</p>
                      <time className="mt-2 block text-xs text-white/55" dateTime={purchase.createdAt}>{dateLabel(purchase.createdAt)}</time>
                    </div>
                    <div className="space-y-2 text-xs text-white/65">
                      <p>Wallet ledger: {purchase.walletLedgerEntry
                        ? <>
                          #{purchase.walletLedgerEntry.id} · {purchase.walletLedgerEntry.transactionType.replaceAll("_", " ")} · {purchase.walletLedgerEntry.amount > 0 ? "+" : purchase.walletLedgerEntry.amount < 0 ? "−" : ""}
                          <SeashellAmount amount={Math.abs(purchase.walletLedgerEntry.amount)} />
                        </>
                        : `#${purchase.walletLedgerEntryId} · record unavailable`}</p>
                      <p>Entitlement: {purchase.entitlement
                        ? `#${purchase.entitlement.id}`
                        : "No linked entitlement record found"}</p>
                    </div>
                  </li>
                ))}
              </ol>
              <footer className="flex flex-wrap items-center justify-between gap-3 border-t border-white/10 px-5 py-4 text-sm text-white/65">
                <span>{data.totalElements} {data.totalElements === 1 ? "purchase" : "purchases"}</span>
                {data.totalPages > 1 && <nav aria-label="Purchase pages" className="flex items-center gap-3">
                  <button type="button" disabled={loading || page === 0} onClick={() => changePage(page - 1)} className="rounded-full border border-white/20 px-3 py-1.5 disabled:opacity-40">Previous</button>
                  <span>Page {data.page + 1} of {data.totalPages}</span>
                  <button type="button" disabled={loading || page + 1 >= data.totalPages} onClick={() => changePage(page + 1)} className="rounded-full border border-white/20 px-3 py-1.5 disabled:opacity-40">Next</button>
                </nav>}
              </footer>
            </>
          )}
        </section>
      </div>
    </main>
  );
}

export default function AdminPurchasesPage() {
  return <AuthGate mode="admin"><PurchasesHistory /></AuthGate>;
}
