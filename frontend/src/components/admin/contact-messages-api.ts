import { apiFetch as fetch } from "../../lib/api-fetch.mjs";
export type ContactMessageStatus = "NEW" | "IN_PROGRESS" | "RESOLVED" | "SPAM";
export type ContactMessageFilter = "ALL" | ContactMessageStatus;

export type ContactMessageItem = {
  id: number;
  name: string;
  email: string;
  subject: string;
  status: ContactMessageStatus;
  createdAt: string;
};

export type ContactMessageDetail = ContactMessageItem & {
  message: string;
  updatedAt: string;
};

export type ContactMessagePage = {
  content: ContactMessageItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export class ContactMessagesApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "ContactMessagesApiError";
    this.status = status;
  }
}

async function request<T>(url: string, init: RequestInit = {}): Promise<T> {
  let response: Response;
  try {
    response = await fetch(url, { credentials: "same-origin", cache: "no-store", ...init });
  } catch {
    throw new ContactMessagesApiError("Could not connect. Check your connection and try again.", 0);
  }
  if (!response.ok) {
    let payload: { message?: unknown } = {};
    try { payload = await response.json() as typeof payload; } catch { /* Authorization errors may not include JSON. */ }
    const message = response.status === 401
      ? "Your admin session has expired. Please sign in again."
      : response.status === 403
        ? "You do not have permission to access contact messages."
        : typeof payload.message === "string"
          ? payload.message
          : "Contact messages could not be loaded. Please try again.";
    throw new ContactMessagesApiError(message, response.status);
  }
  return response.json() as Promise<T>;
}

export function listContactMessages(page = 0, size = 20, status?: ContactMessageStatus) {
  const query = new URLSearchParams({ page: String(page), size: String(size) });
  if (status) query.set("status", status);
  return request<ContactMessagePage>(`/api/admin/contact-messages?${query.toString()}`);
}

export function getContactMessage(id: number) {
  return request<ContactMessageDetail>(`/api/admin/contact-messages/${id}`);
}

export function updateContactMessageStatus(id: number, status: ContactMessageStatus) {
  return request<ContactMessageDetail>(`/api/admin/contact-messages/${id}/status`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ status }),
  });
}
