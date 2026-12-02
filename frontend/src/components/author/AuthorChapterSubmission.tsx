"use client";
import { apiFetch as fetch } from "@/lib/api-fetch.mjs";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useMemo, useState, type FormEvent } from "react";
import { useAuth } from "@/components/auth/AuthProvider";
import SiteFooter from "@/components/site/SiteFooter";
import SiteNavbar from "@/components/site/SiteNavbar";
import {
  AUTHOR_CHAPTER_CONTENT_MAX_LENGTH,
  acceptAuthorChapterContentInput,
  authorPortalCopy,
  displayAuthorPortalNovelTitle,
  isAuthorChapterContentTooLong,
  localizedAuthorChapterFieldError,
  validateAuthorChapterSubmission,
  type AuthorChapterSubmissionErrors,
} from "@/lib/author-portal-copy";

type AuthorNovel = { id: number; title: string; sourceLanguage: string; status: string };
type SubmissionForm = { novelId: string; chapterNumber: string; title: string; content: string; translationInstructions: string };

export default function AuthorChapterSubmission() {
  const router = useRouter();
  const { user } = useAuth();
  const language = user?.preferredLanguage ?? "ENGLISH";
  const copy = useMemo(() => authorPortalCopy(language), [language]);
  const [novels, setNovels] = useState<AuthorNovel[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState(false);
  const [retry, setRetry] = useState(0);
  const [form, setForm] = useState<SubmissionForm>({ novelId: "", chapterNumber: "", title: "", content: "", translationInstructions: "" });
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState<AuthorChapterSubmissionErrors>({});
  const [sourceContentLimitExceeded, setSourceContentLimitExceeded] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    fetch("/api/author/novels", { credentials: "same-origin", cache: "no-store", signal: controller.signal })
      .then(async (response) => {
        if (!response.ok) throw new Error();
        return response.json() as Promise<AuthorNovel[]>;
      })
      .then((items) => {
        setNovels(items);
        setForm((current) => ({ ...current, novelId: current.novelId || String(items[0]?.id ?? "") }));
        setLoading(false);
      })
      .catch((reason: unknown) => {
        if (!(reason instanceof Error && reason.name === "AbortError")) {
          setLoadError(true);
          setLoading(false);
        }
      })
    return () => controller.abort();
  }, [retry]);

  function updateField<K extends keyof SubmissionForm>(field: K, value: SubmissionForm[K]) {
    setForm((current) => ({ ...current, [field]: value }));
    setFieldErrors((current) => ({ ...current, [field]: undefined }));
    setError("");
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    const validationErrors = validateAuthorChapterSubmission(form, language, sourceContentLimitExceeded);
    setFieldErrors(validationErrors);
    if (Object.keys(validationErrors).length > 0 || submitting) return;
    setSubmitting(true);
    try {
      const response = await fetch(`/api/author/novels/${encodeURIComponent(form.novelId)}/chapters`, {
        method: "POST",
        credentials: "same-origin",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          chapterNumber: form.chapterNumber,
          title: form.title,
          content: form.content,
          translationInstructions: form.translationInstructions,
        }),
      });
      const result = await response.json().catch(() => null) as {
        chapterId?: number;
        chapterNumber?: string;
        code?: string;
        field?: string;
        reason?: string;
      } | null;
      if (!response.ok || !result || !Number.isSafeInteger(result.chapterId)
        || typeof result.chapterNumber !== "string" || !result.chapterNumber.trim()) {
        if (result?.code === "duplicate_chapter") {
          setError(copy.duplicateChapter);
        } else if (result?.code === "invalid_submission" && result.field) {
          setFieldErrors({
            [result.field as keyof SubmissionForm]: localizedAuthorChapterFieldError(
              result.field,
              result.reason ?? "invalid",
              language,
            ),
          });
        } else {
          setError(copy.submissionError);
        }
        return;
      }
      router.replace(`/author?submitted=${encodeURIComponent(result.chapterNumber)}`);
    } catch {
      setError(copy.submissionError);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="min-h-screen">
      <SiteNavbar />
      <main className="home-section home-section--popular author-portal-page author-portal-form-page">
        <header className="author-portal-heading">
          <div>
            <p className="home-eyebrow">{copy.nav}</p>
            <h1>{copy.submissionTitle}</h1>
            <p className="author-portal-muted">{copy.submissionIntro}</p>
          </div>
          <Link className="author-portal-text-link" href="/author">{copy.returnDashboard}</Link>
        </header>

        {loading && <p className="author-portal-feedback" role="status">{copy.loading}</p>}
        {loadError && <div className="author-portal-feedback" role="alert"><p>{copy.loadError}</p><button className="author-portal-link-button" type="button" onClick={() => { setLoading(true); setLoadError(false); setRetry((value) => value + 1); }}>{copy.retry}</button></div>}
        {!loading && !loadError && novels.length === 0 && <div className="author-portal-feedback"><p>{copy.noNovels}</p><Link className="author-portal-text-link" href="/author">{copy.returnDashboard}</Link></div>}
        {!loading && !loadError && novels.length > 0 && <form className="author-portal-form" onSubmit={submit} noValidate>
          <label htmlFor="author-novel">{copy.chooseNovel} <span aria-hidden="true">*</span><span className="sr-only"> {copy.required}</span>
            <select id="author-novel" required value={form.novelId} disabled={submitting}
              aria-invalid={!!fieldErrors.novelId} aria-describedby={fieldErrors.novelId ? "author-novel-error" : undefined}
              onChange={(event) => updateField("novelId", event.target.value)}>
              {novels.map((novel) => <option key={novel.id} value={novel.id}>{displayAuthorPortalNovelTitle(novel.title)}</option>)}
            </select>
            {fieldErrors.novelId && <span id="author-novel-error" className="author-portal-error" role="alert">{fieldErrors.novelId}</span>}
          </label>
          <div className="author-portal-form__row">
            <label htmlFor="chapter-number">{copy.chapterNumber} <span aria-hidden="true">*</span><span className="sr-only"> {copy.required}</span>
              <input id="chapter-number" required maxLength={100} value={form.chapterNumber} disabled={submitting}
                aria-invalid={!!fieldErrors.chapterNumber} aria-describedby={fieldErrors.chapterNumber ? "chapter-number-error" : undefined}
                onChange={(event) => updateField("chapterNumber", event.target.value)} />
              {fieldErrors.chapterNumber && <span id="chapter-number-error" className="author-portal-error" role="alert">{fieldErrors.chapterNumber}</span>}
            </label>
            <label htmlFor="chapter-title">{copy.originalTitle} <span aria-hidden="true">*</span><span className="sr-only"> {copy.required}</span>
              <input id="chapter-title" required maxLength={255} value={form.title} disabled={submitting}
                aria-invalid={!!fieldErrors.title} aria-describedby={fieldErrors.title ? "chapter-title-error" : undefined}
                onChange={(event) => updateField("title", event.target.value)} />
              {fieldErrors.title && <span id="chapter-title-error" className="author-portal-error" role="alert">{fieldErrors.title}</span>}
            </label>
          </div>
          <label htmlFor="chapter-content">{copy.sourceContent} <span aria-hidden="true">*</span><span className="sr-only"> {copy.required}</span>
            <textarea id="chapter-content" required rows={18} value={form.content} disabled={submitting}
              aria-invalid={!!fieldErrors.content || sourceContentLimitExceeded || isAuthorChapterContentTooLong(form.content)}
              aria-describedby={fieldErrors.content || sourceContentLimitExceeded || isAuthorChapterContentTooLong(form.content) ? "chapter-content-error" : undefined}
              onChange={(event) => {
                const next = acceptAuthorChapterContentInput(form.content, event.currentTarget.value);
                setSourceContentLimitExceeded(next.rejected);
                if (next.rejected) return;
                updateField("content", next.content);
              }} />
            <small>{copy.characterCount.replace("{count}", String(form.content.length))} / {AUTHOR_CHAPTER_CONTENT_MAX_LENGTH.toLocaleString(copy.locale)}</small>
            {(fieldErrors.content || sourceContentLimitExceeded || isAuthorChapterContentTooLong(form.content)) && (
              <span id="chapter-content-error" className="author-portal-error" role="alert">{fieldErrors.content || copy.invalidSourceContent}</span>
            )}
          </label>
          <label htmlFor="translation-instructions">{copy.translationInstructions} <span>({copy.optional})</span>
            <textarea id="translation-instructions" rows={4} maxLength={4000} value={form.translationInstructions} disabled={submitting}
              aria-invalid={!!fieldErrors.translationInstructions}
              aria-describedby={fieldErrors.translationInstructions ? "translation-instructions-error" : undefined}
              onChange={(event) => updateField("translationInstructions", event.target.value)} />
            <small>{copy.characterCount.replace("{count}", String(form.translationInstructions.length))} / 4,000</small>
            {fieldErrors.translationInstructions && <span id="translation-instructions-error" className="author-portal-error" role="alert">{fieldErrors.translationInstructions}</span>}
          </label>
          {error && <p className="author-portal-error" role="alert">{error}</p>}
          <button className="author-portal-button" type="submit" disabled={submitting || loading}>
            {submitting ? copy.submitting : copy.submit}
          </button>
        </form>}
      </main>
      <SiteFooter />
    </div>
  );
}
