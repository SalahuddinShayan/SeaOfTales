"use client";
import { apiFetch as fetch } from "@/lib/api-fetch.mjs";

import Link from "next/link";
import { useState } from "react";
import { useRouter } from "next/navigation";
import AuthGate from "@/components/auth/AuthGate";
import { useAuth } from "@/components/auth/AuthProvider";
import SiteFooter from "@/components/site/SiteFooter";
import SiteNavbar from "@/components/site/SiteNavbar";
import { safeReturnDestination } from "@/lib/safe-return-destination";

function LoginForm() {
	const router = useRouter();
	const { refreshAuth } = useAuth();
	const [form, setForm] = useState({ username: "", password: "" });
	const [error, setError] = useState("");
	const [busy, setBusy] = useState(false);

	async function submit() {
		setBusy(true);
		setError("");
		try {
			const response = await fetch("/api/auth/login", {
				method: "POST",
				headers: { "Content-Type": "application/json" },
				body: JSON.stringify(form),
			});
			if (response.ok) {
				await refreshAuth();
				const returnTo = new URLSearchParams(window.location.search).get("returnTo");
				router.replace(safeReturnDestination(returnTo));
			} else {
				setError("Invalid username or password.");
			}
		} catch {
			setError("Could not sign in right now. Please try again.");
		} finally {
			setBusy(false);
		}
	}

	return (
		<div className="min-h-screen">
			<SiteNavbar />
			<main className="auth-page">
				<section className="auth-card" aria-labelledby="login-heading">
					<p className="home-eyebrow">Welcome back</p>
					<h1 id="login-heading">Log in to Sea of Tales</h1>
					<label htmlFor="login-username">Username</label>
					<input id="login-username" autoComplete="username" value={form.username}
						onChange={(event) => setForm({ ...form, username: event.target.value })} />
					<label htmlFor="login-password">Password</label>
					<input id="login-password" type="password" autoComplete="current-password" value={form.password}
						onChange={(event) => setForm({ ...form, password: event.target.value })} />
					<button className="read-novel-link" type="button" onClick={submit} disabled={busy}>
						{busy ? "Signing in…" : "Log in"}
					</button>
					{error && <p className="auth-card__error" role="alert">{error}</p>}
					<div className="auth-card__links">
						<p>Don&apos;t have an account? <Link href="/register">Create one</Link></p>
						<p><Link href="/forgot-password">Forgot your password?</Link></p>
					</div>
				</section>
			</main>
			<SiteFooter />
		</div>
	);
}

export default function Login() {
	return (
		<AuthGate mode="guest">
			<LoginForm />
		</AuthGate>
	);
}
