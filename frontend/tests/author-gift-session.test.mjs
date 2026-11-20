import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";
import {
  authorSupportHref,
  chapterSupportHref,
  isGiftEligibleChapter,
  isGiftSubmissionReady,
  isValidSourceIdentity,
  isPreviewForCurrentSource,
  isPreviewResponseCurrent,
  isStoredGiftAttempt,
  isStoredGiftReceipt,
  pendingGiftStorageKey,
  readSessionEntry,
  removeSessionValue,
  sourceIdentityForRequest,
  sendGiftOnlyIfPersisted,
  successfulGiftStorageKey,
  writeSessionValue,
} from "../src/lib/author-gift-session.ts";

function memoryStorage() {
  const values = new Map();
  return {
    values,
    getItem: (key) => values.get(key) ?? null,
    setItem: (key, value) => values.set(key, value),
    removeItem: (key) => values.delete(key),
  };
}

test("Support Author entry links use the real author route and source contexts", () => {
  assert.equal(authorSupportHref("Writer Name"), "/support-author?sourceType=AUTHOR_PROFILE&authorUsername=Writer%20Name");
  assert.equal(chapterSupportHref(42, 17), "/support-author?sourceType=CHAPTER&novelId=42&chapterId=17");
  const authorsPage = readFileSync(new URL("../src/components/authors/AuthorsPages.tsx", import.meta.url), "utf8");
  const readerProfile = readFileSync(new URL("../src/app/profiles/[username]/page.tsx", import.meta.url), "utf8");
  assert.match(authorsPage, /authorSupportHref\(author\.username\)/);
  assert.doesNotMatch(readerProfile, /support-author/);
});

test("chapter gifting is fail-closed unless the API explicitly says RELEASED", () => {
  assert.equal(isGiftEligibleChapter("RELEASED"), true);
  for (const state of ["EARLY_ACCESS_PAYWALL", "EARLY_ACCESS_AD_WALL", undefined, null, "READABLE"]) {
    assert.equal(isGiftEligibleChapter(state), false);
  }
  const chapterPage = readFileSync(new URL("../src/app/novels/[novelId]/chapters/[chapterId]/page.tsx", import.meta.url), "utf8");
  assert.match(chapterPage, /fetch\(`\/api\/novels\/\$\{novelId\}\/public`/);
  assert.match(chapterPage, /isGiftEligibleChapter\(chapterGiftAccessState\)/);
});

test("chapter gift routes require both novelId and chapterId", () => {
  const helper = readFileSync(new URL("../src/lib/safe-return-destination.ts", import.meta.url), "utf8");
  const form = readFileSync(new URL("../src/app/support-author/page.tsx", import.meta.url), "utf8");
  assert.match(helper, /searchParams\.getAll\("novelId"\)\.length !== 1/);
  assert.match(form, /params\.getAll\("novelId"\)\.length !== 1/);
  assert.match(form, /sendGiftOnlyIfPersisted\(storage, storageKey, attempt/);
  assert.equal(isValidSourceIdentity({ sourceType: "CHAPTER", chapterId: 17 }), false);
  assert.equal(isValidSourceIdentity({ sourceType: "CHAPTER", novelId: 42, chapterId: 17 }), true);
});

test("uncertain attempt storage retains the exact payload and key for retries", () => {
  const storage = memoryStorage();
  const key = pendingGiftStorageKey("Reader");
  const attempt = {
    username: "Reader",
    key: "stable-request-id",
    request: { sourceType: "CHAPTER", novelId: 42, chapterId: 17, pearlQuantity: 3 },
  };
  assert.equal(writeSessionValue(storage, key, attempt), true);
  const restored = readSessionEntry(storage, key);
  assert.equal(restored.status, "value");
  assert.equal(isStoredGiftAttempt(restored.value, "reader"), true);
  assert.deepEqual(restored.value, attempt);

  const form = readFileSync(new URL("../src/app/support-author/page.tsx", import.meta.url), "utf8");
  assert.match(form, /submitGift\(pendingAttempt\)/);
  assert.match(form, /disabled=\{submitting \|\| pendingAttempt !== null \|\| receiptForCurrentSource/);
  assert.match(form, /Confirm and send gift/);
  assert.match(form, /"Idempotency-Key": attempt\.key/);
  assert.match(form, /body: JSON\.stringify\(attempt\.request\)/);
  assert.match(form, /pendingAttemptRef\.current && !retryAttempt/);
});

test("unavailable session storage is reported instead of claiming refresh recovery", () => {
  const unavailable = {
    getItem() { throw new Error("storage disabled"); },
    setItem() { throw new Error("storage disabled"); },
    removeItem() { throw new Error("storage disabled"); },
  };
  assert.equal(writeSessionValue(unavailable, pendingGiftStorageKey("Reader"), { key: "k" }), false);
  assert.equal(readSessionEntry(unavailable, pendingGiftStorageKey("Reader")).status, "unavailable");
  const form = readFileSync(new URL("../src/app/support-author/page.tsx", import.meta.url), "utf8");
  assert.match(form, /safe retry recovery cannot be guaranteed without session storage/);
});

test("unavailable or failing session storage prevents the gift request callback", async () => {
  const key = pendingGiftStorageKey("Reader");
  const attempt = {
    username: "Reader",
    key: "stable-key",
    request: { sourceType: "NOVEL", novelId: 42, pearlQuantity: 2 },
  };
  const unavailable = {
    getItem() { throw new Error("storage disabled"); },
    setItem() { throw new Error("storage disabled"); },
    removeItem() { throw new Error("storage disabled"); },
  };
  const writeFails = {
    ...memoryStorage(),
    setItem() { throw new Error("quota exceeded"); },
  };
  for (const storage of [unavailable, writeFails]) {
    let requestCount = 0;
    let persistedCallbackCount = 0;
    const result = await sendGiftOnlyIfPersisted(storage, key, attempt, async () => {
      requestCount += 1;
    }, () => { persistedCallbackCount += 1; });
    assert.deepEqual(result, { persisted: false });
    assert.equal(requestCount, 0);
    assert.equal(persistedCallbackCount, 0);
  }
});

test("successful receipts survive refresh and are cleared only by explicit new-gift action", () => {
  const storage = memoryStorage();
  const sourceIdentity = { sourceType: "NOVEL", novelId: 42 };
  const receipt = {
    username: "Reader",
    sourceIdentity,
    receipt: {
      giftId: 3,
      authorUsername: "Writer",
      source: { sourceType: "NOVEL", novelId: 42 },
      pearlQuantity: 2,
      totalSeashellsSpent: 200,
      walletBalance: 800,
      createdAt: "2026-11-01T00:00:00Z",
    },
  };
  const key = successfulGiftStorageKey("Reader", sourceIdentity);
  assert.equal(writeSessionValue(storage, key, receipt), true);
  const restored = readSessionEntry(storage, key);
  assert.equal(restored.status, "value");
  assert.equal(isStoredGiftReceipt(restored.value, "Reader", sourceIdentity), true);
  assert.equal(removeSessionValue(storage, key), true);
  assert.equal(readSessionEntry(storage, key).status, "missing");

  const form = readFileSync(new URL("../src/app/support-author/page.tsx", import.meta.url), "utf8");
  assert.match(form, /Send another gift/);
  assert.match(form, /successfulGiftStorageKey\(attempt\.username, receiptRecord\.sourceIdentity\)/);
  assert.equal([...form.matchAll(/fetch\("\/api\/author-gifts"/g)].length, 1);
  assert.match(form, /onClick=\{\(\) => void submitGift\(\)\}/);
});

function storedReceipt(sourceIdentity, overrides = {}) {
  const source = sourceIdentity.sourceType === "AUTHOR_PROFILE"
    ? { sourceType: "AUTHOR_PROFILE" }
    : sourceIdentity.sourceType === "NOVEL"
      ? { sourceType: "NOVEL", novelId: sourceIdentity.novelId }
      : { sourceType: "CHAPTER", novelId: sourceIdentity.novelId ?? 42, chapterId: sourceIdentity.chapterId };
  return {
    username: "Reader",
    sourceIdentity,
    receipt: {
      giftId: 12,
      authorUsername: sourceIdentity.sourceType === "AUTHOR_PROFILE" ? sourceIdentity.authorUsername : "Writer",
      source,
      pearlQuantity: 2,
      totalSeashellsSpent: 200,
      walletBalance: 800,
      createdAt: "2026-11-01T08:00:00Z",
      ...overrides,
    },
  };
}

test("restored receipts must match sender and exact author, novel, or chapter source", () => {
  const author = { sourceType: "AUTHOR_PROFILE", authorUsername: "Writer" };
  const novel = { sourceType: "NOVEL", novelId: 42 };
  const chapter = { sourceType: "CHAPTER", novelId: 42, chapterId: 17 };
  assert.equal(isStoredGiftReceipt(storedReceipt(author), "reader", author), true);
  assert.equal(isStoredGiftReceipt(storedReceipt(author), "someone-else", author), false);
  assert.equal(isStoredGiftReceipt(storedReceipt(author), "reader", { ...author, authorUsername: "AnotherWriter" }), false);
  assert.equal(isStoredGiftReceipt(storedReceipt(novel), "reader", novel), true);
  assert.equal(isStoredGiftReceipt(storedReceipt(novel), "reader", { ...novel, novelId: 43 }), false);
  assert.equal(isStoredGiftReceipt(storedReceipt(chapter), "reader", chapter), true);
  assert.equal(isStoredGiftReceipt(storedReceipt(chapter), "reader", { ...chapter, chapterId: 18 }), false);
});

test("stored receipt validation rejects incomplete or inconsistent backend DTO data", () => {
  const source = { sourceType: "NOVEL", novelId: 42 };
  for (const overrides of [
    { giftId: null },
    { pearlQuantity: 0 },
    { totalSeashellsSpent: 100 },
    { walletBalance: -1 },
    { createdAt: "not-a-timestamp" },
    { source: { sourceType: "NOVEL", novelId: 43 } },
  ]) {
    assert.equal(isStoredGiftReceipt(storedReceipt(source, overrides), "Reader", source), false);
  }
});

test("malformed JSON and parsed invalid pending records are distinguished and fail closed", () => {
  const storage = memoryStorage();
  const key = pendingGiftStorageKey("Reader");
  storage.setItem(key, "{");
  assert.equal(readSessionEntry(storage, key).status, "malformed");
  storage.setItem(key, JSON.stringify({ username: "Reader", key: "", request: {} }));
  const parsed = readSessionEntry(storage, key);
  assert.equal(parsed.status, "value");
  assert.equal(isStoredGiftAttempt(parsed.value, "Reader"), false);

  const form = readFileSync(new URL("../src/app/support-author/page.tsx", import.meta.url), "utf8");
  assert.match(form, /pendingStorageCorruptRef\.current \|\| storedReceiptCorrupt/);
  assert.match(form, /Do not send another gift/);
  assert.match(form, /pendingStorageCorrupt && attemptsLoaded/);
});

test("pending attempt validation requires a complete source identity", () => {
  assert.deepEqual(sourceIdentityForRequest({ sourceType: "CHAPTER", novelId: 42, chapterId: 17 }), {
    sourceType: "CHAPTER", novelId: 42, chapterId: 17,
  });
  assert.equal(isStoredGiftAttempt({ username: "Reader", key: "k", request: { sourceType: "NOVEL", pearlQuantity: 1 } }, "Reader"), false);
});

test("source changes invalidate preview and confirmation and stale preview responses are ignored", () => {
  const oldSource = { sourceType: "NOVEL", novelId: 42 };
  const newSource = { sourceType: "NOVEL", novelId: 43 };
  assert.equal(isPreviewForCurrentSource(oldSource, newSource, 2, 2), false);
  assert.equal(isPreviewResponseCurrent(5, 6, oldSource, newSource, 2, 2), false);
  assert.equal(isPreviewResponseCurrent(6, 6, oldSource, newSource, 2, 2), false);
  assert.equal(isPreviewResponseCurrent(6, 6, newSource, newSource, 2, 2), true);
  assert.equal(isGiftSubmissionReady({
    source: newSource,
    previewSource: oldSource,
    previewQuantity: 2,
    selectedQuantity: 2,
    previewConfirmed: true,
    sufficientBalance: true,
    storageAvailable: true,
    storageCorrupt: false,
  }), false);

  const form = readFileSync(new URL("../src/app/support-author/page.tsx", import.meta.url), "utf8");
  assert.match(form, /useLayoutEffect\(\(\) => \{/);
  assert.match(form, /setPreviewIdentity\(null\)/);
  assert.match(form, /setReviewIdentity\(null\)/);
  assert.match(form, /reviewingCurrentSource && preview/);
});

test("a valid persisted retry reuses the exact original key and request payload", async () => {
  const storage = memoryStorage();
  const key = pendingGiftStorageKey("Reader");
  const attempt = {
    username: "Reader",
    key: "original-key-123",
    request: { sourceType: "CHAPTER", novelId: 42, chapterId: 17, pearlQuantity: 3 },
  };
  let captured;
  const result = await sendGiftOnlyIfPersisted(storage, key, attempt, async () => {
    captured = { key: attempt.key, payload: structuredClone(attempt.request) };
    return "sent";
  }, () => {});
  assert.deepEqual(result, { persisted: true, result: "sent" });
  assert.deepEqual(captured, { key: "original-key-123", payload: attempt.request });
  assert.deepEqual(readSessionEntry(storage, key), { status: "value", value: attempt });
});

test("gift submission readiness rejects mismatched source previews", () => {
  const source = { sourceType: "CHAPTER", novelId: 42, chapterId: 17 };
  const otherSource = { ...source, chapterId: 18 };
  const base = {
    source,
    previewSource: otherSource,
    previewQuantity: 2,
    selectedQuantity: 2,
    previewConfirmed: true,
    sufficientBalance: true,
    storageAvailable: true,
    storageCorrupt: false,
  };
  assert.equal(isGiftSubmissionReady(base), false);
  assert.equal(isGiftSubmissionReady({ ...base, previewSource: source }), true);
  assert.equal(isGiftSubmissionReady({ ...base, previewSource: source, storageAvailable: false }), false);
  assert.equal(isGiftSubmissionReady({ ...base, previewSource: source, previewConfirmed: false }), false);
});
