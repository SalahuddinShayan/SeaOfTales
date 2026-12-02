"use client";
import { apiFetch as fetch } from "@/lib/api-fetch.mjs";

import Link from "next/link";
import { useEffect, useState } from "react";
import AuthGate from "@/components/auth/AuthGate";
import LanguageSelector, { type AppLanguage } from "@/components/auth/LanguageSelector";
import { listInvitationHistory, type InvitationHistoryPage, type InvitationHistoryStatus } from "@/components/admin/invitations-api";

const HISTORY_PAGE_SIZE = 10;

function dateLabel(value: string | null) {
  if (!value) return "Not recorded";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Not recorded" : new Intl.DateTimeFormat(undefined, { dateStyle: "medium", timeStyle: "short" }).format(date);
}

function statusLabel(status: InvitationHistoryStatus) {
  if (status === "USED") return "Used";
  if (status === "EXPIRED") return "Expired";
  return "Available / Pending";
}

function canResend(invitation: GeneratedInvitation) {
  const expiresAt = Date.parse(invitation.expiresAt);
  return Boolean(invitation.recipientEmail?.trim()) && !invitation.used &&
    Number.isFinite(expiresAt) && expiresAt > Date.now();
}

type InvitationType = "AUTHOR" | "EDITOR";
type PreferredLanguage = AppLanguage;

type GeneratedInvitation = {
  type: InvitationType;
  token: string;
  expiresAt: string;
  used: boolean;
  url: string;
  validation: "idle" | "checking" | "valid" | "invalid";
  copied: boolean;
  recipientEmail: string;
  emailSent: boolean;
  preferredLanguage: PreferredLanguage;
};

const invitePaths: Record<InvitationType, string> = {
  AUTHOR: "/invite/author",
  EDITOR: "/invite/editor",
};

function InvitationsDashboard() {
  const [invitations, setInvitations] = useState<
    Partial<Record<InvitationType, GeneratedInvitation>>
  >({});
  const [busy, setBusy] = useState<InvitationType | null>(null);
  const [error, setError] = useState("");
  const [authorEmail, setAuthorEmail] = useState("");
  const [emailValidation, setEmailValidation] = useState("");
  const [preferredLanguage, setPreferredLanguage] = useState<PreferredLanguage | "">("");
  const [history, setHistory] = useState<InvitationHistoryPage | null>(null);
  const [historyPage, setHistoryPage] = useState(0);
  const [historyLoading, setHistoryLoading] = useState(true);
  const [historyError, setHistoryError] = useState("");
  const [historyReload, setHistoryReload] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    listInvitationHistory(historyPage, HISTORY_PAGE_SIZE, controller.signal)
      .then(setHistory)
      .catch((reason: unknown) => {
        if (!controller.signal.aborted) {
          setHistoryError(reason instanceof Error ? reason.message : "Invitation history could not be loaded.");
        }
      })
      .finally(() => { if (!controller.signal.aborted) setHistoryLoading(false); });
    return () => controller.abort();
  }, [historyPage, historyReload]);

  async function generate(type: InvitationType) {
    if (type === "EDITOR") return;
    const normalizedEmail = authorEmail.trim().toLowerCase();
    if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(normalizedEmail)) {
      setEmailValidation("Enter a valid recipient email address.");
      return;
    }
    if (!preferredLanguage) {
      setEmailValidation("Select a preferred language.");
      return;
    }
    setEmailValidation("");
    setBusy(type);
    setError("");
    try {
      const response = await fetch(`/api/invitations/${type}`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email: normalizedEmail, language: preferredLanguage }),
        credentials: "same-origin",
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) {
        throw new Error(data.message || "Invitation could not be generated.");
      }

      const url = new URL(invitePaths[type], window.location.origin);
      url.searchParams.set("token", data.token);
      setInvitations((current) => ({
        ...current,
        [type]: {
          type,
          token: data.token,
          expiresAt: data.expiresAt,
          used: data.used,
          url: url.toString(),
          validation: "idle",
          copied: false,
          recipientEmail: data.recipientEmail,
          emailSent: data.emailSent === true,
          preferredLanguage: data.preferredLanguage,
        },
      }));
      setHistoryPage(0);
      setHistoryLoading(true);
      setHistoryError("");
      setHistoryReload((value) => value + 1);
    } catch (generationError) {
      setError(
        generationError instanceof Error
          ? generationError.message
          : "Invitation could not be generated.",
      );
    } finally {
      setBusy(null);
    }
  }

  async function resendAuthor() {
    const invitation = invitations.AUTHOR;
    if (!invitation || !canResend(invitation)) return;
    setBusy("AUTHOR");
    setError("");
    try {
      const response = await fetch("/api/invitations/author/resend", {
        method: "POST", headers: { "Content-Type": "application/json" },
        credentials: "same-origin", body: JSON.stringify({ token: invitation.token }),
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(data.message || "Invitation email could not be resent.");
      setInvitations((current) => ({ ...current, AUTHOR: { ...invitation, emailSent: data.emailSent === true } }));
    } catch (resendError) {
      setError(resendError instanceof Error ? resendError.message : "Invitation email could not be resent.");
    } finally { setBusy(null); }
  }

  async function validate(type: InvitationType) {
    const invitation = invitations[type];
    if (!invitation) return;
    setInvitations((current) => ({
      ...current,
      [type]: { ...invitation, validation: "checking" },
    }));

    try {
      const query = new URLSearchParams({ token: invitation.token, type });
      const response = await fetch(`/api/invitations/validate?${query}`);
      const result = await response.json();
      setInvitations((current) => ({
        ...current,
        [type]: {
          ...invitation,
          validation: response.ok && result.valid ? "valid" : "invalid",
        },
      }));
    } catch {
      setInvitations((current) => ({
        ...current,
        [type]: { ...invitation, validation: "invalid" },
      }));
    }
  }

  async function copy(type: InvitationType) {
    const invitation = invitations[type];
    if (!invitation) return;
    try {
      await navigator.clipboard.writeText(invitation.url);
      setInvitations((current) => ({
        ...current,
        [type]: { ...invitation, copied: true },
      }));
    } catch {
      setError("Could not copy the invitation URL.");
    }
  }

  function renderInvitation(type: InvitationType, title: string) {
    const invitation = invitations[type];
    return (
      <section className="rounded-xl border border-white/15 bg-black/20 p-5 sm:p-6">
        <h2 className="text-lg font-semibold">{title}</h2>
        {type === "AUTHOR" && <div className="mt-4 space-y-4"><div><label htmlFor="author-recipient-email" className="mb-1 block text-sm text-white/85">Recipient email address</label><input id="author-recipient-email" type="email" autoComplete="email" required value={authorEmail} onChange={(event) => { setAuthorEmail(event.target.value); setEmailValidation(""); }} className="w-full rounded-lg border border-white/15 bg-black/30 p-3 text-white" aria-describedby="author-email-validation" /></div><LanguageSelector id="author-preferred-language" value={preferredLanguage} placeholder="Select a language" interfaceLanguage="ENGLISH" onChange={(language) => { setPreferredLanguage(language); setEmailValidation(""); }} />{emailValidation && <p id="author-email-validation" className="text-sm text-red-200" role="alert">{emailValidation}</p>}</div>}
        <button
          type="button"
          disabled={busy !== null || type === "EDITOR"}
          onClick={() => void generate(type)}
          className="mt-4 rounded-full bg-white px-4 py-2 text-sm font-semibold text-[#07141c] transition hover:bg-cyan-50 disabled:cursor-wait disabled:opacity-60"
        >
          {type === "EDITOR" ? "Editor invitations unavailable" : busy === type ? "Generating and emailing..." : `Generate ${title}`}
        </button>
        {invitation && (
          <div className="mt-5 space-y-3 text-sm">
            <label className="block">
              <span className="mb-1 block text-white/65">Invitation URL</span>
              <input
                readOnly
                value={invitation.url}
                className="w-full rounded-lg border border-white/15 bg-black/30 p-3 text-white"
                aria-label={`${title} URL`}
              />
            </label>
            <div className="flex flex-wrap items-center gap-3">
              <button
                type="button"
                onClick={() => void copy(type)}
                className="rounded-full border border-white/30 px-4 py-2 text-sm text-white transition hover:bg-white/10"
              >
                {invitation.copied ? "Copied" : "Copy URL"}
              </button>
              <span className="text-white/70">
                Expires: {new Date(invitation.expiresAt).toLocaleString()}
              </span>
            </div>
            <p className="text-white/70">
              Status: {invitation.used ? "Used" : "Unused"}
            </p>
            {type === "AUTHOR" && <><p className="text-white/70">Preferred language: {invitation.preferredLanguage === "KOREAN" ? "Korean" : invitation.preferredLanguage === "JAPANESE" ? "Japanese" : "English"}</p><p className={invitation.emailSent ? "text-emerald-200" : "text-amber-200"} role="status">{invitation.emailSent ? `Invitation email sent to ${invitation.recipientEmail}.` : `Invitation created, but email delivery failed for ${invitation.recipientEmail}.`}</p>{!invitation.emailSent && <button type="button" disabled={busy !== null || !canResend(invitation)} onClick={() => void resendAuthor()} className="rounded-full border border-white/30 px-4 py-2 text-sm text-white transition hover:bg-white/10 disabled:opacity-60">{busy === "AUTHOR" ? "Sending..." : "Resend invitation email"}</button>}</>}
            <button
              type="button"
              disabled={invitation.validation === "checking"}
              onClick={() => void validate(type)}
              className="rounded-full border border-white/30 px-4 py-2 text-sm text-white transition hover:bg-white/10 disabled:opacity-60"
            >
              {invitation.validation === "checking"
                ? "Checking..."
                : "Validate invitation"}
            </button>
            {invitation.validation !== "idle" &&
              invitation.validation !== "checking" && (
                <output className="block text-white/80">
                  {invitation.validation === "valid"
                    ? `Valid ${type.toLowerCase()} invitation`
                    : "Invitation validation failed"}
                </output>
              )}
          </div>
        )}
      </section>
    );
  }

  return (
    <main className="relative min-h-screen overflow-hidden bg-[#07141c] text-white">
      <div
        className="absolute inset-0 bg-cover bg-center opacity-25"
        style={{ backgroundImage: "url('/images/sea-night.png')" }}
        aria-hidden="true"
      />
      <div
        className="absolute inset-0 bg-linear-to-b from-black/50 via-[#07141c]/80 to-[#07141c]"
        aria-hidden="true"
      />
      <div className="relative mx-auto max-w-5xl px-6 py-8 sm:px-10 lg:px-16 lg:py-12">
        <nav className="flex items-center justify-between gap-4">
          <Link
            href="/"
            className="text-sm font-semibold tracking-[0.2em] text-white transition-opacity hover:opacity-75 sm:text-base"
          >
            SEA OF TALES
          </Link>
          <span className="text-sm text-white/70">Admin</span>
        </nav>
        <header className="mt-12">
          <p className="text-xs font-semibold tracking-[0.24em] text-cyan-100/75">
            ADMINISTRATION
          </p>
          <h1 className="mt-3 text-3xl font-semibold sm:text-4xl">
            Invitation Management
          </h1>
          <p className="mt-3 text-sm text-white/70">
            Generate and email time-limited Author invitation links. Editor invitations are unavailable until Editor registration is implemented.
          </p>
        </header>
        {error && (
          <p
            role="alert"
            className="mt-6 rounded-lg border border-red-200/25 bg-red-950/30 px-4 py-3 text-sm text-red-100"
          >
            {error}
          </p>
        )}
        <div className="mt-8 grid gap-4 md:grid-cols-2">
          {renderInvitation("AUTHOR", "Author Invitation")}
          {renderInvitation("EDITOR", "Editor Invitation")}
        </div>
        <section className="mt-10 rounded-2xl border border-white/15 bg-black/20 p-4 sm:p-6" aria-label="Invitation history">
          <div className="flex flex-wrap items-end justify-between gap-3">
            <div>
              <h2 className="text-xl font-semibold">Invitation history</h2>
              <p className="mt-1 text-sm text-white/65">Historical delivery status is not recorded. The registration note reflects a currently associated unconsumed registration only.</p>
            </div>
            <button type="button" onClick={() => { setHistoryLoading(true); setHistoryError(""); setHistoryReload((value) => value + 1); }} className="rounded-full border border-white/25 px-4 py-2 text-sm text-white/85 hover:bg-white/10">Refresh history</button>
          </div>
          {historyLoading && <p className="mt-5 text-sm text-white/70" role="status">Loading invitation history…</p>}
          {!historyLoading && historyError && <div className="mt-5 rounded-lg border border-red-200/25 bg-red-950/30 p-4" role="alert"><p className="text-sm text-red-100">{historyError}</p><button type="button" onClick={() => { setHistoryLoading(true); setHistoryError(""); setHistoryReload((value) => value + 1); }} className="mt-3 text-sm underline">Try again</button></div>}
          {!historyLoading && !historyError && history?.content.length === 0 && <p className="mt-5 text-sm text-white/70">No invitations have been recorded.</p>}
          {!historyLoading && !historyError && history && history.content.length > 0 && <>
            <ul className="mt-5 divide-y divide-white/10">
              {history.content.map((item) => (
                <li key={item.id} className="grid gap-x-6 gap-y-3 py-4 sm:grid-cols-2 lg:grid-cols-3">
                  <div><p className="text-xs uppercase tracking-wide text-white/50">Recipient</p><p className="mt-1 break-all text-sm text-white/90">{item.recipientEmail ?? "No recipient email recorded"}</p></div>
                  <div><p className="text-xs uppercase tracking-wide text-white/50">Type and language</p><p className="mt-1 text-sm text-white/90">{item.type} · {item.preferredLanguage ?? "Language not recorded"}</p></div>
                  <div><p className="text-xs uppercase tracking-wide text-white/50">Status</p><p className="mt-1 text-sm text-white/90">{statusLabel(item.status)}</p></div>
                  <div><p className="text-xs uppercase tracking-wide text-white/50">Created</p><p className="mt-1 text-sm text-white/90">{dateLabel(item.createdAt)}</p></div>
                  <div><p className="text-xs uppercase tracking-wide text-white/50">Expires</p><p className="mt-1 text-sm text-white/90">{dateLabel(item.expiresAt)}</p></div>
                  <div><p className="text-xs uppercase tracking-wide text-white/50">Redeemed</p><p className="mt-1 text-sm text-white/90">{dateLabel(item.usedAt)}</p></div>
                  <p className="text-sm text-cyan-100/80 sm:col-span-2 lg:col-span-3">{item.registrationStarted ? "Registration started: an unconsumed pending registration currently references this invitation." : "No unconsumed pending registration currently references this invitation."}</p>
                </li>
              ))}
            </ul>
            <footer className="flex flex-wrap items-center justify-between gap-3 border-t border-white/10 pt-4 text-sm text-white/65">
              <span>{history.totalElements} {history.totalElements === 1 ? "invitation" : "invitations"}</span>
              {history.totalPages > 1 && <nav aria-label="Invitation history pages" className="flex items-center gap-3">
                <button type="button" disabled={historyPage === 0} onClick={() => { setHistoryLoading(true); setHistoryError(""); setHistoryPage((value) => value - 1); }} className="rounded-full border border-white/20 px-3 py-1.5 disabled:opacity-40">Previous</button>
                <span>Page {history.page + 1} of {history.totalPages}</span>
                <button type="button" disabled={historyPage + 1 >= history.totalPages} onClick={() => { setHistoryLoading(true); setHistoryError(""); setHistoryPage((value) => value + 1); }} className="rounded-full border border-white/20 px-3 py-1.5 disabled:opacity-40">Next</button>
              </nav>}
            </footer>
          </>}
        </section>
      </div>
    </main>
  );
}

export default function AdminInvitationsPage() {
  return (
    <AuthGate mode="admin">
      <InvitationsDashboard />
    </AuthGate>
  );
}
