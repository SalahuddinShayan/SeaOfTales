export type SitemapEntry = {
  url: string;
  lastModified?: Date;
};

type SitemapFetch = (input: string, init?: RequestInit) => Promise<Response>;

type CatalogResponse = {
  content?: Array<{ id?: number }>;
  totalPages?: number;
};

type PublicNovelResponse = {
  chapters?: Array<{
    id?: number;
    accessState?: string;
    updatedAt?: string | null;
  }>;
};

const STATIC_PUBLIC_PATHS = [
  "/",
  "/novels",
  "/updates",
  "/authors",
  "/about",
  "/contact",
  "/faq",
  "/terms",
  "/privacy",
  "/copyright",
  "/content-policy",
] as const;

function normalizedOrigin(value: string | undefined): string | null {
  if (!value) return null;
  try {
    const parsed = new URL(value);
    if (parsed.protocol !== "http:" && parsed.protocol !== "https:") return null;
    return parsed.origin;
  } catch {
    return null;
  }
}

function positiveId(value: unknown): number | null {
  return typeof value === "number" && Number.isSafeInteger(value) && value > 0 ? value : null;
}

function validDate(value: string | null | undefined): Date | undefined {
  if (!value) return undefined;
  const parsed = new Date(value);
  return Number.isNaN(parsed.getTime()) ? undefined : parsed;
}

async function jsonOrNull<T>(fetcher: SitemapFetch, url: string): Promise<T | null> {
  try {
    const response = await fetcher(url, { cache: "no-store" });
    if (!response.ok) return null;
    return await response.json() as T;
  } catch {
    return null;
  }
}

export async function buildSitemap(
  siteUrl: string | undefined,
  apiBaseUrl: string,
  fetcher: SitemapFetch = fetch,
): Promise<SitemapEntry[]> {
  const origin = normalizedOrigin(siteUrl);
  if (!origin) return [];

  const entries: SitemapEntry[] = STATIC_PUBLIC_PATHS.map((path) => ({ url: new URL(path, `${origin}/`).toString() }));
  const apiBase = apiBaseUrl.replace(/\/+$/, "");
  const catalog = await jsonOrNull<CatalogResponse>(fetcher, `${apiBase}/novels/catalog?page=0&size=100`);
  if (!catalog || !Array.isArray(catalog.content)) return entries;

  const novelIds = new Set<number>();
  for (const novel of catalog.content) {
    const id = positiveId(novel?.id);
    if (id !== null) novelIds.add(id);
  }

  const totalPages = Number.isSafeInteger(catalog.totalPages) && (catalog.totalPages ?? 0) > 0
    ? catalog.totalPages as number
    : 1;
  for (let page = 1; page < totalPages; page += 1) {
    const next = await jsonOrNull<CatalogResponse>(fetcher, `${apiBase}/novels/catalog?page=${page}&size=100`);
    if (!next || !Array.isArray(next.content)) break;
    for (const novel of next.content) {
      const id = positiveId(novel?.id);
      if (id !== null) novelIds.add(id);
    }
  }

  for (const novelId of novelIds) {
    entries.push({ url: new URL(`/novels/${novelId}`, `${origin}/`).toString() });
    const novel = await jsonOrNull<PublicNovelResponse>(fetcher, `${apiBase}/novels/${novelId}/public`);
    if (!novel || !Array.isArray(novel.chapters)) continue;
    for (const chapter of novel.chapters) {
      const chapterId = positiveId(chapter?.id);
      if (chapterId === null || chapter.accessState !== "RELEASED") continue;
      const entry: SitemapEntry = {
        url: new URL(`/novels/${novelId}/chapters/${chapterId}`, `${origin}/`).toString(),
      };
      const lastModified = validDate(chapter.updatedAt);
      if (lastModified) entry.lastModified = lastModified;
      entries.push(entry);
    }
  }

  return entries;
}

export { backendApiBaseUrl, canonicalSiteUrl };
import { backendApiBaseUrl, canonicalSiteUrl } from "./site-config.mjs";

