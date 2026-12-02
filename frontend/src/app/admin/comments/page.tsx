"use client";

import { useEffect, useState } from "react";
import AuthGate from "@/components/auth/AuthGate";
import { listAdminComments, type AdminCommentPage } from "@/components/admin/comments-api";

const PAGE_SIZE = 20;

function formatDate(value: string | null) {
  if (!value) return "Unavailable";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Unavailable" : new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(date);
}

function AdminCommentsBrowser() {
  const [page, setPage] = useState(0);
  const [data, setData] = useState<AdminCommentPage | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    listAdminComments(page, PAGE_SIZE, controller.signal)
      .then((result) => {
        const lastPage = Math.max(0, result.totalPages - 1);
        if (page > lastPage) {
          setData(result);
          setLoading(true);
          setPage(lastPage);
          return;
        }
        setData(result);
        setError("");
      })
      .catch((reason: unknown) => {
        if (!controller.signal.aborted) setError(reason instanceof Error ? reason.message : "Comments could not be loaded.");
      })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [page, retry]);

  function changePage(nextPage: number) {
    setLoading(true);
    setError("");
    setPage(nextPage);
  }

  return (
    <main className="min-h-screen bg-[#07141c] px-4 py-8 text-white sm:px-8 lg:px-12">
      <div className="mx-auto max-w-7xl">
        <header>
          <p className="text-xs font-semibold tracking-[0.24em] text-cyan-100/75">ADMINISTRATION</p>
          <h1 className="mt-3 text-3xl font-semibold tracking-tight sm:text-4xl">Comments</h1>
          <p className="mt-3 max-w-2xl text-sm leading-6 text-white/70">Browse comments and replies across novels and chapters. This page is for inspection only.</p>
        </header>

        <section className="mt-6 overflow-hidden rounded-2xl border border-white/15 bg-black/20" aria-label="Platform comments">
          {data && <p className="border-b border-white/10 px-5 py-4 text-sm text-white/65">{data.totalElements} {data.totalElements === 1 ? "comment" : "comments"}</p>}
          {loading && <p className="p-6 text-sm text-white/70" role="status">Loading comments…</p>}
          {!loading && error && <div className="p-6" role="alert"><p className="text-sm text-red-100">{error}</p><button type="button" onClick={() => { setLoading(true); setError(""); setRetry((value) => value + 1); }} className="mt-3 text-sm underline">Try again</button></div>}
          {!loading && !error && data?.content.length === 0 && <p className="p-6 text-sm text-white/70">No comments have been recorded.</p>}
          {!loading && !error && data && data.content.length > 0 && (
            <ol className="divide-y divide-white/10">
              {data.content.map((comment) => (
                <li key={comment.id} className="grid gap-3 p-5 sm:grid-cols-[minmax(0,1fr)_minmax(12rem,0.7fr)] sm:p-6">
                  <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="rounded-full border border-white/20 px-2.5 py-1 text-xs text-white/80">{comment.reply ? "Reply" : "Comment"}</span>
                      <span className="rounded-full border border-cyan-100/25 px-2.5 py-1 text-xs text-cyan-50/80">{comment.targetType === "NOVEL" ? "Novel" : "Chapter"}</span>
                      <span className="text-xs text-white/50">Comment #{comment.id}</span>
                    </div>
                    <p className="mt-3 whitespace-pre-wrap break-words text-sm leading-6">{comment.body}</p>
                    {comment.reply && <div className="mt-3 rounded-lg border-l-2 border-cyan-100/35 bg-white/5 px-3 py-2 text-sm text-white/70">
                      <p className="text-xs font-semibold uppercase tracking-wide text-white/50">Reply to comment #{comment.parentCommentId}</p>
                      {comment.parentContext
                        ? <p className="mt-1 break-words">{comment.parentContext.authorUsername ?? "Unavailable"}: {comment.parentContext.body}</p>
                        : <p className="mt-1">Parent comment context unavailable.</p>}
                    </div>}
                  </div>
                  <dl className="grid min-w-0 content-start gap-x-4 gap-y-2 text-sm sm:grid-cols-2">
                    <div className="min-w-0"><dt className="text-xs text-white/50">Author</dt><dd className="break-words">{comment.authorUsername ?? "Unavailable"}</dd></div>
                    <div className="min-w-0"><dt className="text-xs text-white/50">Target</dt><dd className="break-words">{comment.targetTitle ?? "Title unavailable"}</dd></div>
                    {comment.targetType === "CHAPTER" && <>
                      <div className="min-w-0"><dt className="text-xs text-white/50">Novel</dt><dd className="break-words">{comment.novelTitle ?? "Unavailable"}</dd></div>
                      <div><dt className="text-xs text-white/50">Chapter number</dt><dd>{comment.chapterNumber ?? "Unavailable"}</dd></div>
                    </>}
                    <div><dt className="text-xs text-white/50">Target ID</dt><dd>{comment.targetId}</dd></div>
                    <div><dt className="text-xs text-white/50">Created</dt><dd><time dateTime={comment.createdAt}>{formatDate(comment.createdAt)}</time></dd></div>
                    {comment.editedAt && <div><dt className="text-xs text-white/50">Last edited</dt><dd><time dateTime={comment.editedAt}>{formatDate(comment.editedAt)}</time></dd></div>}
                  </dl>
                </li>
              ))}
            </ol>
          )}
          {data && data.totalPages > 1 && <nav className="flex items-center justify-between gap-3 border-t border-white/10 px-5 py-4" aria-label="Comment pages">
            <button type="button" disabled={loading || page <= 0} onClick={() => changePage(page - 1)} className="rounded border border-white/25 px-3 py-2 text-sm disabled:opacity-40">Previous</button>
            <span className="text-sm text-white/65">Page {data.page + 1} of {data.totalPages}</span>
            <button type="button" disabled={loading || page + 1 >= data.totalPages} onClick={() => changePage(page + 1)} className="rounded border border-white/25 px-3 py-2 text-sm disabled:opacity-40">Next</button>
          </nav>}
        </section>
      </div>
    </main>
  );
}

export default function AdminCommentsPage() {
  return <AuthGate mode="admin"><AdminCommentsBrowser /></AuthGate>;
}
