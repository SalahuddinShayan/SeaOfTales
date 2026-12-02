export type PurchaseLedgerReference = {
  id: number;
  transactionType: string;
  amount: number;
  createdAt: string;
};

export type PurchaseEntitlementReference = {
  id: number;
};

export type AdminPurchase = {
  id: number;
  buyer: { id: number; username: string | null; email: string | null };
  novelId: number;
  novelTitle: string | null;
  chapterId: number;
  chapterNumber: string;
  chapterTitle: string;
  amountCharged: number;
  currencyId: string;
  status: string;
  createdAt: string;
  walletLedgerEntryId: number;
  walletLedgerEntry: PurchaseLedgerReference | null;
  entitlement: PurchaseEntitlementReference | null;
};

export type AdminPurchasePage = {
  content: AdminPurchase[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export class PurchasesApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "PurchasesApiError";
    this.status = status;
  }
}

export async function listAdminPurchases(page = 0, size = 20, signal?: AbortSignal) {
  let response: Response;
  try {
    response = await fetch(`/api/admin/purchases?page=${page}&size=${size}`, {
      credentials: "same-origin",
      cache: "no-store",
      signal,
    });
  } catch (error) {
    if (error instanceof Error && error.name === "AbortError") throw error;
    throw new PurchasesApiError("Could not connect. Check your connection and try again.", 0);
  }
  if (!response.ok) {
    let payload: { message?: unknown } = {};
    try { payload = await response.json() as typeof payload; } catch { /* The response may be empty. */ }
    const message = response.status === 401
      ? "Your admin session has expired. Please sign in again."
      : response.status === 403
        ? "You do not have permission to access Purchases."
        : typeof payload.message === "string"
          ? payload.message
          : "Purchases could not be loaded. Please try again.";
    throw new PurchasesApiError(message, response.status);
  }
  return response.json() as Promise<AdminPurchasePage>;
}
