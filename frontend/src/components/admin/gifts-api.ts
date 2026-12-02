export type GiftPerson = { id: number; username: string | null };

export type GiftSourceContext = {
  novelId: number | null;
  novelTitle: string | null;
  chapterId: number | null;
  chapterNumber: string | null;
  chapterTitle: string | null;
};

export type GiftLedgerReference = {
  id: number;
  transactionType: string;
  amount: number;
  createdAt: string;
};

export type AdminGift = {
  id: number;
  sender: GiftPerson;
  recipientAuthor: GiftPerson;
  pearlQuantity: number;
  seashellsSpent: number;
  sourceType: "AUTHOR_PROFILE" | "NOVEL" | "CHAPTER";
  source: GiftSourceContext;
  walletLedgerEntryId: number;
  walletLedgerEntry: GiftLedgerReference | null;
  createdAt: string;
};

export type AdminGiftPage = {
  content: AdminGift[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export class GiftsApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "GiftsApiError";
    this.status = status;
  }
}

export async function listAdminGifts(page = 0, size = 20, signal?: AbortSignal) {
  let response: Response;
  try {
    response = await fetch(`/api/admin/gifts?page=${page}&size=${size}`, {
      credentials: "same-origin",
      cache: "no-store",
      signal,
    });
  } catch (error) {
    if (error instanceof Error && error.name === "AbortError") throw error;
    throw new GiftsApiError("Could not connect. Check your connection and try again.", 0);
  }
  if (!response.ok) {
    let payload: { message?: unknown } = {};
    try { payload = await response.json() as typeof payload; } catch { /* The response may be empty. */ }
    const message = response.status === 401
      ? "Your admin session has expired. Please sign in again."
      : response.status === 403
        ? "You do not have permission to access Gifts."
        : typeof payload.message === "string"
          ? payload.message
          : "Gifts could not be loaded. Please try again.";
    throw new GiftsApiError(message, response.status);
  }
  return response.json() as Promise<AdminGiftPage>;
}
