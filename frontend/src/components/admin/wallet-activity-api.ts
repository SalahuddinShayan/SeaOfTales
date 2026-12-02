export type AdminWalletPerson = { id: number; username: string | null; role: string | null };

export type AdminWalletActivity = {
  id: number;
  walletId: number;
  owner: AdminWalletPerson;
  transactionType: string;
  amount: number;
  currencyId: string;
  balanceAfter: number;
  createdAt: string;
  actor: AdminWalletPerson | null;
  creditReason: string | null;
  creditNote: string | null;
  relatedPurchaseId: number | null;
  purchase: { id: number; status: string } | null;
  relatedGiftId: number | null;
  gift: { id: number; sourceType: string; novelId: number | null; chapterId: number | null } | null;
};

export type AdminWalletActivityPage = {
  content: AdminWalletActivity[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export class WalletActivityApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "WalletActivityApiError";
    this.status = status;
  }
}

export async function listAdminWalletActivity(page = 0, size = 20, signal?: AbortSignal) {
  let response: Response;
  try {
    response = await fetch(`/api/admin/wallet-activity?page=${page}&size=${size}`, {
      credentials: "same-origin",
      cache: "no-store",
      signal,
    });
  } catch (error) {
    if (error instanceof Error && error.name === "AbortError") throw error;
    throw new WalletActivityApiError("Could not connect. Check your connection and try again.", 0);
  }
  if (!response.ok) {
    let payload: { message?: unknown } = {};
    try { payload = await response.json() as typeof payload; } catch { /* The response may be empty. */ }
    const message = response.status === 401
      ? "Your admin session has expired. Please sign in again."
      : response.status === 403
        ? "You do not have permission to access Wallet Activity."
        : typeof payload.message === "string"
          ? payload.message
          : "Wallet activity could not be loaded. Please try again.";
    throw new WalletActivityApiError(message, response.status);
  }
  return response.json() as Promise<AdminWalletActivityPage>;
}
