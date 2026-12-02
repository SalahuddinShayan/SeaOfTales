export type PeopleUser = {
  id: number;
  username: string;
  email: string;
  role: string;
  enabled: boolean;
  preferredLanguage: string | null;
  createdAt: string | null;
  lastLogin: string | null;
};

export type PeoplePage<T> = {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export type AssignedNovel = {
  id: number;
  title: string;
  sourceLanguage: string;
  status: string;
  chapterCount: number;
  latestChapterActivityAt: string | null;
};

export type AuthorContribution = {
  chapterId: number;
  novelId: number;
  novelTitle: string;
  chapterNumber: string;
  originalTitle: string;
  workflowState: string;
  submittedAt: string;
  updatedAt: string;
};

export type PeopleUserDetails = PeopleUser & {
  updatedAt: string | null;
  authorDetails?: {
    assignedNovels: AssignedNovel[];
    contributions: PeoplePage<AuthorContribution>;
  };
};

export class PeopleApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "PeopleApiError";
    this.status = status;
  }
}

async function request<T>(url: string, signal?: AbortSignal): Promise<T> {
  let response: Response;
  try {
    response = await fetch(url, { credentials: "same-origin", cache: "no-store", signal });
  } catch (error) {
    if (error instanceof Error && error.name === "AbortError") throw error;
    throw new PeopleApiError("Could not connect. Check your connection and try again.", 0);
  }
  if (!response.ok) {
    let payload: { message?: unknown } = {};
    try { payload = await response.json() as typeof payload; } catch { /* The response may be empty. */ }
    const message = response.status === 401
      ? "Your admin session has expired. Please sign in again."
      : response.status === 403
        ? "You do not have permission to access People."
        : response.status === 404
          ? "This user could not be found."
          : typeof payload.message === "string"
            ? payload.message
            : "People could not be loaded. Please try again.";
    throw new PeopleApiError(message, response.status);
  }
  return response.json() as Promise<T>;
}

export function listPeople(search = "", page = 0, size = 20, signal?: AbortSignal) {
  const query = new URLSearchParams({ page: String(page), size: String(size) });
  if (search.trim()) query.set("search", search.trim());
  return request<PeoplePage<PeopleUser>>(`/api/admin/people?${query}`, signal);
}

export function getPerson(userId: number, contributionPage = 0, contributionSize = 20, signal?: AbortSignal) {
  return request<PeopleUserDetails>(
    `/api/admin/people/${userId}?contributionPage=${contributionPage}&contributionSize=${contributionSize}`,
    signal,
  );
}
