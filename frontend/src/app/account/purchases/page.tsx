"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import AuthGate from "@/components/auth/AuthGate";
import SiteFooter from "@/components/site/SiteFooter";
import SiteNavbar from "@/components/site/SiteNavbar";
import { SeashellAmount } from "@/components/content/EarlyAccessIndicators";
import { useAuth } from "@/components/auth/AuthProvider";

type Purchase = {
  id: number;
  novelId: number;
  novelTitle: string;
  chapterId: number;
  chapterNumber: string;
  chapterTitle: string;
  purchasedAt: string;
  amountPaid: number;
  currencyId: string;
  status: string;
  readable: boolean;
};
type PurchasePageData = { content: Purchase[]; page: number; size: number; totalElements: number; totalPages: number };
const PAGE_SIZE = 20;

function formatDate(value: string) {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Unknown date" : new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(date);
}

function PurchaseHistory() {
  const { user } = useAuth();
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PurchasePageData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    let active = true;
    fetch(`/api/chapters/purchases/me?page=${page}&size=${PAGE_SIZE}`, {
      credentials: "same-origin",
      cache: "no-store",
      signal: controller.signal,
    }).then(async (response) => {
      const body = await response.json().catch(() => null);
      if (!response.ok) throw new Error(body?.message ?? "Purchase history could not be loaded.");
      if (active) { setData(body as PurchasePageData); setError(""); }
    }).catch((reason: unknown) => {
      if (active && !(reason instanceof Error && reason.name === "AbortError")) {
        setError(reason instanceof Error ? reason.message : "Purchase history could not be loaded.");
      }
    }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; controller.abort(); };
  }, [page, retry]);
  const isLoading = loading || (data !== null && data.page !== page && !error);

  return (
    <div className="min-h-screen"><SiteNavbar /><main className="account-history-page">
      <header className="account-history-heading"><p className="home-eyebrow">Your account</p><h1>Chapter purchase history</h1><p>Your completed chapter purchases and their current reading availability.</p>
        <nav aria-label="Account history navigation"><Link href={`/profiles/${encodeURIComponent(user?.username ?? "")}`}>Profile</Link><Link href="/account/wallet">Wallet history</Link></nav>
      </header>
      {error && <div className="account-history-error" role="alert"><p>{error}</p><button type="button" onClick={() => { setLoading(true); setError(""); setRetry((value) => value + 1); }}>Try again</button></div>}
      <section className="account-history-list" aria-label="Chapter purchases">
        {isLoading && <p className="account-history-state" role="status">Loading purchases…</p>}
        {!loading && !error && data?.content.length === 0 && <p className="account-history-state">You have not purchased any chapters yet.</p>}
        {data?.content.map((purchase) => (
          <article className="account-history-purchase" key={purchase.id}>
            <div className="account-history-purchase__details">
              <Link className="account-history-purchase__novel" href={`/novels/${purchase.novelId}`}>{purchase.novelTitle}</Link>
              <h2>Chapter {purchase.chapterNumber}: {purchase.chapterTitle}</h2>
              <p><time dateTime={purchase.purchasedAt}>{formatDate(purchase.purchasedAt)}</time><span>{purchase.status}</span></p>
            </div>
            <div className="account-history-purchase__aside">
              <SeashellAmount amount={purchase.amountPaid} />
              {purchase.readable
                ? <Link href={`/novels/${purchase.novelId}/chapters/${purchase.chapterId}`}>Read chapter</Link>
                : <span className="account-history-purchase__unavailable">Currently unavailable</span>}
            </div>
          </article>
        ))}
        {data && data.totalPages > 1 && <nav className="account-history-pagination" aria-label="Purchase history pages">
          <button type="button" disabled={isLoading || page === 0} onClick={() => setPage((value) => value - 1)}>Previous</button>
          <span>Page {page + 1} of {data.totalPages}</span>
          <button type="button" disabled={isLoading || page + 1 >= data.totalPages} onClick={() => setPage((value) => value + 1)}>Next</button>
        </nav>}
      </section>
    </main><SiteFooter /></div>
  );
}

export default function ChapterPurchaseHistoryPage() {
  return <AuthGate mode="authenticated"><PurchaseHistory /></AuthGate>;
}
