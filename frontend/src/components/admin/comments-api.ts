export type AdminCommentParent = {
  id: number;
  authorUsername: string | null;
  body: string;
};

export type AdminCommentRecord = {
  id: number;
  body: string;
  authorUsername: string | null;
  targetType: "NOVEL" | "CHAPTER";
  targetId: number;
  targetTitle: string | null;
  novelTitle: string | null;
  chapterNumber: string | null;
  reply: boolean;
  parentCommentId: number | null;
  parentContext: AdminCommentParent | null;
  createdAt: string;
  editedAt: string | null;
};

export type AdminCommentPage = {
  content: AdminCommentRecord[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export class AdminCommentsApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "AdminCommentsApiError";
    this.status = status;
  }
}

export async function listAdminComments(page = 0, size = 20, signal?: AbortSignal) {
  let response: Response;
  try {
    response = await fetch(`/api/admin/comments?page=${page}&size=${size}`, {
      credentials: "same-origin",
      cache: "no-store",
      signal,
    });
  } catch (error) {
    if (error instanceof Error && error.name === "AbortError") throw error;
    throw new AdminCommentsApiError("Could not connect. Check your connection and try again.", 0);
  }
  if (!response.ok) {
    let payload: { message?: unknown } = {};
    try { payload = await response.json() as typeof payload; } catch { /* The response may be empty. */ }
    const message = response.status === 401
      ? "Your admin session has expired. Please sign in again."
      : response.status === 403
        ? "You do not have permission to access Comments."
        : typeof payload.message === "string"
          ? payload.message
          : "Comments could not be loaded. Please try again.";
    throw new AdminCommentsApiError(message, response.status);
  }
  return response.json() as Promise<AdminCommentPage>;
}
