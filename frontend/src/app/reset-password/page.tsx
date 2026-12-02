"use client";
import { apiFetch as fetch } from "@/lib/api-fetch.mjs";

import { Suspense, useState } from "react";
import { useSearchParams } from "next/navigation";

function ResetPasswordForm() {
  const searchParams = useSearchParams();
  const [token, setToken] = useState(searchParams.get("token") || "");
  const [password, setPassword] = useState("");
  const [message, setMessage] = useState("");

  async function submitPasswordReset() {
    const response = await fetch("/api/auth/reset-password", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ token, newPassword: password }),
    });

    setMessage(
      response.ok
        ? "Password reset successfully."
        : (await response.json()).message,
    );
  }

  return (
    <main className="min-h-screen bg-[#07141c] p-8 text-white">
      <div className="mx-auto max-w-md rounded-3xl border border-white/20 bg-black/25 p-8">
        <h1 className="text-3xl">Reset password</h1>
        <input
          value={token}
          onChange={(event) => setToken(event.target.value)}
          placeholder="Reset token"
          className="mt-5 w-full rounded-xl bg-black/30 p-3"
        />
        <input
          type="password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          placeholder="New password"
          className="mt-4 w-full rounded-xl bg-black/30 p-3"
        />
        <button
          onClick={submitPasswordReset}
          className="mt-5 rounded-full bg-white px-5 py-2 text-black"
        >
          Reset
        </button>
        {message && <p className="mt-4">{message}</p>}
      </div>
    </main>
  );
}

export default function ResetPasswordPage() {
  return (
    <Suspense
      fallback={
        <main className="min-h-screen bg-[#07141c] p-8 text-white" aria-busy="true" />
      }
    >
      <ResetPasswordForm />
    </Suspense>
  );
}
