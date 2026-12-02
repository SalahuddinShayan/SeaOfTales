import { backendApiBaseUrl, canonicalSiteUrl, canonicalUrl } from "./site-config.mjs";

export type PageMetadata = {
  title: string | { absolute: string };
  description: string;
  alternates: { canonical: string };
};

export const privateRouteMetadata = {
  robots: { index: false, follow: false },
};

export function createPageMetadata(
  title: string,
  description: string,
  path: string,
  siteUrl = canonicalSiteUrl(),
): PageMetadata {
  return {
    title,
    description,
    alternates: { canonical: canonicalUrl(path, siteUrl) },
  };
}

export const publicPageMetadata = {
  home: {
    ...createPageMetadata(
      "Sea of Tales",
      "Discover novels from different cultures and follow stories translated across languages.",
      "/",
    ),
    title: { absolute: "Sea of Tales" },
  },
  novels: createPageMetadata(
    "Novels",
    "Browse novels from different cultures, explore their details, and find your next story.",
    "/novels",
  ),
  updates: createPageMetadata(
    "Latest Updates",
    "Browse recent chapter updates from novels on Sea of Tales.",
    "/updates",
  ),
  authors: createPageMetadata(
    "Authors",
    "Meet the authors whose stories are featured on Sea of Tales.",
    "/authors",
  ),
  about: createPageMetadata(
    "About Sea of Tales",
    "Learn about Sea of Tales and its aim to bring authorized translated novels to readers across languages.",
    "/about",
  ),
  contact: createPageMetadata(
    "Contact Us",
    "Contact Sea of Tales with a question, enquiry, idea, or content concern.",
    "/contact",
  ),
  faq: createPageMetadata(
    "FAQ and Help",
    "Find guidance about Sea of Tales, reading novels, translation, and contacting the platform.",
    "/faq",
  ),
  terms: createPageMetadata(
    "Terms of Service",
    "Read the terms that govern use of the Sea of Tales website and its services.",
    "/terms",
  ),
  privacy: createPageMetadata(
    "Privacy Policy",
    "Learn how information is handled when you use Sea of Tales and its features.",
    "/privacy",
  ),
  copyright: createPageMetadata(
    "Copyright and Rights",
    "Information for authors, publishers, and rights holders about content and rights concerns on Sea of Tales.",
    "/copyright",
  ),
  contentPolicy: createPageMetadata(
    "Content and Translation Policy",
    "Read Sea of Tales' principles for authorized content, translation, editorial review, and reader conduct.",
    "/content-policy",
  ),
} satisfies Record<string, PageMetadata>;

type PublicNovelResponse = {
  novel?: {
    title?: string | null;
    description?: string | null;
  } | null;
};

export function cleanMetadataText(value: string | null | undefined): string {
  return (value ?? "")
    .replace(/<(script|style)\b[^>]*>[\s\S]*?<\/\1>/gi, " ")
    .replace(/<[^>]*>/g, " ")
    .replace(/&nbsp;|&#160;/gi, " ")
    .replace(/&amp;/gi, "&")
    .replace(/&quot;/gi, '"')
    .replace(/&#39;|&apos;/gi, "'")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/\s+/g, " ")
    .replace(/\s+([.,!?;:])/g, "$1")
    .trim();
}

function concise(value: string, maximumLength: number): string {
  if (value.length <= maximumLength) return value;
  const shortened = value.slice(0, maximumLength - 1).replace(/\s+\S*$/, "").trim();
  return `${shortened || value.slice(0, maximumLength - 1).trim()}…`;
}

export async function createNovelMetadata(
  novelId: string,
  fetcher: typeof fetch = fetch,
  apiBaseUrl = backendApiBaseUrl(),
): Promise<PageMetadata> {
  const id = /^[1-9]\d*$/.test(novelId) && Number.isSafeInteger(Number(novelId)) ? novelId : null;
  const path = id ? `/novels/${id}` : "/novels";
  let title = "Novel";
  let description = "Explore novel details and available chapters on Sea of Tales.";

  if (id) {
    try {
      const response = await fetcher(`${apiBaseUrl.replace(/\/+$/, "")}/novels/${id}/public`, { cache: "no-store" });
      if (response.ok) {
        const data = await response.json() as PublicNovelResponse;
        const actualTitle = cleanMetadataText(data.novel?.title);
        if (actualTitle) title = actualTitle;
        const synopsis = cleanMetadataText(data.novel?.description);
        if (synopsis) description = concise(synopsis, 160);
        else description = `Explore ${title} and its available chapters on Sea of Tales.`;
      }
    } catch {
      // Metadata must not prevent a public novel route from rendering when the API is unavailable.
    }
  }

  return {
    title: { absolute: `${title} | Sea of Tales` },
    description,
    alternates: { canonical: canonicalUrl(path, canonicalSiteUrl()) },
  };
}

type ChapterAccessResponse = {
  outcome?: string;
  reader?: {
    novel?: { title?: string | null };
    chapter?: { chapterNumber?: string | null; title?: string | null };
  } | null;
};

export async function createChapterMetadata(
  novelId: string,
  chapterId: string,
  fetcher: typeof fetch = fetch,
  apiBaseUrl = backendApiBaseUrl(),
): Promise<PageMetadata & { robots?: { index: boolean; follow: boolean } }> {
  const validNovelId = /^[1-9]\d*$/.test(novelId) && Number.isSafeInteger(Number(novelId));
  const validChapterId = /^[1-9]\d*$/.test(chapterId) && Number.isSafeInteger(Number(chapterId));
  const path = validNovelId && validChapterId
    ? `/novels/${novelId}/chapters/${chapterId}`
    : "/novels";
  const canonical = canonicalUrl(path, canonicalSiteUrl());
  if (!validNovelId || !validChapterId) {
    return {
      title: { absolute: "Chapter | Sea of Tales" },
      description: "Read publicly available chapters on Sea of Tales.",
      alternates: { canonical },
      robots: { index: false, follow: false },
    };
  }

  try {
    const response = await fetcher(
      `${apiBaseUrl.replace(/\/+$/, "")}/novels/${novelId}/chapters/${chapterId}/access`,
      { cache: "no-store" },
    );
    if (response.ok) {
      const access = await response.json() as ChapterAccessResponse;
      const novelTitle = cleanMetadataText(access.reader?.novel?.title);
      const chapterTitle = cleanMetadataText(access.reader?.chapter?.title);
      const chapterNumber = cleanMetadataText(access.reader?.chapter?.chapterNumber);
      if (access.outcome === "READABLE" && novelTitle && chapterTitle) {
        return {
          title: { absolute: `${novelTitle} — Chapter ${chapterNumber || chapterId}: ${chapterTitle} | Sea of Tales` },
          description: `Read Chapter ${chapterNumber || chapterId}, “${chapterTitle}”, from ${novelTitle} on Sea of Tales.`,
          alternates: { canonical },
        };
      }
    }
  } catch {
    // If public access cannot be established, keep the route out of search indexes.
  }

  return {
    title: { absolute: "Chapter | Sea of Tales" },
    description: "Read publicly available chapters on Sea of Tales.",
    alternates: { canonical },
    robots: { index: false, follow: false },
  };
}
