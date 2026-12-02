"use client";
import { apiFetch as fetch } from "@/lib/api-fetch.mjs";

import Link from "next/link";
import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { useRouter } from "next/navigation";
import SiteFooter from "@/components/site/SiteFooter";
import SiteNavbar from "@/components/site/SiteNavbar";
import ReactionSection from "@/components/reactions/ReactionSection";
import CommentSection from "@/components/comments/CommentSection";
import { useAuth } from "@/components/auth/AuthProvider";
import { EarlyAccessLock, SeashellAmount } from "@/components/content/EarlyAccessIndicators";
import { safeReturnDestination } from "@/lib/safe-return-destination";
import { chapterSupportHref, isGiftEligibleChapter } from "@/lib/author-gift-session";

type ReaderData = {
  novel: { id: number; title: string };
  chapter: { id: number; novelId: number; chapterNumber: string; title: string; content: string; updatedAt: string };
  navigation: { previousChapterId: number | null; nextChapterId: number | null };
};
type AccessResolution = { outcome: string; metadata: { novelId?: number; novelTitle?: string; chapterId?: number; chapterNumber?: string; chapterTitle?: string; reason?: string }; price: number | null; walletBalance: number | null; reader: ReaderData | null };
type PublicNovelListing = { chapters?: Array<{ id: number; accessState: string }> };

const TEXT_SIZES = [90, 100, 115] as const;

function displayTitle(value: string) {
  return value.replace(/<[^>]*>/g, "").trim();
}

function ReaderControls({ data, textSize, setTextSize }: Readonly<{ data: ReaderData; textSize: number; setTextSize: (size: number) => void }>) {
  const { novelId } = useParams<{ novelId: string }>();
  const { previousChapterId, nextChapterId } = data.navigation;
  return (
    <div className="reader-controls" aria-label="Reader controls">
      <div className="reader-size-controls" aria-label="Text size">
        <button type="button" onClick={() => setTextSize(TEXT_SIZES[Math.max(0, TEXT_SIZES.indexOf(textSize as typeof TEXT_SIZES[number]) - 1)])} disabled={textSize === TEXT_SIZES[0]} aria-label="Decrease text size">A−</button>
        <button type="button" onClick={() => setTextSize(100)} disabled={textSize === 100}>Default</button>
        <button type="button" onClick={() => setTextSize(TEXT_SIZES[Math.min(TEXT_SIZES.length - 1, TEXT_SIZES.indexOf(textSize as typeof TEXT_SIZES[number]) + 1)])} disabled={textSize === TEXT_SIZES[TEXT_SIZES.length - 1]} aria-label="Increase text size">A+</button>
      </div>
      <nav className="reader-navigation" aria-label="Chapter navigation">
        {previousChapterId ? <Link href={`/novels/${novelId}/chapters/${previousChapterId}`}>← Previous</Link> : <span className="reader-navigation__disabled">← Previous</span>}
        <Link href={`/novels/${novelId}`}>Novel</Link>
        {nextChapterId ? <Link href={`/novels/${novelId}/chapters/${nextChapterId}`}>Next →</Link> : <span className="reader-navigation__disabled">Next →</span>}
      </nav>
    </div>
  );
}

export default function ChapterReaderPage() {
  const { novelId, chapterId } = useParams<{ novelId: string; chapterId: string }>();
  const router = useRouter();
  const [data, setData] = useState<ReaderData | null>(null);
  const [notFound, setNotFound] = useState(false);
  const [error, setError] = useState(false);
  const [textSize, setTextSize] = useState(100);
  const [access, setAccess] = useState<AccessResolution | null>(null);
  const [purchaseBusy, setPurchaseBusy] = useState(false);
  const [purchaseError, setPurchaseError] = useState("");
  const [purchaseSuccess, setPurchaseSuccess] = useState(false);
  const [chapterGiftAccessState, setChapterGiftAccessState] = useState<string | null>(null);
  const { refreshAuth } = useAuth();

  useEffect(() => {
    const controller = new AbortController();
    fetch(`/api/novels/${novelId}/chapters/${chapterId}/access`, { cache: "no-store", credentials: "same-origin", signal: controller.signal })
      .then((response) => {
        if (response.status === 404) {
          setNotFound(true);
          throw new Error("Chapter not found.");
        }
        if (!response.ok) throw new Error("Chapter could not be loaded.");
        return response.json() as Promise<AccessResolution>;
      })
      .then((result) => { setAccess(result); if (result.outcome === "READABLE") setData(result.reader); })
      .catch((reason: unknown) => {
        if (reason instanceof Error && reason.name === "AbortError") return;
        if (!(reason instanceof Error && reason.message === "Chapter not found.")) setError(true);
      });
    return () => controller.abort();
  }, [novelId, chapterId]);

  useEffect(() => {
    const controller = new AbortController();
    fetch(`/api/novels/${novelId}/public`, { cache: "no-store", signal: controller.signal })
      .then((response) => {
        if (!response.ok) throw new Error("Novel listing unavailable.");
        return response.json() as Promise<PublicNovelListing>;
      })
      .then((listing) => {
        const chapter = listing.chapters?.find((item) => item.id === Number(chapterId));
        setChapterGiftAccessState(chapter?.accessState ?? null);
      })
      .catch((reason: unknown) => {
        if (!(reason instanceof Error && reason.name === "AbortError")) setChapterGiftAccessState(null);
      });
    return () => controller.abort();
  }, [novelId, chapterId]);

  useEffect(() => {
    if (access?.outcome !== "AUTHENTICATION_REQUIRED") return;
    const intended = safeReturnDestination(
      `${window.location.pathname}${window.location.search}${window.location.hash}`,
    );
    router.replace(`/login?returnTo=${encodeURIComponent(intended)}`);
  }, [access, router]);

  async function purchaseChapter() {
    setPurchaseBusy(true); setPurchaseError("");
    setPurchaseSuccess(false);
    try {
      const response = await fetch(`/api/chapters/${chapterId}/purchase`, {
        method: "POST", credentials: "same-origin",
        headers: { "Idempotency-Key": crypto.randomUUID() },
      });
      if (!response.ok) {
        const body = await response.json().catch(() => null);
        setPurchaseError(body?.message ?? "Purchase could not be completed. Refresh the page and try again.");
        if (response.status === 401) await refreshAuth();
        const refresh = await fetch(`/api/novels/${novelId}/chapters/${chapterId}/access`, { cache: "no-store", credentials: "same-origin" });
        if (refresh.ok) { const result = await refresh.json() as AccessResolution; setAccess(result); if (result.reader) setData(result.reader); }
        return;
      }
      const refresh = await fetch(`/api/novels/${novelId}/chapters/${chapterId}/access`, { cache: "no-store", credentials: "same-origin" });
      if (!refresh.ok) throw new Error("Purchase succeeded, but chapter access could not be refreshed.");
      const result = await refresh.json() as AccessResolution; setAccess(result);
      if (result.reader) setData(result.reader);
      else throw new Error("Purchase completed, but chapter access could not be confirmed. Refresh the page to check access.");
      setPurchaseSuccess(true);
    } catch (cause) { setPurchaseError(cause instanceof Error ? cause.message : "Purchase could not be completed."); }
    finally { setPurchaseBusy(false); }
  }

  return (
    <div className="min-h-screen">
      <SiteNavbar />
      <main className="reader-page">
        {!data && !notFound && !error && !access && <p className="novels-feedback" role="status">Opening the chapter…</p>}
        {(notFound || error) && <section className="novel-page__state" role="alert"><h1>{notFound ? "Chapter not found" : "Chapter could not be loaded"}</h1><p>{notFound ? "This chapter is not currently available to read." : "Please try again later."}</p><Link href={`/novels/${novelId}`}>Return to novel</Link></section>}
        {data && (
          <>
            <section className="reader-content-section" aria-label="Chapter content">
              <header className="reader-heading">
                <nav className="reader-breadcrumb" aria-label="Breadcrumb"><Link href="/">Sea of Tales</Link><span>/</span><Link href={`/novels/${novelId}`}>{displayTitle(data.novel.title)}</Link><span>/</span><span>Chapter {data.chapter.chapterNumber}</span></nav>
                <p className="home-eyebrow">Now reading</p>
                <h1>{displayTitle(data.novel.title)} — Chapter {data.chapter.chapterNumber}</h1>
                <h2>{displayTitle(data.chapter.title)}</h2>
                {isGiftEligibleChapter(chapterGiftAccessState) && <Link className="novel-secondary-link" href={chapterSupportHref(data.chapter.novelId, data.chapter.id)}>
                  Support Author
                </Link>}
              </header>
              <ReaderControls data={data} textSize={textSize} setTextSize={setTextSize} />
              <article className="reader-content" style={{ fontSize: `${textSize}%` }} dangerouslySetInnerHTML={{ __html: data.chapter.content }} />
              <ReaderControls data={data} textSize={textSize} setTextSize={setTextSize} />
            </section>
            <ReactionSection targetType="chapter" targetId={data.chapter.id} />
            <CommentSection key={`chapter:${data.chapter.id}`} targetType="chapter" targetId={data.chapter.id} />
          </>
        )}
        {!data && access && access.outcome !== "READABLE" && access.outcome !== "NOT_FOUND"
          && access.outcome !== "AUTHENTICATION_REQUIRED" && (
          <section className="chapter-access-page" aria-live="polite">
            {access.outcome === "PURCHASE_REQUIRED" ? (
              <article className="chapter-purchase-card">
                <Link className="reader-breadcrumb__back" href={`/novels/${novelId}`}>← Back to {access.metadata.novelTitle ?? "novel"}</Link>
                <p className="home-eyebrow"><EarlyAccessLock /> Early Access</p>
                <h1>{access.metadata.novelTitle ?? "Novel"}</h1>
                <h2>Chapter {access.metadata.chapterNumber}: {access.metadata.chapterTitle}</h2>
                <p className="chapter-purchase-card__intro">Read this chapter now with permanent Early Access.</p>
                <div className="chapter-purchase-card__amounts">
                  <div><span>Chapter price</span><SeashellAmount amount={access.price ?? 0} /></div>
                  <div><span>Your balance</span><SeashellAmount amount={access.walletBalance ?? 0} /></div>
                </div>
                {Number(access.walletBalance ?? 0) >= Number(access.price ?? 0) ? (
                  <button className="read-novel-link chapter-purchase-card__purchase" type="button"
                    disabled={purchaseBusy} onClick={purchaseChapter}>
                    {purchaseBusy ? "Purchasing…" : "Purchase chapter"}
                  </button>
                ) : (
                  <p className="chapter-purchase-card__notice" role="status">
                    Your available balance is {Number(access.price ?? 0) - Number(access.walletBalance ?? 0)} Seashells short of this chapter&apos;s price. Seashell funding is not available yet.
                  </p>
                )}
                {purchaseSuccess && <p role="status">Purchase complete. Opening chapter…</p>}
                {purchaseError && <p className="auth-card__error" role="alert">{purchaseError}</p>}
                <Link className="novel-secondary-link" href={`/novels/${novelId}`}>Cancel and return to novel</Link>
              </article>
            ) : (
              <section className="novel-page__state" role="status">
                <h1>{access.outcome === "TEMPORARILY_UNAVAILABLE" ? "Chapter temporarily unavailable" : "Chapter access unavailable"}</h1>
                {access.outcome === "PRICE_RECONCILIATION_PENDING" && <p>Chapter pricing is being updated. Please refresh shortly.</p>}
                {access.outcome === "PRICE_RECONCILIATION_FAILED" && <p>Pricing reconciliation needs attention. Please try again later.</p>}
                {access.outcome === "TEMPORARILY_UNAVAILABLE" && <p>{access.metadata.reason ?? "This chapter is temporarily unavailable."}</p>}
                {access.outcome === "UNSUPPORTED_ACCESS_MODE" && <p>This chapter’s access option is not available yet.</p>}
                <Link href={`/novels/${novelId}`}>Return to novel</Link>
              </section>
            )}
          </section>
        )}
      </main>
      <SiteFooter />
    </div>
  );
}
