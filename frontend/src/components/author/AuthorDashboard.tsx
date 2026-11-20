"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useCallback, useEffect, useMemo, useState } from "react";
import { useAuth } from "@/components/auth/AuthProvider";
import SiteFooter from "@/components/site/SiteFooter";
import SiteNavbar from "@/components/site/SiteNavbar";
import {
  authorPortalCopy,
  displayAuthorPortalNovelTitle,
  formatAuthorChapterSubmissionSuccess,
  localizedDate,
  localizedNovelStatus,
  localizedSourceLanguage,
  localizedStatus,
} from "@/lib/author-portal-copy";

type AuthorNovel = {
  id: number;
  title: string;
  sourceLanguage: string;
  status: string;
  chapterCount: number;
  latestChapterActivityAt: string | null;
};

type ChapterProgress = {
  id: number;
  novelId: number;
  chapterNumber: string;
  originalTitle: string;
  editorialState: string;
  accessState: string | null;
  temporarilyUnavailable: boolean | null;
  submittedAt: string;
  updatedAt: string;
};

type ChapterPage = {
  content: ChapterProgress[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

type NovelProgressState = ChapterPage & { loading: boolean; error: boolean; loaded: boolean };

export default function AuthorDashboard() {
  const { user } = useAuth();
  const searchParams = useSearchParams();
  const language = user?.preferredLanguage ?? "ENGLISH";
  const copy = useMemo(() => authorPortalCopy(language), [language]);
  const submittedChapter = searchParams.get("submitted");
  const [novels, setNovels] = useState<AuthorNovel[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [retry, setRetry] = useState(0);
  const [expandedNovelId, setExpandedNovelId] = useState<number | null>(null);
  const [progressByNovel, setProgressByNovel] = useState<Record<number, NovelProgressState>>({});

  useEffect(() => {
    const controller = new AbortController();
    fetch("/api/author/novels", { credentials: "same-origin", cache: "no-store", signal: controller.signal })
      .then(async (response) => {
        if (!response.ok) throw new Error();
        return response.json() as Promise<AuthorNovel[]>;
      })
      .then(setNovels)
      .catch((reason: unknown) => {
        if (!(reason instanceof Error && reason.name === "AbortError")) setError(true);
      })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [retry]);

  const loadChapters = useCallback(async (novelId: number, page: number, append: boolean) => {
    setProgressByNovel((current) => ({
      ...current,
      [novelId]: {
        content: current[novelId]?.content ?? [], page: current[novelId]?.page ?? 0,
        size: current[novelId]?.size ?? 20, totalElements: current[novelId]?.totalElements ?? 0,
        totalPages: current[novelId]?.totalPages ?? 0, loaded: current[novelId]?.loaded ?? false,
        error: false, loading: true,
      },
    }));
    try {
      const response = await fetch(`/api/author/novels/${novelId}/chapters?page=${page}&size=20`, {
        credentials: "same-origin", cache: "no-store",
      });
      if (!response.ok) throw new Error();
      const result = await response.json() as ChapterPage;
      setProgressByNovel((current) => ({
        ...current,
        [novelId]: {
          ...result,
          content: append ? [...(current[novelId]?.content ?? []), ...result.content] : result.content,
          loading: false, error: false, loaded: true,
        },
      }));
    } catch {
      setProgressByNovel((current) => ({
        ...current,
        [novelId]: { ...current[novelId], content: current[novelId]?.content ?? [], page,
          size: current[novelId]?.size ?? 20, totalElements: current[novelId]?.totalElements ?? 0,
          totalPages: current[novelId]?.totalPages ?? 0, loading: false, error: true,
          loaded: current[novelId]?.loaded ?? false },
      }));
    }
  }, []);

  async function toggleNovel(novelId: number) {
    if (expandedNovelId === novelId) {
      setExpandedNovelId(null);
      return;
    }
    setExpandedNovelId(novelId);
    const progress = progressByNovel[novelId];
    if (!progress?.loaded && !progress?.loading) await loadChapters(novelId, 0, false);
  }

  return (
    <div className="min-h-screen">
      <SiteNavbar />
      <main className="home-section home-section--popular author-portal-page">
        <header className="author-portal-heading">
          <div>
            <p className="home-eyebrow">{copy.nav}</p>
            <h1>{copy.dashboard}</h1>
            <p className="author-portal-muted">{copy.dashboardIntro}</p>
          </div>
          <Link className="author-portal-button" href="/author/chapters/new">{copy.submitChapter}</Link>
        </header>

        {submittedChapter && submittedChapter.length <= 100 && (
          <p className="author-portal-success" role="status">{formatAuthorChapterSubmissionSuccess(submittedChapter, language)}</p>
        )}
        <section aria-labelledby="author-novels-heading">
          <h2 id="author-novels-heading" className="author-portal-section-title">{copy.assignedNovels}</h2>
          {loading && <p className="author-portal-feedback" role="status">{copy.loading}</p>}
          {error && <div className="author-portal-feedback" role="alert"><p>{copy.loadError}</p><button type="button" className="author-portal-link-button" onClick={() => { setLoading(true); setError(false); setRetry((value) => value + 1); }}>{copy.retry}</button></div>}
          {!loading && !error && novels.length === 0 && <p className="author-portal-feedback">{copy.noNovels}</p>}
          <div className="author-portal-novels">
            {novels.map((novel) => {
              const progress = progressByNovel[novel.id];
              const expanded = expandedNovelId === novel.id;
              return (
                <article className="author-portal-novel" key={novel.id} id={`novel-${novel.id}`}>
                  <div className="author-portal-novel__header">
                    <div>
                      <h3>{displayAuthorPortalNovelTitle(novel.title)}</h3>
                          <p className="author-portal-muted">{localizedSourceLanguage(novel.sourceLanguage, language)} · {localizedNovelStatus(novel.status, language)}</p>
                    </div>
                    <Link className="author-portal-text-link" href="/author/chapters/new">{copy.submitChapter}</Link>
                  </div>
                  <div className="author-portal-novel__meta">
                    <span>{copy.chapterCount.replace("{count}", String(novel.chapterCount))}</span>
                    <span>{copy.lastActivity}: {localizedDate(novel.latestChapterActivityAt, language)}</span>
                  </div>
                  <button className="author-portal-link-button" type="button" onClick={() => void toggleNovel(novel.id)} aria-expanded={expanded}>
                    {expanded ? copy.hideChapters : copy.viewChapters}
                  </button>
                  {expanded && <div className="author-portal-chapters">
                    <h4>{copy.chapters}</h4>
                    {progress?.loading && <p role="status">{copy.loading}</p>}
                    {progress?.error && <div role="alert"><p>{copy.loadError}</p><button className="author-portal-link-button" type="button" onClick={() => void loadChapters(novel.id, progress.page, false)}>{copy.retry}</button></div>}
                    {progress?.loaded && progress.content.length === 0 && <p>{copy.noChapters}</p>}
                    {progress?.content.map((chapter) => (
                      <div className="author-portal-chapter" key={chapter.id}>
                        <div>
                          <h5>{chapter.chapterNumber}. {chapter.originalTitle}</h5>
                          <p>{copy.submittedAt}: {localizedDate(chapter.submittedAt, language)}</p>
                        </div>
                        <div className="author-portal-chapter__status">
                          <span><small>{copy.editorialProgress}</small>{localizedStatus(chapter.editorialState, language)}</span>
                          <span><small>{copy.publicationStatus}</small>{localizedStatus(chapter.accessState, language)}</span>
                          {chapter.temporarilyUnavailable && <span className="author-portal-unavailable">{copy.temporarilyUnavailable}</span>}
                        </div>
                      </div>
                    ))}
                    {progress && progress.page + 1 < progress.totalPages && (
                      <button className="author-portal-link-button" type="button" disabled={progress.loading}
                        onClick={() => void loadChapters(novel.id, progress.page + 1, true)}>{copy.loadMore}</button>
                    )}
                  </div>}
                </article>
              );
            })}
          </div>
        </section>
      </main>
      <SiteFooter />
    </div>
  );
}
