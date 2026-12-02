"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import AuthGate from "@/components/auth/AuthGate";
import {
  getContactMessage,
  listContactMessages,
  updateContactMessageStatus,
  type ContactMessageDetail,
  type ContactMessageFilter,
  type ContactMessageItem,
  type ContactMessagePage,
  type ContactMessageStatus,
} from "@/components/admin/contact-messages-api";

const PAGE_SIZE = 20;

function Inbox() {
  const [data, setData] = useState<ContactMessagePage | null>(null);
  const [detail, setDetail] = useState<ContactMessageDetail | null>(null);
  const [status, setStatus] = useState<ContactMessageFilter>("ALL");
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [detailError, setDetailError] = useState("");
  const [busy, setBusy] = useState(false);
  const [retry, setRetry] = useState(0);

  useEffect(() => {
    let active = true;
    let correctingPage = false;
    listContactMessages(page, PAGE_SIZE, status === "ALL" ? undefined : status)
      .then((result) => {
        if (!active) return;
        if (page > 0 && page >= result.totalPages) {
          correctingPage = true;
          setLoading(true);
          setPage(Math.max(0, result.totalPages - 1));
          return;
        }
        setData(result);
        setError("");
      })
      .catch((reason: unknown) => {
        if (active) setError(reason instanceof Error ? reason.message : "Messages could not be loaded.");
      })
      .finally(() => { if (active && !correctingPage) setLoading(false); });
    return () => { active = false; };
  }, [page, status, retry]);

  async function open(id: number) {
    setDetailError("");
    try { setDetail(await getContactMessage(id)); }
    catch (reason) { setDetailError(reason instanceof Error ? reason.message : "Message could not be loaded."); }
  }

  async function updateStatus(nextStatus: ContactMessageStatus) {
    if (!detail) return;
    setBusy(true);
    setDetailError("");
    try {
      const next = await updateContactMessageStatus(detail.id, nextStatus);
      setDetail(next);
      setData((current) => current ? {
        ...current,
        content: current.content.map((item) => item.id === next.id ? { ...item, status: next.status } : item),
      } : current);
      if (status !== "ALL" && status !== next.status) {
        setLoading(true);
        setRetry((value) => value + 1);
      }
    } catch (reason) { setDetailError(reason instanceof Error ? reason.message : "Status could not be updated."); }
    finally { setBusy(false); }
  }

  function changeStatus(nextStatus: ContactMessageFilter) {
    setStatus(nextStatus);
    setPage(0);
    setData(null);
    setError("");
    setLoading(true);
  }

  function changePage(nextPage: number) {
    setPage(nextPage);
    setError("");
    setLoading(true);
  }

  const statusLabel = (value: ContactMessageStatus) => value.replace("_", " ").toLowerCase().replace(/^./, (letter) => letter.toUpperCase());

  return (
    <div className="min-h-screen">
      <main className="admin-contact-page">
        <header className="admin-contact-heading">
          <Link href="/" className="site-brand">SEA OF TALES</Link>
          <p className="home-eyebrow">Administration</p>
          <h1>Contact Inbox</h1>
          <p>Review enquiries submitted through the public contact form.</p>
        </header>
        {error && <div className="contact-message contact-message--error" role="alert"><p>{error}</p><button type="button" onClick={() => { setError(""); setLoading(true); setRetry((value) => value + 1); }}>Try again</button></div>}
        <div className="admin-contact-layout">
          <section className="admin-contact-list" aria-label="Contact messages">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div><h2>Messages</h2>{data && <p>{data.totalElements} {data.totalElements === 1 ? "message" : "messages"}</p>}</div>
              <label className="admin-contact-status">Status
                <select value={status} disabled={loading} onChange={(event) => changeStatus(event.target.value as ContactMessageFilter)}>
                  <option value="ALL">All messages</option>
                  <option value="NEW">New</option>
                  <option value="IN_PROGRESS">In progress</option>
                  <option value="RESOLVED">Resolved</option>
                  <option value="SPAM">Spam</option>
                </select>
              </label>
            </div>
            {loading && <p role="status">Loading messages…</p>}
            {!loading && !error && data?.content.length === 0 && <p>{status === "ALL" ? "No contact messages." : `No ${statusLabel(status)} messages.`}</p>}
            {!loading && data?.content.map((item: ContactMessageItem) => (
              <button className={`admin-contact-item${detail?.id === item.id ? " admin-contact-item--active" : ""}`} key={item.id} type="button" onClick={() => void open(item.id)}>
                <strong>{item.subject}</strong><span>{item.name} · {item.email}</span>
                <small>{statusLabel(item.status)} · {new Date(item.createdAt).toLocaleString()}</small>
              </button>
            ))}
            {data && data.totalPages > 1 && <nav className="mt-4 flex items-center justify-between gap-3" aria-label="Contact message pages">
              <button type="button" disabled={loading || page === 0} onClick={() => changePage(page - 1)}>Previous</button>
              <span>Page {data.page + 1} of {data.totalPages}</span>
              <button type="button" disabled={loading || page + 1 >= data.totalPages} onClick={() => changePage(page + 1)}>Next</button>
            </nav>}
          </section>
          <section className="admin-contact-detail" aria-live="polite">
            {detailError && <p className="contact-message contact-message--error" role="alert">{detailError}</p>}
            {detail ? <>
              <h2>{detail.subject}</h2>
              <p className="admin-contact-meta">From {detail.name} · <a href={`mailto:${detail.email}`}>{detail.email}</a><br />Submitted {new Date(detail.createdAt).toLocaleString()}<br />Last updated {new Date(detail.updatedAt).toLocaleString()}</p>
              <div className="admin-contact-body">{detail.message}</div>
              <label className="admin-contact-status">Status<select disabled={busy} value={detail.status} onChange={(event) => void updateStatus(event.target.value as ContactMessageStatus)}>
                <option value="NEW">New</option><option value="IN_PROGRESS">In progress</option><option value="RESOLVED">Resolved</option><option value="SPAM">Spam</option>
              </select></label>
            </> : <p>Select a message to view its contents.</p>}
          </section>
        </div>
      </main>
    </div>
  );
}

export default function AdminContactPage() { return <AuthGate mode="admin"><Inbox /></AuthGate>; }
