import { apiFetch as fetch } from "../../lib/api-fetch.mjs";
export type AdminNovel = {
  id: number;
  title: string;
  authorUsername: string;
  sourceLanguage: string;
  description: string | null;
  coverUrl: string | null;
  status: string;
  createdAt: string | null;
  updatedAt: string | null;
};

export type AdminAuthorOption = { username: string; enabled: boolean };
export type NovelOptions = { sourceLanguages: string[]; statuses: string[] };

export class NovelAdminApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "NovelAdminApiError";
    this.status = status;
  }
}

async function request<T>(url: string, init?: RequestInit): Promise<T> {
  let response: Response;
  try {
    response = await fetch(url, { credentials: "same-origin", cache: "no-store", ...init });
  } catch (error) {
    if (error instanceof Error && error.name === "AbortError") throw error;
    throw new NovelAdminApiError("Could not connect. Check your connection and try again.", 0);
  }
  if (!response.ok) {
    let message = "Novel information could not be loaded. Please try again.";
    try {
      const payload = await response.json() as { message?: unknown };
      if (typeof payload.message === "string") message = payload.message;
    } catch { /* The response may be empty. */ }
    throw new NovelAdminApiError(message, response.status);
  }
  return response.json() as Promise<T>;
}

export function getAdminNovel(novelId: number, signal?: AbortSignal) {
  return request<AdminNovel>(`/api/admin/novels/${novelId}`, { signal });
}

export function listAdminNovelAuthors(signal?: AbortSignal) {
  return request<AdminAuthorOption[]>("/api/admin/novels/authors", { signal });
}

export function getNovelOptions(signal?: AbortSignal) {
  return request<NovelOptions>("/api/novels/options", { signal });
}

export function updateAdminNovel(novelId: number, data: FormData) {
  return request<AdminNovel>(`/api/admin/novels/${novelId}`, { method: "PUT", body: data });
}
