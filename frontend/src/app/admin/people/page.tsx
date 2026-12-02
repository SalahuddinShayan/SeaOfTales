"use client";

import Link from "next/link";
import { useEffect, useState, type FormEvent } from "react";
import AuthGate from "@/components/auth/AuthGate";
import { listPeople, type PeoplePage, type PeopleUser } from "@/components/admin/people-api";

const PAGE_SIZE = 20;

function dateLabel(value: string | null) {
  if (!value) return "Unavailable";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Unavailable" : new Intl.DateTimeFormat(undefined, { dateStyle: "medium" }).format(date);
}

function PeopleDirectory() {
  const [searchInput, setSearchInput] = useState("");
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PeoplePage<PeopleUser> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    listPeople(search, page, PAGE_SIZE, controller.signal)
      .then(setData)
      .catch((reason: unknown) => {
        if (!controller.signal.aborted) {
          setError(reason instanceof Error ? reason.message : "People could not be loaded.");
        }
      })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [search, page, retry]);

  function submitSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setLoading(true);
    setError("");
    setPage(0);
    setSearch(searchInput.trim());
    setRetry((value) => value + 1);
  }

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
          <h1 className="mt-3 text-3xl font-semibold tracking-tight sm:text-4xl">People</h1>
          <p className="mt-3 max-w-2xl text-sm leading-6 text-white/70">Inspect registered accounts and current Author assignments.</p>
        </header>

        <form onSubmit={submitSearch} className="mt-7 flex flex-col gap-3 rounded-2xl border border-white/15 bg-black/20 p-4 sm:flex-row sm:items-end">
          <label className="min-w-0 flex-1 text-sm text-white/80" htmlFor="people-search">
            Search username or email
            <input id="people-search" type="search" maxLength={100} value={searchInput}
              onChange={(event) => setSearchInput(event.target.value)}
              className="mt-2 w-full rounded-xl border border-white/20 bg-[#07141c] px-4 py-3 text-white outline-none focus:border-cyan-100/70" />
          </label>
          <div className="flex gap-2">
            <button type="submit" className="rounded-full bg-white px-5 py-3 text-sm font-semibold text-[#07141c] hover:bg-cyan-50">Search</button>
            {search && <button type="button" onClick={() => { setSearchInput(""); setSearch(""); changePage(0); setRetry((value) => value + 1); }} className="rounded-full border border-white/25 px-5 py-3 text-sm text-white/85 hover:bg-white/10">Clear</button>}
          </div>
        </form>

        <section className="mt-5 overflow-hidden rounded-2xl border border-white/15 bg-black/20" aria-label="Registered users">
          {loading && <p className="p-6 text-sm text-white/70" role="status">Loading people…</p>}
          {!loading && error && <div className="p-6" role="alert"><p className="text-sm text-red-100">{error}</p><button type="button" onClick={() => { setLoading(true); setError(""); setRetry((value) => value + 1); }} className="mt-3 text-sm underline">Try again</button></div>}
          {!loading && !error && data?.content.length === 0 && <p className="p-6 text-sm text-white/70">{search ? "No users match this search." : "No registered users yet."}</p>}
          {!loading && !error && data && data.content.length > 0 && (
            <>
              <div className="overflow-x-auto">
                <table className="w-full min-w-[850px] text-left text-sm">
                  <thead className="border-b border-white/15 bg-white/5 text-xs uppercase tracking-wide text-white/60">
                    <tr><th className="px-4 py-3">Username</th><th className="px-4 py-3">Email</th><th className="px-4 py-3">Role</th><th className="px-4 py-3">Status</th><th className="px-4 py-3">Language</th><th className="px-4 py-3">Registered</th><th className="px-4 py-3">Last login</th></tr>
                  </thead>
                  <tbody className="divide-y divide-white/10">
                    {data.content.map((person) => (
                      <tr key={person.id} className="text-white/85">
                        <td className="px-4 py-4 font-medium"><Link className="underline decoration-white/25 underline-offset-4 hover:text-white" href={`/admin/people/${person.id}`}>{person.username}</Link></td>
                        <td className="px-4 py-4">{person.email}</td><td className="px-4 py-4">{person.role}</td>
                        <td className="px-4 py-4">{person.enabled ? "Enabled" : "Disabled"}</td>
                        <td className="px-4 py-4">{person.preferredLanguage ?? "Not set"}</td>
                        <td className="px-4 py-4">{dateLabel(person.createdAt)}</td><td className="px-4 py-4">{dateLabel(person.lastLogin)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <footer className="flex flex-wrap items-center justify-between gap-3 border-t border-white/10 px-4 py-3 text-sm text-white/65">
                <span>{data.totalElements} {data.totalElements === 1 ? "user" : "users"}{search ? ` matching “${search}”` : ""}</span>
                {data.totalPages > 1 && <nav aria-label="People pages" className="flex items-center gap-3">
                  <button type="button" disabled={page === 0} onClick={() => changePage(page - 1)} className="rounded-full border border-white/20 px-3 py-1.5 disabled:opacity-40">Previous</button>
                  <span>Page {data.page + 1} of {data.totalPages}</span>
                  <button type="button" disabled={page + 1 >= data.totalPages} onClick={() => changePage(page + 1)} className="rounded-full border border-white/20 px-3 py-1.5 disabled:opacity-40">Next</button>
                </nav>}
              </footer>
            </>
          )}
        </section>
      </div>
    </main>
  );
}

export default function AdminPeoplePage() {
  return <AuthGate mode="admin"><PeopleDirectory /></AuthGate>;
}
