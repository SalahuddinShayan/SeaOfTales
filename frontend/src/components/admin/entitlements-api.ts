export type AdminEntitlement = {
  id: number;
  buyer: { id: number; username: string | null };
  purchaseId: number;
  purchase: {
    id: number;
    novelId: number;
    chapterId: number;
    chapterNumber: string;
    chapterTitle: string;
    status: string;
    amountCharged: number;
    currencyId: string;
    createdAt: string;
    editionId: number;
    editionVersion: number;
    editionUpdatedAt: string;
    matchesEntitlement: boolean;
  } | null;
  novelId: number | null;
  novel: { id: number; title: string } | null;
  chapterId: number;
  chapter: {
    id: number;
    novelId: number;
    chapterNumber: string;
    currentTitle: string | null;
    currentEditionId: number | null;
    currentEditionVersion: number | null;
    currentEditionUpdatedAt: string | null;
  } | null;
  originalPrice: number;
  reconciledPrice: number;
  cumulativePriceCredits: number;
  reconciledEditionId: number;
  reconciledEditionVersion: number;
  grantedAt: string;
  accessExplanation: { basis: string; message: string };
};

export type AdminEntitlementPage = {
  content: AdminEntitlement[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export class EntitlementsApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "EntitlementsApiError";
    this.status = status;
  }
}

export async function listAdminEntitlements(page = 0, size = 20, signal?: AbortSignal) {
  let response: Response;
  try {
    response = await fetch(`/api/admin/entitlements?page=${page}&size=${size}`, {
      credentials: "same-origin",
      cache: "no-store",
      signal,
    });
  } catch (error) {
    if (error instanceof Error && error.name === "AbortError") throw error;
    throw new EntitlementsApiError("Could not connect. Check your connection and try again.", 0);
  }
  if (!response.ok) {
    let payload: { message?: unknown } = {};
    try { payload = await response.json() as typeof payload; } catch { /* The response may be empty. */ }
    const message = response.status === 401
      ? "Your admin session has expired. Please sign in again."
      : response.status === 403
        ? "You do not have permission to access Entitlements."
        : typeof payload.message === "string"
          ? payload.message
          : "Entitlements could not be loaded. Please try again.";
    throw new EntitlementsApiError(message, response.status);
  }
  return response.json() as Promise<AdminEntitlementPage>;
}
