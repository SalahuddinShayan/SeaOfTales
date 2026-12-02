"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import AuthGate from "@/components/auth/AuthGate";
import { getPerson, type PeopleUserDetails } from "@/components/admin/people-api";

const CONTRIBUTION_PAGE_SIZE = 20;

function dateLabel(value: string | null) {
  if (!value) return "Unavailable";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Unavailable" : new Intl.DateTimeFormat(undefined, { dateStyle: "medium", timeStyle: "short" }).format(date);
}

function PersonDetails() {
  const params = useParams<{ userId: string }>();
  const userId = Number(params.userId);
  const [person, setPerson] = useState<PeopleUserDetails | null>(null);
  const [contributionPage, setContributionPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const isLoading = loading || (person !== null && person.id !== userId);

  useEffect(() => {
    const controller = new AbortController();
    getPerson(userId, contributionPage, CONTRIBUTION_PAGE_SIZE, controller.signal)
      .then(setPerson)
      .catch((reason: unknown) => {
        if (!controller.signal.aborted) setError(reason instanceof Error ? reason.message : "Account details could not be loaded.");
      })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [userId, contributionPage]);

  function changeContributionPage(nextPage: number) {
    setLoading(true);
    setError("");
    setContributionPage(nextPage);
  }

  return (
    <main className="min-h-screen bg-[#07141c] px-4 py-8 text-white sm:px-8 lg:px-12">
      <div className="mx-auto max-w-5xl">
        <Link href="/admin/people" className="text-sm text-white/70 underline decoration-white/25 underline-offset-4 hover:text-white">← Back to People</Link>
        {isLoading && <p className="mt-8 text-sm text-white/70" role="status">Loading account…</p>}
        {!isLoading && error && <p className="mt-8 rounded-xl border border-red-200/25 bg-red-950/30 p-4 text-sm text-red-100" role="alert">{error}</p>}
        {!isLoading && person && person.id === userId && <>
          <header className="mt-7">
            <p className="text-xs font-semibold tracking-[0.24em] text-cyan-100/75">ACCOUNT DETAILS · ID {person.id}</p>
            <h1 className="mt-3 break-words text-3xl font-semibold tracking-tight sm:text-4xl">{person.username}</h1>
          </header>
          <section className="mt-6 rounded-2xl border border-white/15 bg-black/20 p-5 sm:p-7" aria-label="Account information">
            <dl className="grid gap-5 sm:grid-cols-2">
              <div><dt className="text-xs uppercase tracking-wide text-white/55">Email</dt><dd className="mt-1 break-all">{person.email}</dd></div>
              <div><dt className="text-xs uppercase tracking-wide text-white/55">Role</dt><dd className="mt-1">{person.role}</dd></div>
              <div><dt className="text-xs uppercase tracking-wide text-white/55">Account status</dt><dd className="mt-1">{person.enabled ? "Enabled" : "Disabled"}</dd></div>
              <div><dt className="text-xs uppercase tracking-wide text-white/55">Preferred language</dt><dd className="mt-1">{person.preferredLanguage ?? "Not set"}</dd></div>
              <div><dt className="text-xs uppercase tracking-wide text-white/55">Created</dt><dd className="mt-1">{dateLabel(person.createdAt)}</dd></div>
              <div><dt className="text-xs uppercase tracking-wide text-white/55">Updated</dt><dd className="mt-1">{dateLabel(person.updatedAt)}</dd></div>
              <div><dt className="text-xs uppercase tracking-wide text-white/55">Last login</dt><dd className="mt-1">{dateLabel(person.lastLogin)}</dd></div>
            </dl>
            <p className="mt-5 border-t border-white/10 pt-4 text-xs leading-5 text-white/55">Last login is shown only when a value is present. The current login flow does not update this timestamp, so it may not reflect recent activity.</p>
          </section>

          {person.authorDetails && <section className="mt-8" aria-labelledby="author-info-heading">
            <h2 id="author-info-heading" className="text-2xl font-semibold">Author information</h2>
            <p className="mt-2 text-sm leading-6 text-white/60">Submissions below are associated through novels currently assigned to this username. The platform does not retain the original submitter ID across reassignment.</p>

            <section className="mt-5 rounded-2xl border border-white/15 bg-black/20 p-5 sm:p-6" aria-labelledby="assigned-novels-heading">
              <h3 id="assigned-novels-heading" className="text-lg font-semibold">Currently assigned novels</h3>
              {person.authorDetails.assignedNovels.length === 0 ? <p className="mt-3 text-sm text-white/65">No novels are currently assigned to this Author.</p> :
                <div className="mt-3 divide-y divide-white/10">{person.authorDetails.assignedNovels.map((novel) => <article key={novel.id} className="flex flex-wrap items-start justify-between gap-2 py-3 first:pt-0 last:pb-0">
                  <div><h4 className="font-medium">{novel.title}</h4><p className="mt-1 text-xs text-white/55">{novel.sourceLanguage} · {novel.status} · {novel.chapterCount} chapters</p></div>
                  <p className="text-xs text-white/55">Latest chapter activity: {dateLabel(novel.latestChapterActivityAt)}</p>
                </article>)}</div>}
            </section>

            <section className="mt-5 overflow-hidden rounded-2xl border border-white/15 bg-black/20" aria-labelledby="contributions-heading">
              <div className="border-b border-white/10 p-5 sm:px-6"><h3 id="contributions-heading" className="text-lg font-semibold">Author chapter submissions</h3><p className="mt-1 text-sm text-white/60">Only chapters with source origin AUTHOR_SUBMISSION are included.</p></div>
              {person.authorDetails.contributions.content.length === 0 ? <p className="p-5 text-sm text-white/65">No Author-origin submissions for currently assigned novels.</p> : <>
                <div className="divide-y divide-white/10">{person.authorDetails.contributions.content.map((item) => <article key={item.chapterId} className="grid gap-2 p-5 sm:grid-cols-[1fr_auto] sm:items-center">
                  <div><p className="text-xs text-cyan-100/65">{item.novelTitle} · Chapter {item.chapterNumber}</p><h4 className="mt-1 font-medium">{item.originalTitle}</h4><p className="mt-1 text-xs text-white/55">Workflow: {item.workflowState}</p></div>
                  <div className="text-xs text-white/55 sm:text-right"><p>Submitted: {dateLabel(item.submittedAt)}</p><p className="mt-1">Updated: {dateLabel(item.updatedAt)}</p></div>
                </article>)}</div>
                {person.authorDetails.contributions.totalPages > 1 && <nav aria-label="Author contribution pages" className="flex items-center justify-end gap-3 border-t border-white/10 p-4 text-sm text-white/70">
                  <button type="button" disabled={contributionPage === 0} onClick={() => changeContributionPage(contributionPage - 1)} className="rounded-full border border-white/20 px-3 py-1.5 disabled:opacity-40">Previous</button>
                  <span>Page {person.authorDetails.contributions.page + 1} of {person.authorDetails.contributions.totalPages}</span>
                  <button type="button" disabled={contributionPage + 1 >= person.authorDetails.contributions.totalPages} onClick={() => changeContributionPage(contributionPage + 1)} className="rounded-full border border-white/20 px-3 py-1.5 disabled:opacity-40">Next</button>
                </nav>}
              </>}
            </section>
          </section>}
        </>}
      </div>
    </main>
  );
}

export default function AdminPersonDetailsPage() {
  return <AuthGate mode="admin"><PersonDetails /></AuthGate>;
}
