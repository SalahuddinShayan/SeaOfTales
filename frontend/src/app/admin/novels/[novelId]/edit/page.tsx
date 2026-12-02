"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";
import AuthGate from "@/components/auth/AuthGate";
import {
  getAdminNovel,
  getNovelOptions,
  listAdminNovelAuthors,
  updateAdminNovel,
  type AdminAuthorOption,
  type AdminNovel,
  type NovelOptions,
} from "@/components/admin/novel-admin-api";

type NovelForm = {
  title: string;
  authorUsername: string;
  sourceLanguage: string;
  description: string;
  status: string;
};

function EditNovelForm() {
  const { novelId: rawNovelId } = useParams<{ novelId: string }>();
  const novelId = Number(rawNovelId);
  const [novel, setNovel] = useState<AdminNovel | null>(null);
  const [authors, setAuthors] = useState<AdminAuthorOption[]>([]);
  const [options, setOptions] = useState<NovelOptions>({ sourceLanguages: [], statuses: [] });
  const [form, setForm] = useState<NovelForm>({
    title: "", authorUsername: "", sourceLanguage: "", description: "", status: "",
  });
  const [coverImage, setCoverImage] = useState<File | null>(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    Promise.all([
      getAdminNovel(novelId, controller.signal),
      listAdminNovelAuthors(controller.signal),
      getNovelOptions(controller.signal),
    ]).then(([currentNovel, eligibleAuthors, novelOptions]) => {
      setNovel(currentNovel);
      setAuthors(eligibleAuthors);
      setOptions(novelOptions);
      setForm({
        title: currentNovel.title,
        authorUsername: currentNovel.authorUsername,
        sourceLanguage: currentNovel.sourceLanguage,
        description: currentNovel.description ?? "",
        status: currentNovel.status,
      });
    }).catch((reason: unknown) => {
      if (!controller.signal.aborted) {
        setError(reason instanceof Error ? reason.message : "Novel details could not be loaded.");
      }
    }).finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [novelId]);

  function setField<K extends keyof NovelForm>(field: K, value: NovelForm[K]) {
    setForm((current) => ({ ...current, [field]: value }));
    setError("");
    setMessage("");
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!form.title.trim()) {
      setError("Title is required.");
      return;
    }
    if (form.title.trim().length > 255) {
      setError("Title must be 255 characters or fewer.");
      return;
    }
    if (!form.authorUsername || !form.sourceLanguage || !form.status) {
      setError("Select an Author, source language, and status.");
      return;
    }

    const payload = new FormData();
    payload.append("title", form.title);
    payload.append("authorUsername", form.authorUsername);
    payload.append("sourceLanguage", form.sourceLanguage);
    payload.append("description", form.description);
    payload.append("status", form.status);
    if (coverImage) payload.append("coverImage", coverImage);

    setSubmitting(true);
    setError("");
    setMessage("");
    try {
      const updated = await updateAdminNovel(novelId, payload);
      setNovel(updated);
      setForm({
        title: updated.title,
        authorUsername: updated.authorUsername,
        sourceLanguage: updated.sourceLanguage,
        description: updated.description ?? "",
        status: updated.status,
      });
      setCoverImage(null);
      setMessage("Novel updated successfully.");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Novel could not be updated.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="min-h-screen bg-[#07141c] px-4 py-8 text-white sm:px-8 lg:px-12">
      <div className="mx-auto max-w-4xl">
        <Link href="/admin/novels" className="text-sm text-white/70 underline decoration-white/25 underline-offset-4 hover:text-white">← Back to novels</Link>
        <header className="mt-8">
          <p className="text-xs font-semibold tracking-[0.24em] text-cyan-100/75">CONTENT MANAGEMENT</p>
          <h1 className="mt-3 text-3xl font-semibold tracking-tight sm:text-4xl">Edit novel</h1>
          {novel && <p className="mt-2 text-sm text-white/65">Novel #{novel.id}</p>}
        </header>

        {loading && <p className="mt-6 rounded-xl border border-white/15 bg-black/20 p-5 text-sm text-white/70" role="status">Loading novel details…</p>}
        {!loading && error && !novel && <div className="mt-6 rounded-xl border border-red-200/25 bg-red-950/30 p-5 text-sm text-red-100" role="alert">{error}</div>}
        {!loading && novel && <section className="mt-6 rounded-3xl border border-white/20 bg-black/25 p-5 sm:p-8">
          <form onSubmit={(event) => void submit(event)} className="grid gap-5 sm:grid-cols-2">
            <p className="text-xs text-white/60 sm:col-span-2">Fields marked <span className="font-semibold text-rose-300">*</span> are required.</p>
            <label className="text-sm text-white/85 sm:col-span-2">Title <span aria-hidden="true" className="font-semibold text-rose-300">*</span>
              <input required maxLength={255} value={form.title} onChange={(event) => setField("title", event.target.value)} className="mt-2 w-full rounded-xl border border-white/20 bg-black/25 px-4 py-3 text-white outline-none focus:border-cyan-100/70" />
            </label>
            <label className="text-sm text-white/85">Author <span aria-hidden="true" className="font-semibold text-rose-300">*</span>
              <select required value={form.authorUsername} onChange={(event) => setField("authorUsername", event.target.value)} className="mt-2 w-full rounded-xl border border-white/20 bg-[#07141c] px-4 py-3 text-white outline-none focus:border-cyan-100/70">
                <option value="" disabled>Select an Author</option>
                {authors.map((author) => <option key={author.username} value={author.username} disabled={!author.enabled && author.username.toLowerCase() !== novel.authorUsername.toLowerCase()}>{author.username}{author.enabled ? "" : " (disabled account)"}</option>)}
              </select>
            </label>
            <label className="text-sm text-white/85">Source language <span aria-hidden="true" className="font-semibold text-rose-300">*</span>
              <select required value={form.sourceLanguage} onChange={(event) => setField("sourceLanguage", event.target.value)} className="mt-2 w-full rounded-xl border border-white/20 bg-[#07141c] px-4 py-3 text-white outline-none focus:border-cyan-100/70">
                {options.sourceLanguages.map((language) => <option key={language} value={language}>{language}</option>)}
              </select>
            </label>
            <label className="text-sm text-white/85">Novel status <span aria-hidden="true" className="font-semibold text-rose-300">*</span>
              <select required value={form.status} onChange={(event) => setField("status", event.target.value)} className="mt-2 w-full rounded-xl border border-white/20 bg-[#07141c] px-4 py-3 text-white outline-none focus:border-cyan-100/70">
                {options.statuses.map((status) => <option key={status} value={status}>{status}</option>)}
              </select>
            </label>
            <label className="text-sm text-white/85 sm:col-span-2">Description
              <textarea rows={6} value={form.description} onChange={(event) => setField("description", event.target.value)} className="mt-2 w-full resize-y rounded-xl border border-white/20 bg-black/25 px-4 py-3 text-white outline-none focus:border-cyan-100/70" />
            </label>
            <label className="text-sm text-white/85 sm:col-span-2">Replace cover image
              <input type="file" accept="image/*" onChange={(event) => setCoverImage(event.target.files?.[0] ?? null)} className="mt-2 block w-full rounded-xl border border-dashed border-white/30 bg-black/20 px-4 py-3 text-sm text-white/75 file:mr-3 file:rounded-lg file:border-0 file:bg-white/15 file:px-3 file:py-1.5 file:text-white" />
              {novel.coverUrl && <a href={novel.coverUrl} target="_blank" rel="noreferrer" className="mt-2 inline-block text-xs text-cyan-100/80 underline">View current cover</a>}
              <span className="mt-1 block text-xs text-white/55">Leave empty to keep the current cover.</span>
            </label>
            {error && <p className="sm:col-span-2" role="alert">{error}</p>}
            {message && <p className="sm:col-span-2 text-emerald-100" role="status">{message}</p>}
            <div className="flex flex-wrap gap-3 border-t border-white/15 pt-5 sm:col-span-2">
              <button type="submit" disabled={submitting || loading} className="rounded-full bg-white px-6 py-3 text-sm font-semibold text-[#07141c] transition hover:bg-cyan-50 disabled:cursor-not-allowed disabled:opacity-60">{submitting ? "Saving…" : "Save changes"}</button>
              <Link href="/admin/novels" className="rounded-full border border-white/25 px-6 py-3 text-sm text-white/85 hover:bg-white/10">Cancel</Link>
            </div>
          </form>
        </section>}
      </div>
    </main>
  );
}

export default function AdminEditNovelPage() {
  return <AuthGate mode="admin"><EditNovelForm /></AuthGate>;
}
