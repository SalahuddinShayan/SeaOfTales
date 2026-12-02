export type InvitationHistoryStatus = "USED" | "EXPIRED" | "AVAILABLE_PENDING";

export type InvitationHistoryItem = {
  id: number;
  recipientEmail: string | null;
  type: string;
  preferredLanguage: string | null;
  createdAt: string;
  expiresAt: string;
  usedAt: string | null;
  status: InvitationHistoryStatus;
  registrationStarted: boolean;
};

export type InvitationHistoryPage = {
  content: InvitationHistoryItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export class InvitationHistoryApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "InvitationHistoryApiError";
    this.status = status;
  }
}

export async function listInvitationHistory(page = 0, size = 20, signal?: AbortSignal) {
  let response: Response;
  try {
    response = await fetch(`/api/admin/invitations?page=${page}&size=${size}`, {
      credentials: "same-origin",
      cache: "no-store",
      signal,
    });
  } catch (error) {
    if (error instanceof Error && error.name === "AbortError") throw error;
    throw new InvitationHistoryApiError("Could not connect. Check your connection and try again.", 0);
  }
  if (!response.ok) {
    let message = "Invitation history could not be loaded. Please try again.";
    if (response.status === 401) message = "Your admin session has expired. Please sign in again.";
    else if (response.status === 403) message = "You do not have permission to view invitation history.";
    else {
      try {
        const payload = await response.json() as { message?: unknown };
        if (typeof payload.message === "string") message = payload.message;
      } catch { /* The response may be empty. */ }
    }
    throw new InvitationHistoryApiError(message, response.status);
  }
  return response.json() as Promise<InvitationHistoryPage>;
}
