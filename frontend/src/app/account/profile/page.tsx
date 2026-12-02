"use client";

import Image from "next/image";
import Link from "next/link";
import { useEffect, useRef, useState, type ChangeEvent, type FormEvent } from "react";
import AuthGate from "@/components/auth/AuthGate";
import { useAuth } from "@/components/auth/AuthProvider";
import SiteFooter from "@/components/site/SiteFooter";
import SiteNavbar from "@/components/site/SiteNavbar";
import {
  updateProfilePicture,
  validateProfilePicture,
  type ProfilePictureProfile,
} from "@/components/profiles/profile-picture-api";

function ProfileEditor() {
  const { user } = useAuth();
  const [profile, setProfile] = useState<ProfilePictureProfile | null>(null);
  const [loadError, setLoadError] = useState(false);
  const [retry, setRetry] = useState(0);
  const [pictureVersion, setPictureVersion] = useState(0);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [fileError, setFileError] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const fileInput = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!user?.username) return;
    const controller = new AbortController();
    fetch(`/api/profiles/${encodeURIComponent(user.username)}`, {
      credentials: "same-origin",
      cache: "no-store",
      signal: controller.signal,
    })
      .then((response) => {
        if (!response.ok) throw new Error();
        return response.json() as Promise<ProfilePictureProfile>;
      })
      .then(setProfile)
      .catch((error: unknown) => {
        if (!(error instanceof Error && error.name === "AbortError")) setLoadError(true);
      });
    return () => controller.abort();
  }, [retry, user?.username]);

  function selectFile(event: ChangeEvent<HTMLInputElement>) {
    const file = event.currentTarget.files?.[0] ?? null;
    setFileError(file ? validateProfilePicture(file) ?? "" : "");
    setSelectedFile(file);
    setMessage("");
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedFile || busy) return;
    const validationError = validateProfilePicture(selectedFile);
    if (validationError) {
      setFileError(validationError);
      return;
    }
    setBusy(true);
    setFileError("");
    setMessage("");
    try {
      const updated = await updateProfilePicture(selectedFile);
      setProfile(updated);
      setPictureVersion(Date.now());
      setSelectedFile(null);
      if (fileInput.current) fileInput.current.value = "";
      setMessage("Profile picture updated.");
    } catch (error) {
      setFileError(error instanceof Error ? error.message : "Profile picture could not be updated. Please try again.");
    } finally {
      setBusy(false);
    }
  }

  const isReader = user?.role === "ROLE_READER";
  const pictureUrl = profile?.profilePicture
    ? `${profile.profilePicture}${profile.profilePicture.includes("?") ? "&" : "?"}v=${pictureVersion}`
    : null;

  return <div className="min-h-screen"><SiteNavbar /><main className="home-section home-section--popular profile-page">
    <section className="profile-card" aria-labelledby="profile-edit-heading">
      <p className="home-eyebrow">Account</p>
      <h1 id="profile-edit-heading">Profile Picture</h1>
      {loadError && <div role="alert"><p>Your profile could not be loaded.</p><button type="button" onClick={() => { setLoadError(false); setRetry((value) => value + 1); }}>Try again</button></div>}
      {!profile && !loadError && <p role="status">Loading your profile…</p>}
      {profile && <>
        <div className="profile-card__portrait" aria-label="Current profile picture">
          {pictureUrl
            ? <Image key={pictureVersion} src={pictureUrl} alt={`${profile.username} profile picture`} width={128} height={128} unoptimized />
            : <span aria-hidden="true">{profile.username.slice(0, 1).toUpperCase()}</span>}
        </div>
        <p>Signed in as <strong>{profile.username}</strong></p>
        {isReader ? <form className="profile-picture-form" onSubmit={(event) => void submit(event)}>
          <label htmlFor="profile-picture-file">Choose a profile picture</label>
          <input
            ref={fileInput}
            id="profile-picture-file"
            name="profilePicture"
            type="file"
            accept="image/jpeg,image/png,image/gif"
            onChange={selectFile}
            disabled={busy}
            aria-describedby="profile-picture-help"
          />
          <small id="profile-picture-help">JPEG, PNG, or GIF; up to 1 MB. Images are validated from their contents.</small>
          {fileError && <p role="alert">{fileError}</p>}
          {message && <p role="status">{message}</p>}
          <button className="read-novel-link" type="submit" disabled={busy || !selectedFile || Boolean(fileError)}>
            {busy ? "Updating picture…" : "Update profile picture"}
          </button>
        </form> : <p>Profile picture updates are available for Reader accounts.</p>}
        <div className="profile-card__actions">
          <Link href={`/profiles/${encodeURIComponent(profile.username)}`}>View profile</Link>
          <Link href="/account/password">Change Password</Link>
        </div>
      </>}
    </section>
  </main><SiteFooter /></div>;
}

export default function ProfileEditorPage() { return <AuthGate mode="authenticated"><ProfileEditor /></AuthGate>; }
