export type AuthorGiftSourceType = "AUTHOR_PROFILE" | "NOVEL" | "CHAPTER";

export type AuthorGiftRequest = {
  sourceType: AuthorGiftSourceType;
  pearlQuantity: number;
  authorUsername?: string;
  novelId?: number;
  chapterId?: number;
};

export type GiftSourceIdentity = {
  sourceType: AuthorGiftSourceType;
  authorUsername?: string;
  novelId?: number;
  chapterId?: number;
};

export type StoredGiftAttempt = {
  username: string;
  key: string;
  request: AuthorGiftRequest;
};

export type StoredGiftReceipt = {
  username: string;
  sourceIdentity: GiftSourceIdentity;
  receipt: {
    giftId: number;
    authorUsername: string;
    source: { sourceType: AuthorGiftSourceType; novelId?: number; chapterId?: number };
    pearlQuantity: number;
    totalSeashellsSpent: number;
    walletBalance: number;
    createdAt: string;
  };
};

const SESSION_PREFIX = "sea-of-tales:pearl-gift:";

export type SessionEntry =
  | { status: "missing" }
  | { status: "value"; value: unknown }
  | { status: "malformed" }
  | { status: "unavailable" };

function encodedUsername(username: string): string {
  return encodeURIComponent(username.trim().toLowerCase());
}

export function pendingGiftStorageKey(username: string): string {
  return `${SESSION_PREFIX}pending:${encodedUsername(username)}`;
}

export function successfulGiftStorageKey(username: string, sourceIdentity: GiftSourceIdentity): string {
  const routeKey = sourceIdentity.sourceType === "AUTHOR_PROFILE"
    ? `${sourceIdentity.sourceType}:${sourceIdentity.authorUsername?.toLowerCase()}`
    : sourceIdentity.sourceType === "NOVEL"
      ? `${sourceIdentity.sourceType}:${sourceIdentity.novelId}`
      : `${sourceIdentity.sourceType}:${sourceIdentity.chapterId}`;
  return `${SESSION_PREFIX}receipt:${encodedUsername(username)}:${encodeURIComponent(routeKey)}`;
}

export function readSessionEntry(storage: Storage, key: string): SessionEntry {
  try {
    const value = storage.getItem(key);
    if (value === null) return { status: "missing" };
    try {
      return { status: "value", value: JSON.parse(value) as unknown };
    } catch {
      return { status: "malformed" };
    }
  } catch {
    return { status: "unavailable" };
  }
}

export function writeSessionValue(storage: Storage, key: string, value: unknown): boolean {
  try {
    storage.setItem(key, JSON.stringify(value));
    return true;
  } catch {
    return false;
  }
}

export function persistGiftAttempt(storage: Storage, key: string, attempt: StoredGiftAttempt): boolean {
  if (!isStoredGiftAttempt(attempt, attempt.username) || !writeSessionValue(storage, key, attempt)) return false;
  const saved = readSessionEntry(storage, key);
  return saved.status === "value"
    && isStoredGiftAttempt(saved.value, attempt.username)
    && saved.value.key === attempt.key
    && JSON.stringify(saved.value.request) === JSON.stringify(attempt.request);
}

export async function sendGiftOnlyIfPersisted<T>(
  storage: Storage,
  key: string,
  attempt: StoredGiftAttempt,
  send: () => Promise<T>,
  onPersisted: () => void,
): Promise<{ persisted: false } | { persisted: true; result: T }> {
  if (!persistGiftAttempt(storage, key, attempt)) return { persisted: false };
  onPersisted();
  return { persisted: true, result: await send() };
}

export function isPreviewForCurrentSource(
  previewSource: unknown,
  currentSource: unknown,
  previewQuantity: number,
  currentQuantity: number,
): boolean {
  return sameSourceIdentity(previewSource, currentSource) && previewQuantity === currentQuantity;
}

export function isPreviewResponseCurrent(
  requestId: number,
  activeRequestId: number,
  requestSource: unknown,
  currentSource: unknown,
  requestQuantity: number,
  currentQuantity: number,
): boolean {
  return requestId === activeRequestId
    && isPreviewForCurrentSource(requestSource, currentSource, requestQuantity, currentQuantity);
}

export function isGiftSubmissionReady(input: {
  source: unknown;
  previewSource: unknown;
  previewQuantity: number;
  selectedQuantity: number;
  previewConfirmed: boolean;
  sufficientBalance: boolean;
  storageAvailable: boolean;
  storageCorrupt: boolean;
}): boolean {
  return input.source !== null && input.source !== undefined
    && isPreviewForCurrentSource(input.previewSource, input.source, input.previewQuantity, input.selectedQuantity)
    && input.previewConfirmed && input.sufficientBalance
    && input.storageAvailable && !input.storageCorrupt;
}

export function removeSessionValue(storage: Storage, key: string): boolean {
  try {
    storage.removeItem(key);
    return true;
  } catch {
    return false;
  }
}

export function isStoredGiftAttempt(value: unknown, username: string): value is StoredGiftAttempt {
  if (typeof value !== "object" || value === null) return false;
  const stored = value as Partial<StoredGiftAttempt>;
  const request = stored.request;
  if (!(typeof stored.username === "string"
    && stored.username.toLowerCase() === username.toLowerCase()
    && typeof stored.key === "string" && /^[A-Za-z0-9._:-]{1,80}$/.test(stored.key)
    && typeof request === "object" && request !== null
    && Number.isSafeInteger(request.pearlQuantity) && request.pearlQuantity > 0)) return false;
  return isValidSourceIdentity(sourceIdentityForRequest(request))
    && (request.sourceType !== "AUTHOR_PROFILE" || (typeof request.authorUsername === "string" && request.authorUsername.length <= 50
      && request.novelId === undefined && request.chapterId === undefined))
    && (request.sourceType !== "NOVEL" || (request.authorUsername === undefined && request.chapterId === undefined))
    && (request.sourceType !== "CHAPTER" || request.authorUsername === undefined);
}

export function sourceIdentityForRequest(request: GiftSourceIdentity): GiftSourceIdentity {
  switch (request.sourceType) {
    case "AUTHOR_PROFILE": return { sourceType: request.sourceType, authorUsername: request.authorUsername };
    case "NOVEL": return { sourceType: request.sourceType, novelId: request.novelId };
    case "CHAPTER": return { sourceType: request.sourceType, novelId: request.novelId, chapterId: request.chapterId };
  }
}

export function isValidSourceIdentity(value: unknown): value is GiftSourceIdentity {
  if (typeof value !== "object" || value === null) return false;
  const source = value as Partial<GiftSourceIdentity>;
  if (source.sourceType === "AUTHOR_PROFILE") {
    return typeof source.authorUsername === "string" && source.authorUsername.trim().length > 0
      && source.authorUsername.length <= 50 && source.novelId === undefined && source.chapterId === undefined;
  }
  if (source.sourceType === "NOVEL") {
    return Number.isSafeInteger(source.novelId) && Number(source.novelId) > 0
      && source.authorUsername === undefined && source.chapterId === undefined;
  }
  if (source.sourceType === "CHAPTER") {
    return Number.isSafeInteger(source.chapterId) && Number(source.chapterId) > 0
      && Number.isSafeInteger(source.novelId) && Number(source.novelId) > 0
      && source.authorUsername === undefined;
  }
  return false;
}

export function sameSourceIdentity(left: unknown, right: unknown): boolean {
  if (!isValidSourceIdentity(left) || !isValidSourceIdentity(right) || left.sourceType !== right.sourceType) return false;
  if (left.sourceType === "AUTHOR_PROFILE" && right.sourceType === "AUTHOR_PROFILE") {
    return left.authorUsername?.toLowerCase() === right.authorUsername?.toLowerCase();
  }
  if (left.sourceType === "NOVEL" && right.sourceType === "NOVEL") return left.novelId === right.novelId;
  if (left.sourceType === "CHAPTER" && right.sourceType === "CHAPTER") {
    return left.chapterId === right.chapterId && left.novelId === right.novelId;
  }
  return false;
}

export function receiptMatchesSource(receiptSource: unknown, expectedSource: GiftSourceIdentity, recipient: string): boolean {
  if (typeof receiptSource !== "object" || receiptSource === null) return false;
  const source = receiptSource as { sourceType?: unknown; novelId?: unknown; chapterId?: unknown };
  if (source.sourceType !== expectedSource.sourceType) return false;
  if (expectedSource.sourceType === "AUTHOR_PROFILE") {
    return recipient.toLowerCase() === expectedSource.authorUsername?.toLowerCase()
      && source.novelId == null && source.chapterId == null;
  }
  if (expectedSource.sourceType === "NOVEL") {
    return source.novelId === expectedSource.novelId && source.chapterId == null;
  }
  return Number.isSafeInteger(source.chapterId) && source.chapterId === expectedSource.chapterId
    && Number.isSafeInteger(source.novelId) && source.novelId === expectedSource.novelId;
}

export function isStoredGiftReceipt(value: unknown, username: string, expectedSource: GiftSourceIdentity): value is StoredGiftReceipt {
  if (typeof value !== "object" || value === null) return false;
  const stored = value as Partial<StoredGiftReceipt>;
  const receipt = stored.receipt;
  return typeof stored.username === "string"
    && stored.username.toLowerCase() === username.toLowerCase()
    && sameSourceIdentity(stored.sourceIdentity, expectedSource)
    && typeof receipt === "object" && receipt !== null
    && Number.isSafeInteger(receipt.giftId) && receipt.giftId > 0
    && typeof receipt.authorUsername === "string" && receipt.authorUsername.trim().length > 0
    && typeof receipt.source === "object" && receipt.source !== null
    && receiptMatchesSource(receipt.source, expectedSource, receipt.authorUsername)
    && Number.isSafeInteger(receipt.pearlQuantity) && receipt.pearlQuantity > 0
    && Number.isSafeInteger(receipt.totalSeashellsSpent)
    && receipt.totalSeashellsSpent === receipt.pearlQuantity * 100
    && Number.isSafeInteger(receipt.walletBalance) && receipt.walletBalance >= 0
    && typeof receipt.createdAt === "string" && Number.isFinite(Date.parse(receipt.createdAt));
}

export function isGiftEligibleChapter(accessState: unknown): boolean {
  return accessState === "RELEASED";
}

export function authorSupportHref(username: string): string {
  return `/support-author?sourceType=AUTHOR_PROFILE&authorUsername=${encodeURIComponent(username)}`;
}

export function chapterSupportHref(novelId: number, chapterId: number): string {
  return `/support-author?sourceType=CHAPTER&novelId=${encodeURIComponent(String(novelId))}&chapterId=${encodeURIComponent(String(chapterId))}`;
}
