"use client";
import { apiFetch as fetch } from "@/lib/api-fetch.mjs";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Suspense, useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState } from "react";
import { useAuth } from "@/components/auth/AuthProvider";
import SiteFooter from "@/components/site/SiteFooter";
import SiteNavbar from "@/components/site/SiteNavbar";
import { SeashellAmount } from "@/components/content/EarlyAccessIndicators";
import { safeReturnDestination } from "@/lib/safe-return-destination";
import {
  isStoredGiftAttempt,
  isStoredGiftReceipt,
  isPreviewForCurrentSource,
  isPreviewResponseCurrent,
  isGiftSubmissionReady,
  sendGiftOnlyIfPersisted,
  readSessionEntry,
  pendingGiftStorageKey,
  removeSessionValue,
  receiptMatchesSource,
  sameSourceIdentity,
  sourceIdentityForRequest,
  successfulGiftStorageKey,
  writeSessionValue,
  type AuthorGiftRequest,
  type StoredGiftAttempt,
  type StoredGiftReceipt,
} from "@/lib/author-gift-session";

type SourceType = "AUTHOR_PROFILE" | "NOVEL" | "CHAPTER";
type GiftSource = {
  sourceType: SourceType;
  novelId?: number;
  novelTitle?: string;
  chapterId?: number;
  chapterNumber?: string;
  chapterTitle?: string;
};
type GiftRequest = AuthorGiftRequest;
type GiftPreview = {
  authorUsername: string;
  source: GiftSource;
  pearlPrice: number;
  pearlQuantity: number;
  totalSeashellCost: number;
  walletBalance: number;
};
type GiftReceipt = {
  giftId: number;
  authorUsername: string;
  source: GiftSource;
  pearlQuantity: number;
  totalSeashellsSpent: number;
  walletBalance: number;
  createdAt: string;
};
type WalletView = { balance: number };
type RouteSource = Omit<GiftRequest, "pearlQuantity">
  & Pick<GiftSource, "novelTitle" | "chapterNumber" | "chapterTitle">;

const MAX_SAFE_COST = Number.MAX_SAFE_INTEGER;

function positiveId(value: string | null): number | null {
  if (!value || !/^[1-9]\d*$/.test(value)) return null;
  const parsed = Number(value);
  return Number.isSafeInteger(parsed) ? parsed : null;
}

function routeSource(search: string): RouteSource | null {
  const params = new URLSearchParams(search);
  const sourceType = params.get("sourceType");
  const allowedKeys = sourceType === "AUTHOR_PROFILE"
    ? ["sourceType", "authorUsername"]
    : sourceType === "NOVEL"
      ? ["sourceType", "novelId"]
      : sourceType === "CHAPTER"
        ? ["sourceType", "novelId", "chapterId"]
        : [];
  if (allowedKeys.length === 0 || [...params.keys()].some((key) => !allowedKeys.includes(key))
    || params.getAll("sourceType").length !== 1) return null;
  if (sourceType === "AUTHOR_PROFILE") {
    const authorUsername = params.get("authorUsername");
    if (params.getAll("authorUsername").length !== 1
      || !authorUsername || authorUsername.trim().length === 0 || authorUsername.length > 50
      || params.has("novelId") || params.has("chapterId")) return null;
    return { sourceType, authorUsername };
  }
  if (sourceType === "NOVEL") {
    const novelId = positiveId(params.get("novelId"));
    if (params.getAll("novelId").length !== 1 || !novelId
      || params.has("authorUsername") || params.has("chapterId")) return null;
    return { sourceType, novelId };
  }
  if (sourceType === "CHAPTER") {
    const chapterId = positiveId(params.get("chapterId"));
    const novelId = positiveId(params.get("novelId"));
    if (params.getAll("chapterId").length !== 1 || params.getAll("novelId").length !== 1
      || !chapterId || !novelId || params.has("authorUsername")) return null;
    return { sourceType, novelId, chapterId };
  }
  return null;
}

function requestFor(source: RouteSource, pearlQuantity: number): GiftRequest {
  return { ...source, pearlQuantity };
}

function apiErrorMessage(code: string | undefined, status: number): string {
  if (status === 401) return "Your session has expired. Please log in to continue.";
  switch (code) {
    case "insufficient_balance": return "Your Seashell balance is too low for this gift.";
    case "self_gifting_not_allowed": return "You cannot support your own author account.";
    case "chapter_not_released":
    case "chapter_unavailable": return "This chapter is not currently eligible for gift attribution.";
    case "author_not_found":
    case "invalid_author_relationship":
    case "novel_not_found":
    case "chapter_not_found":
    case "source_mismatch": return "This author or story is no longer available for this gift.";
    case "idempotency_conflict": return "This gift attempt could not be repeated. Please review it and try again.";
    default: return "We could not complete this request. Please try again.";
  }
}

function sourceDescription(source: GiftSource | RouteSource): string {
  if (source.sourceType === "AUTHOR_PROFILE") return "General author support";
  if (source.sourceType === "NOVEL") return `Novel support${source.novelTitle ? ` · ${source.novelTitle}` : ""}`;
  const chapterLabel = source.chapterNumber ? `Chapter ${source.chapterNumber}` : "Chapter support";
  const title = source.chapterTitle ? `: ${source.chapterTitle}` : "";
  const novelTitle = source.novelTitle ? ` · ${source.novelTitle}` : "";
  return `${chapterLabel}${title}${novelTitle}`;
}

function validPreview(value: unknown, request: GiftRequest): value is GiftPreview {
  if (typeof value !== "object" || value === null) return false;
  const result = value as Partial<GiftPreview>;
  return typeof result.authorUsername === "string" && result.authorUsername.length > 0
    && typeof result.source === "object" && result.source !== null
    && receiptMatchesSource(result.source, sourceIdentityForRequest(request), result.authorUsername)
    && Number.isSafeInteger(result.pearlPrice) && Number(result.pearlPrice) === 100
    && Number.isSafeInteger(result.pearlQuantity) && result.pearlQuantity === request.pearlQuantity
    && Number.isSafeInteger(result.totalSeashellCost)
    && result.totalSeashellCost === request.pearlQuantity * Number(result.pearlPrice)
    && Number.isSafeInteger(result.walletBalance) && Number(result.walletBalance) >= 0;
}

function validReceipt(value: unknown, request: GiftRequest): value is GiftReceipt {
  if (typeof value !== "object" || value === null) return false;
  const result = value as Partial<GiftReceipt>;
  const sourceIdentity = sourceIdentityForRequest(request);
  return Number.isSafeInteger(result.giftId) && Number(result.giftId) > 0
    && typeof result.authorUsername === "string" && result.authorUsername.trim().length > 0
    && typeof result.source === "object" && result.source !== null
    && receiptMatchesSource(result.source, sourceIdentity, result.authorUsername)
    && Number.isSafeInteger(result.pearlQuantity) && result.pearlQuantity === request.pearlQuantity
    && Number.isSafeInteger(result.totalSeashellsSpent)
    && result.totalSeashellsSpent === request.pearlQuantity * 100
    && Number.isSafeInteger(result.walletBalance) && Number(result.walletBalance) >= 0
    && typeof result.createdAt === "string" && Number.isFinite(Date.parse(result.createdAt));
}

function SupportAuthorForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const { status, user, refreshAuth } = useAuth();
  const [quantity, setQuantity] = useState("1");
  const [preview, setPreview] = useState<GiftPreview | null>(null);
  const [previewIdentity, setPreviewIdentity] = useState<ReturnType<typeof sourceIdentityForRequest> | null>(null);
  const [previewLoading, setPreviewLoading] = useState(true);
  const [previewError, setPreviewError] = useState("");
  const [previewAttempt, setPreviewAttempt] = useState(0);
  const [reviewing, setReviewing] = useState(false);
  const [reviewIdentity, setReviewIdentity] = useState<ReturnType<typeof sourceIdentityForRequest> | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState("");
  const [receipt, setReceipt] = useState<GiftReceipt | null>(null);
  const [receiptSourceIdentity, setReceiptSourceIdentity] = useState<ReturnType<typeof sourceIdentityForRequest> | null>(null);
  const [pendingAttempt, setPendingAttempt] = useState<StoredGiftAttempt | null>(null);
  const [pendingStorageCorrupt, setPendingStorageCorrupt] = useState(false);
  const pendingStorageCorruptRef = useRef(false);
  const [storedReceiptCorrupt, setStoredReceiptCorrupt] = useState(false);
  const [attemptsLoaded, setAttemptsLoaded] = useState(false);
  const [sessionStorageAvailable, setSessionStorageAvailable] = useState(true);
  const [walletRefreshError, setWalletRefreshError] = useState(false);
  const [walletRefreshing, setWalletRefreshing] = useState(false);
  const [refreshedBalance, setRefreshedBalance] = useState<number | null>(null);
  const pendingAttemptRef = useRef<StoredGiftAttempt | null>(null);
  const submissionInFlightRef = useRef(false);
  const previewRequestIdRef = useRef(0);
  const search = searchParams.toString();
  const source = useMemo(() => routeSource(search), [search]);
  const currentSourceIdentity = useMemo(() => source ? sourceIdentityForRequest(source) : null, [source]);
  const currentSourceKey = currentSourceIdentity ? JSON.stringify(currentSourceIdentity) : "";
  const currentSourceIdentityRef = useRef(currentSourceIdentity);
  const previousSourceKeyRef = useRef(currentSourceKey);
  const receiptForCurrentSource = Boolean(receipt && receiptSourceIdentity && currentSourceIdentity
    && sameSourceIdentity(receiptSourceIdentity, currentSourceIdentity));

  const redirectToLogin = useCallback(() => {
    const intended = safeReturnDestination(`${window.location.pathname}${window.location.search}`);
    router.replace(`/login?returnTo=${encodeURIComponent(intended)}`);
  }, [router]);

  useEffect(() => {
    if (status === "unauthenticated") redirectToLogin();
  }, [redirectToLogin, status]);

  useLayoutEffect(() => {
    currentSourceIdentityRef.current = currentSourceIdentity;
    if (previousSourceKeyRef.current === currentSourceKey) return;
    previousSourceKeyRef.current = currentSourceKey;
    previewRequestIdRef.current += 1;
    setPreview(null);
    setPreviewIdentity(null);
    setReviewing(false);
    setReviewIdentity(null);
    setPreviewError("");
    setSubmitError("");
    setPreviewLoading(Boolean(source));
    setQuantity("1");
  }, [currentSourceIdentity, currentSourceKey, source]);

  useEffect(() => {
    if (status !== "authenticated" || !user?.username) return;
    let active = true;
    const currentSource = source ? sourceIdentityForRequest(source) : null;
    let pendingEntry: ReturnType<typeof readSessionEntry> = { status: "unavailable" };
    let receiptEntry: ReturnType<typeof readSessionEntry> = { status: "missing" };
    try {
      const storage = window.sessionStorage;
      pendingEntry = readSessionEntry(storage, pendingGiftStorageKey(user.username));
      if (currentSource) receiptEntry = readSessionEntry(storage, successfulGiftStorageKey(user.username, currentSource));
    } catch { /* The in-memory fallback remains available for this page session. */ }
    let pending: StoredGiftAttempt | null = null;
    let pendingCorrupt = pendingEntry.status === "malformed";
    if (pendingEntry.status === "value") {
      if (isStoredGiftAttempt(pendingEntry.value, user.username)) pending = pendingEntry.value;
      else pendingCorrupt = true;
    }
    const receiptInvalid = receiptEntry.status === "malformed"
      || (receiptEntry.status === "value"
        && (!currentSource || !isStoredGiftReceipt(receiptEntry.value, user.username, currentSource)));
    const restoredReceipt = receiptEntry.status === "value" && currentSource
      && isStoredGiftReceipt(receiptEntry.value, user.username, currentSource)
      ? receiptEntry.value.receipt : null;
    queueMicrotask(() => {
      if (!active) return;
      if (pendingEntry.status === "unavailable" || receiptEntry.status === "unavailable") setSessionStorageAvailable(false);
      if (pendingCorrupt) {
        pendingStorageCorruptRef.current = true;
        setPendingStorageCorrupt(true);
      }
      if (receiptInvalid) setStoredReceiptCorrupt(true);
      if (pending) {
        pendingAttemptRef.current = pending;
        setPendingAttempt(pending);
        setQuantity(String(pending.request.pearlQuantity));
      } else if (restoredReceipt) {
        setReceipt(restoredReceipt);
        setReceiptSourceIdentity(currentSource);
        setRefreshedBalance(restoredReceipt.walletBalance);
        fetch("/api/wallet", { credentials: "same-origin", cache: "no-store" })
          .then(async (response) => {
            if (!response.ok) throw new Error();
            const wallet = await response.json() as WalletView;
            if (!Number.isSafeInteger(wallet.balance) || wallet.balance < 0) throw new Error();
            if (active) setRefreshedBalance(wallet.balance);
          })
          .catch(() => { if (active) setWalletRefreshError(true); });
      } else {
        setReceipt(null);
        setReceiptSourceIdentity(null);
      }
      setStoredReceiptCorrupt(receiptInvalid);
      setAttemptsLoaded(true);
    });
    return () => { active = false; };
  }, [source, status, user?.username]);

  const selectedQuantity = /^\d+$/.test(quantity) ? Number(quantity) : NaN;
  const currentQuantityRef = useRef(selectedQuantity);
  useLayoutEffect(() => {
    currentQuantityRef.current = selectedQuantity;
  }, [selectedQuantity]);
  const validQuantity = Number.isSafeInteger(selectedQuantity) && selectedQuantity > 0
    && selectedQuantity <= Math.floor(MAX_SAFE_COST / 100);
  const previewMatchesQuantity = preview !== null && previewIdentity !== null && currentSourceIdentity !== null
    && isPreviewForCurrentSource(previewIdentity, currentSourceIdentity, preview.pearlQuantity, selectedQuantity);
  const reviewingCurrentSource = reviewing && reviewIdentity !== null && currentSourceIdentity !== null
    && sameSourceIdentity(reviewIdentity, currentSourceIdentity) && previewMatchesQuantity;
  const calculatedCost = validQuantity
    ? selectedQuantity * (preview?.pearlPrice ?? 100)
    : null;
  const previewCost = previewMatchesQuantity ? preview.totalSeashellCost : calculatedCost;
  const hasSufficientBalance = previewMatchesQuantity && previewCost !== null
    && previewCost <= preview.walletBalance;

  useEffect(() => {
    if (status !== "authenticated" || !attemptsLoaded || pendingAttempt || pendingStorageCorrupt || storedReceiptCorrupt || receiptForCurrentSource || !source || !currentSourceIdentity || !validQuantity) return;

    const controller = new AbortController();
    let active = true;
    const request = requestFor(source, selectedQuantity);
    const requestIdentity = sourceIdentityForRequest(source);
    const requestQuantity = selectedQuantity;
    const requestId = ++previewRequestIdRef.current;
    fetch("/api/author-gifts/preview", {
      method: "POST",
      credentials: "same-origin",
      cache: "no-store",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(request),
      signal: controller.signal,
    }).then(async (response) => {
      if (!response.ok) {
        const body = await response.json().catch(() => null) as { code?: string } | null;
        if (response.status === 401) {
          await refreshAuth();
          if (active && isPreviewResponseCurrent(requestId, previewRequestIdRef.current,
            requestIdentity, currentSourceIdentityRef.current, requestQuantity, currentQuantityRef.current)) redirectToLogin();
        }
        throw new Error(apiErrorMessage(body?.code, response.status));
      }
      return response.json() as Promise<unknown>;
    }).then((result) => {
      if (active && isPreviewResponseCurrent(requestId, previewRequestIdRef.current,
        requestIdentity, currentSourceIdentityRef.current, requestQuantity, currentQuantityRef.current)) {
        if (!validPreview(result, request)) {
          setPreviewError("The gift preview could not be confirmed. Please try again.");
          setPreview(null);
          setPreviewIdentity(null);
        } else {
          setPreview(result);
          setPreviewIdentity(requestIdentity);
        }
      }
    }).catch((reason: unknown) => {
      if (active && isPreviewResponseCurrent(requestId, previewRequestIdRef.current,
        requestIdentity, currentSourceIdentityRef.current, requestQuantity, currentQuantityRef.current)
        && !(reason instanceof Error && reason.name === "AbortError")) {
        setPreviewError(reason instanceof Error
          ? reason.message
          : "The gift preview could not be loaded. Please try again.");
      }
    }).finally(() => {
      if (active && isPreviewResponseCurrent(requestId, previewRequestIdRef.current,
        requestIdentity, currentSourceIdentityRef.current, requestQuantity, currentQuantityRef.current)) setPreviewLoading(false);
    });

    return () => {
      active = false;
      controller.abort();
    };
  }, [attemptsLoaded, currentSourceIdentity, currentSourceKey, pendingAttempt, pendingStorageCorrupt, previewAttempt, receiptForCurrentSource, refreshAuth, redirectToLogin, source, status, storedReceiptCorrupt, selectedQuantity, validQuantity]);

  async function submitGift(retryAttempt: StoredGiftAttempt | null = null) {
    if (submissionInFlightRef.current || !sessionStorageAvailable || pendingStorageCorruptRef.current || storedReceiptCorrupt
      || (pendingAttemptRef.current && !retryAttempt)) return;
    if (!retryAttempt && (!source || !validQuantity || !user?.username
      || !isGiftSubmissionReady({
        source: currentSourceIdentityRef.current,
        previewSource: previewIdentity,
        previewQuantity: preview?.pearlQuantity ?? NaN,
        selectedQuantity: currentQuantityRef.current,
        previewConfirmed: preview !== null && !previewLoading && !previewError,
        sufficientBalance: hasSufficientBalance,
        storageAvailable: sessionStorageAvailable,
        storageCorrupt: pendingStorageCorruptRef.current || storedReceiptCorrupt,
      })
      || !sameSourceIdentity(sourceIdentityForRequest(source), currentSourceIdentity))) return;
    let storage: Storage;
    try { storage = window.sessionStorage; } catch {
      setSessionStorageAvailable(false);
      setSubmitError("Gift sending is unavailable because safe retry recovery cannot be guaranteed without session storage.");
      return;
    }
    const attempt: StoredGiftAttempt = retryAttempt ?? {
      username: user!.username,
      key: crypto.randomUUID(),
      request: requestFor(source!, selectedQuantity),
    };
    const storageKey = pendingGiftStorageKey(attempt.username);
    submissionInFlightRef.current = true;

    setSubmitting(true);
    setSubmitError("");
    try {
      const submission = await sendGiftOnlyIfPersisted(storage, storageKey, attempt,
        () => fetch("/api/author-gifts", {
          method: "POST",
          credentials: "same-origin",
          headers: {
            "Content-Type": "application/json",
            "Idempotency-Key": attempt.key,
          },
          body: JSON.stringify(attempt.request),
        }),
        () => {
          pendingAttemptRef.current = attempt;
          setPendingAttempt(attempt);
        });
      if (!submission.persisted) {
        setSessionStorageAvailable(false);
        setSubmitError("Gift sending is unavailable because the exact request and idempotency key could not be saved for safe retry recovery.");
        return;
      }
      const response = submission.result;
      if (!response.ok) {
        const body = await response.json().catch(() => null) as { code?: string } | null;
        const uncertain = response.status >= 500 || response.status === 408 || response.status === 429
          || body?.code === "idempotency_conflict";
        if (!uncertain) {
          pendingAttemptRef.current = null;
          setPendingAttempt(null);
          try { removeSessionValue(storage, storageKey); } catch { /* The server rejected this request. */ }
        }
        if (response.status === 401) {
          await refreshAuth();
          redirectToLogin();
        }
        setSubmitError(apiErrorMessage(body?.code, response.status));
        if (response.status === 409 && body?.code === "insufficient_balance") {
          setReviewing(false);
          setReviewIdentity(null);
          setPreview(null);
          setPreviewIdentity(null);
          setPreviewLoading(true);
          setPreviewAttempt((attempt) => attempt + 1);
        }
        return;
      }

      const result: unknown = await response.json();
      if (!validReceipt(result, attempt.request)) {
        throw new Error("The gift response could not be confirmed.");
      }
      setReceipt(result);
      const resultSourceIdentity = sourceIdentityForRequest({
        ...attempt.request,
        ...(attempt.request.sourceType === "CHAPTER" && attempt.request.novelId === undefined && result.source.novelId
          ? { novelId: result.source.novelId } : {}),
      });
      setReceiptSourceIdentity(resultSourceIdentity);
      setReviewing(false);
      const receiptRecord = {
        username: attempt.username,
        sourceIdentity: resultSourceIdentity,
        receipt: result,
      } satisfies StoredGiftReceipt;
      let receiptSaved = false;
      try { receiptSaved = writeSessionValue(storage, successfulGiftStorageKey(attempt.username, receiptRecord.sourceIdentity), receiptRecord); } catch { /* Keep the receipt in memory. */ }
      pendingAttemptRef.current = null;
      if (receiptSaved) {
        setPendingAttempt(null);
        try { removeSessionValue(storage, storageKey); } catch { /* The confirmed receipt remains in memory. */ }
      } else {
        setSessionStorageAvailable(false);
      }
      setRefreshedBalance(result.walletBalance);
      setWalletRefreshing(true);
      try {
        const walletResponse = await fetch("/api/wallet", {
          credentials: "same-origin",
          cache: "no-store",
        });
        if (!walletResponse.ok) throw new Error();
        const wallet = await walletResponse.json() as WalletView;
        if (!Number.isSafeInteger(wallet.balance) || wallet.balance < 0) throw new Error();
        setRefreshedBalance(wallet.balance);
      } catch {
        setWalletRefreshError(true);
      } finally {
        setWalletRefreshing(false);
      }
    } catch {
      setSubmitError("We could not confirm whether the gift completed. Retry this exact gift to safely check its status; its quantity and request are locked.");
    } finally {
      submissionInFlightRef.current = false;
      setSubmitting(false);
    }
  }

  function startAnotherGift() {
    if (!user?.username || !sessionStorageAvailable || pendingStorageCorruptRef.current || storedReceiptCorrupt || (pendingAttempt && !receipt) || !source) return;
    try {
      removeSessionValue(window.sessionStorage, successfulGiftStorageKey(user.username, sourceIdentityForRequest(source)));
      removeSessionValue(window.sessionStorage, pendingGiftStorageKey(user.username));
    } catch { setSessionStorageAvailable(false); }
    pendingAttemptRef.current = null;
    setPendingAttempt(null);
    setReceipt(null);
    setReceiptSourceIdentity(null);
    setRefreshedBalance(null);
    setWalletRefreshError(false);
    setSubmitError("");
    setQuantity("1");
    setPreview(null);
    setPreviewIdentity(null);
    setPreviewError("");
    setReviewing(false);
    setReviewIdentity(null);
    setPreviewLoading(true);
    setPreviewAttempt((attempt) => attempt + 1);
  }

  const loginReturn = typeof window === "undefined"
    ? "/"
    : safeReturnDestination(`${window.location.pathname}${window.location.search}`);

  return (
    <div className="min-h-screen">
      <SiteNavbar />
      <main className="support-author-page">
        <section className="support-author-card" aria-labelledby="support-author-heading">
          <p className="home-eyebrow">A small token of appreciation</p>
          <h1 id="support-author-heading">Support an Author</h1>
          <p className="support-author-card__intro">
            Send Pearls using your Seashell balance. One Pearl costs 100 Seashells.
          </p>

          {status === "loading" && <p className="support-author-state" role="status">Checking your sign-in…</p>}
          {status === "unauthenticated" && <p className="support-author-state" role="status">Taking you to log in…</p>}
          {status === "authenticated" && !attemptsLoaded && <p className="support-author-state" role="status">Checking this browser session…</p>}
          {status === "authenticated" && pendingStorageCorrupt && attemptsLoaded && (
            <section className="support-author-error" role="alert">
              <h2>Previous gift attempt cannot be verified</h2>
              <p>Stored attempt data is invalid. Do not send another gift; this browser cannot safely confirm whether the previous request was processed.</p>
              <p>Contact support to resolve the earlier attempt. This page will not clear it or start a new gift.</p>
            </section>
          )}
          {status === "authenticated" && storedReceiptCorrupt && !pendingStorageCorrupt && attemptsLoaded && (
            <section className="support-author-error" role="alert">
              <h2>Saved gift receipt cannot be verified</h2>
              <p>The saved receipt is incomplete or inconsistent. Do not send another gift from this source until the previous result is checked.</p>
            </section>
          )}
          {status === "authenticated" && !source && !pendingAttempt && !receiptForCurrentSource && !pendingStorageCorrupt && !storedReceiptCorrupt && attemptsLoaded && (
            <div className="support-author-error" role="alert">
              <p>This Support Author link is incomplete or invalid.</p>
              <Link href="/">Return home</Link>
            </div>
          )}
          {status === "authenticated" && attemptsLoaded && !sessionStorageAvailable && !pendingStorageCorrupt && (
            <p className="support-author-error" role="alert">
              Gift sending is unavailable because safe retry recovery cannot be guaranteed without session storage. Enable browser session storage and reload before trying again.
            </p>
          )}
          {status === "authenticated" && receiptForCurrentSource && receipt && (
            <section className="support-author-success" role="status" aria-labelledby="gift-success-heading">
              <h2 id="gift-success-heading">Gift sent</h2>
              <p>You sent {receipt.pearlQuantity} {receipt.pearlQuantity === 1 ? "Pearl" : "Pearls"} to {receipt.authorUsername}.</p>
              <p>Total spent: <SeashellAmount amount={receipt.totalSeashellsSpent} /></p>
              <p>Current wallet balance: <SeashellAmount amount={refreshedBalance ?? receipt.walletBalance} /></p>
              {walletRefreshing && <p role="status">Refreshing wallet balance…</p>}
              {walletRefreshError && <p>Your gift was confirmed, but the latest wallet balance could not be refreshed.</p>}
              {!sessionStorageAvailable && <p>Your receipt is visible for this page session, but browser storage could not save it for a refresh.</p>}
              {pendingAttempt && <>
                <p>Your gift is confirmed. Retry the same request to recover the saved receipt before leaving this page.</p>
                <button className="novel-secondary-link" type="button" onClick={() => void submitGift(pendingAttempt)} disabled={submitting || !sessionStorageAvailable}>
                  {submitting ? "Recovering receipt…" : "Recover saved receipt"}
                </button>
              </>}
              <Link href={`/authors/${encodeURIComponent(receipt.authorUsername)}`}>Visit author profile</Link>
              <button className="read-novel-link support-author-action" type="button" onClick={startAnotherGift} disabled={pendingAttempt !== null}>
                Send another gift
              </button>
            </section>
          )}
          {status === "authenticated" && pendingAttempt && !receipt && (
            <section className="support-author-confirmation" aria-labelledby="gift-pending-heading">
              <h2 id="gift-pending-heading">Gift attempt needs confirmation</h2>
              <p>The previous request may have completed. Its quantity and recipient are locked until this same request is resolved.</p>
              <p>You are sending {pendingAttempt.request.pearlQuantity} {pendingAttempt.request.pearlQuantity === 1 ? "Pearl" : "Pearls"}.</p>
              <p>{sourceDescription(pendingAttempt.request as RouteSource)}</p>
              {!sessionStorageAvailable && <p role="alert">This gift cannot be retried safely because the exact request is not currently writable to session storage. Do not attempt another gift until storage is available.</p>}
              {submitError && <p className="support-author-error" role="alert">{submitError}</p>}
              <button className="read-novel-link support-author-action" type="button"
                onClick={() => void submitGift(pendingAttempt)} disabled={submitting || !sessionStorageAvailable}>
                {submitting ? "Checking same gift…" : "Retry the same gift"}
              </button>
            </section>
          )}
          {status === "authenticated" && source && !pendingAttempt && !receiptForCurrentSource && !pendingStorageCorrupt && !storedReceiptCorrupt && attemptsLoaded && (
            <>
              {previewMatchesQuantity && preview?.authorUsername && <div className="support-author-recipient">
                <span>Supporting</span>
                <strong>{preview.authorUsername}</strong>
              </div>}
              <div className="support-author-source">
                <span>Gift attribution</span>
                <strong>{previewMatchesQuantity && preview?.source ? sourceDescription(preview.source) : sourceDescription(source)}</strong>
              </div>
              <label className="support-author-quantity" htmlFor="pearl-quantity">
                <span>Number of Pearls</span>
                <input
                  id="pearl-quantity"
                  type="number"
                  min="1"
                  step="1"
                  inputMode="numeric"
                  value={quantity}
                  disabled={submitting || pendingAttempt !== null || receiptForCurrentSource || !sessionStorageAvailable}
                  onChange={(event) => {
                    const nextQuantity = event.target.value;
                    const nextNumber = /^\d+$/.test(nextQuantity) ? Number(nextQuantity) : NaN;
                    const nextValid = Number.isSafeInteger(nextNumber) && nextNumber > 0
                      && nextNumber <= Math.floor(MAX_SAFE_COST / 100);
                    setQuantity(nextQuantity);
                    setPreview(null);
                    setPreviewIdentity(null);
                    setPreviewError("");
                    setPreviewLoading(nextValid);
                    setReviewing(false);
                    setReviewIdentity(null);
                    setSubmitError("");
                  }}
                  aria-describedby="pearl-quantity-help"
                />
                <small id="pearl-quantity-help">Choose any positive whole number that fits your balance.</small>
              </label>

              <div className="support-author-totals" aria-live="polite">
                <div><span>Pearl price</span><SeashellAmount amount={previewMatchesQuantity ? preview?.pearlPrice ?? 100 : 100} /></div>
                <div><span>Total cost</span>{previewCost === null
                  ? <strong>Enter a whole number</strong>
                  : <SeashellAmount amount={previewCost} />}</div>
                <div><span>Your balance</span>{previewMatchesQuantity && preview
                  ? <SeashellAmount amount={preview.walletBalance} />
                  : <strong>{previewLoading ? "Checking…" : "—"}</strong>}</div>
              </div>

              {!validQuantity && <p className="support-author-error" role="alert">Enter a positive whole-number quantity.</p>}
              {validQuantity && previewMatchesQuantity && !hasSufficientBalance && (
                <p className="support-author-notice" role="status">
                  Your available balance is insufficient for this gift. Seashell funding is not available yet.
                </p>
              )}
              {previewLoading && <p className="support-author-state" role="status">Updating gift preview…</p>}
              {previewError && <p className="support-author-error" role="alert">{previewError}</p>}
              {previewError && <button className="novel-secondary-link support-author-retry" type="button"
                onClick={() => {
                  setPreviewError("");
                  setPreviewLoading(true);
                  setPreviewAttempt((attempt) => attempt + 1);
                }} disabled={previewLoading}>
                {previewLoading ? "Refreshing preview…" : "Retry preview"}
              </button>}

              {preview && previewMatchesQuantity && !previewError && !receiptForCurrentSource && !reviewingCurrentSource && (
                <button className="read-novel-link support-author-action" type="button"
                  onClick={() => { if (currentSourceIdentity) { setReviewIdentity(currentSourceIdentity); setReviewing(true); } }}
                  disabled={submitting || previewLoading || !hasSufficientBalance || !sessionStorageAvailable}>
                  Review gift
                </button>
              )}

              {reviewingCurrentSource && preview && !receiptForCurrentSource && (
                <section className="support-author-confirmation" aria-labelledby="gift-confirmation-heading">
                  <h2 id="gift-confirmation-heading">Confirm your gift</h2>
                  <p>You are sending {selectedQuantity} {selectedQuantity === 1 ? "Pearl" : "Pearls"} to {preview.authorUsername}.</p>
                  <p>{sourceDescription(preview.source)}</p>
                  <p>Total: <SeashellAmount amount={preview.totalSeashellCost} /></p>
                  <p>Balance after gift: <SeashellAmount amount={preview.walletBalance - preview.totalSeashellCost} /></p>
                  <div className="support-author-confirmation__actions">
                    <button className="novel-secondary-link" type="button" onClick={() => { setReviewing(false); setReviewIdentity(null); }} disabled={submitting}>Back</button>
                    <button className="read-novel-link" type="button" onClick={() => void submitGift()} disabled={submitting || !sessionStorageAvailable}>
                      {submitting ? "Sending…" : "Confirm and send gift"}
                    </button>
                  </div>
                </section>
              )}

              {submitError && <p className="support-author-error" role="alert">{submitError}</p>}
            </>
          )}
          {status === "unauthenticated" && (
            <Link className="read-novel-link support-author-action" href={`/login?returnTo=${encodeURIComponent(loginReturn)}`}>
              Log in to continue
            </Link>
          )}
          <Link className="support-author-back" href="/">Return to Sea of Tales</Link>
        </section>
      </main>
      <SiteFooter />
    </div>
  );
}

export default function SupportAuthorPage() {
  return <Suspense fallback={<div className="min-h-screen"><SiteNavbar /><main className="support-author-page"><p className="support-author-state" role="status">Loading gift details…</p></main><SiteFooter /></div>}>
    <SupportAuthorForm />
  </Suspense>;
}
