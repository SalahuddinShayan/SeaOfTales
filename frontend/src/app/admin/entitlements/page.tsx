"use client";

import { useEffect, useState } from "react";
import AuthGate from "@/components/auth/AuthGate";
import { listAdminEntitlements, type AdminEntitlement, type AdminEntitlementPage } from "@/components/admin/entitlements-api";
import { SeashellAmount } from "@/components/content/EarlyAccessIndicators";

const PAGE_SIZE = 20;

function dateLabel(value: string | null | undefined) {
  if (!value) return "Unavailable";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Unavailable" : new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(date);
}

function basisLabel(basis: string) {
  if (basis === "COMPLETED_PURCHASE_MATCH") return "Completed purchase matches";
  if (basis === "PURCHASE_MISSING") return "Purchase record missing";
  if (basis === "PURCHASE_NOT_MATCHED") return "Purchase does not match";
  return "Relationship unavailable";
}

function EntitlementCard({ item }: { item: AdminEntitlement }) {
  const chapterTitle = item.chapter?.currentTitle ?? item.purchase?.chapterTitle;

  return (
    <li className="space-y-4 p-5 sm:p-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="min-w-0">
          <p className="text-xs uppercase tracking-wide text-white/55">Entitlement #{item.id}</p>
          <p className="mt-1 break-words font-medium">{item.buyer.username ?? `User #${item.buyer.id}`}</p>
          <p className="text-xs text-white/50">Buyer ID {item.buyer.id}</p>
          <time className="mt-2 block text-xs text-white/55" dateTime={item.grantedAt}>Granted {dateLabel(item.grantedAt)}</time>
        </div>
        <div className="min-w-0">
          <p className="text-xs uppercase tracking-wide text-white/55">Novel and chapter</p>
          <p className="mt-1 break-words font-medium">{item.novel?.title ?? `Novel #${item.novelId ?? "unavailable"}`}</p>
          <p className="text-sm text-white/70">{item.chapter
            ? `Chapter ${item.chapter.chapterNumber}${chapterTitle ? ` · ${chapterTitle}` : ""}`
            : `Chapter #${item.chapterId} · details unavailable`}</p>
          <p className="text-xs text-white/50">Novel ID {item.novelId ?? "unavailable"} · Chapter ID {item.chapterId}</p>
          {item.chapter && <p className="mt-1 text-xs text-white/50">Current edition #{item.chapter.currentEditionId ?? "unavailable"} · v{item.chapter.currentEditionVersion ?? "unavailable"}</p>}
        </div>
        <div className="min-w-0">
          <p className="text-xs uppercase tracking-wide text-white/55">Purchase #{item.purchaseId}</p>
          {item.purchase ? <>
            <p className="mt-1 font-medium">{item.purchase.status} · <SeashellAmount amount={item.purchase.amountCharged} /></p>
            <p className="text-xs text-white/55">Purchase edition #{item.purchase.editionId} · v{item.purchase.editionVersion}</p>
            <p className="text-xs text-white/55">{dateLabel(item.purchase.createdAt)}</p>
            {!item.purchase.matchesEntitlement && <p className="mt-1 text-xs text-amber-100">Purchase does not match this entitlement’s buyer, chapter, and completed status.</p>}
          </> : <p className="mt-1 text-sm text-amber-100">Purchase record unavailable</p>}
        </div>
        <div>
          <p className="text-xs uppercase tracking-wide text-white/55">Recorded prices</p>
          <p className="mt-1 text-sm text-white/80">Original <SeashellAmount amount={item.originalPrice} /> · Reconciled <SeashellAmount amount={item.reconciledPrice} /></p>
          <p className="text-xs text-white/55">Cumulative price: <SeashellAmount amount={item.cumulativePriceCredits} /></p>
          <p className="text-xs text-white/55">Reconciled edition #{item.reconciledEditionId} · v{item.reconciledEditionVersion}</p>
        </div>
      </div>
      <div className="rounded-xl border border-white/10 bg-white/[0.03] p-4">
        <p className="text-xs font-semibold uppercase tracking-wide text-white/55">Recorded access basis</p>
        <p className="mt-1 text-sm font-medium text-white/85">{basisLabel(item.accessExplanation.basis)}</p>
        <p className="mt-1 text-sm leading-6 text-white/65">{item.accessExplanation.message}</p>
      </div>
    </li>
  );
}

function EntitlementsHistory() {
  const [page, setPage] = useState(0);
  const [data, setData] = useState<AdminEntitlementPage | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    listAdminEntitlements(page, PAGE_SIZE, controller.signal)
      .then((result) => { setData(result); setError(""); })
      .catch((reason: unknown) => {
        if (!controller.signal.aborted) {
          setError(reason instanceof Error ? reason.message : "Entitlements could not be loaded.");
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
          <h1 className="mt-3 text-3xl font-semibold tracking-tight sm:text-4xl">Chapter entitlements</h1>
          <p className="mt-3 max-w-3xl text-sm leading-6 text-white/70">Inspect stored chapter access records and their linked purchases. This view explains persisted relationships; it does not guarantee current readability. Reader access still follows the existing policy: released chapters are public without an entitlement, Early Access requires a valid matching purchase entitlement, and temporary unavailability blocks access. The current edition must also be complete.</p>
        </header>

        <section className="mt-6 overflow-hidden rounded-2xl border border-white/15 bg-black/20" aria-label="Chapter entitlement history">
          {loading && <p className="p-6 text-sm text-white/70" role="status">Loading entitlements…</p>}
          {!loading && error && <div className="p-6" role="alert"><p className="text-sm text-red-100">{error}</p><button type="button" onClick={() => { setLoading(true); setError(""); setRetry((value) => value + 1); }} className="mt-3 text-sm underline">Try again</button></div>}
          {!loading && !error && data?.content.length === 0 && <p className="p-6 text-sm text-white/70">No chapter entitlements have been recorded.</p>}
          {!loading && !error && data && data.content.length > 0 && <>
            <ol className="divide-y divide-white/10">
              {data.content.map((item) => <EntitlementCard key={item.id} item={item} />)}
            </ol>
            <footer className="flex flex-wrap items-center justify-between gap-3 border-t border-white/10 px-5 py-4 text-sm text-white/65">
              <span>{data.totalElements} {data.totalElements === 1 ? "entitlement" : "entitlements"}</span>
              {data.totalPages > 1 && <nav aria-label="Entitlement pages" className="flex items-center gap-3">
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

export default function AdminEntitlementsPage() {
  return <AuthGate mode="admin"><EntitlementsHistory /></AuthGate>;
}
