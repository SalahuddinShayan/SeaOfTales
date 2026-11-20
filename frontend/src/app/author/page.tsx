import { Suspense } from "react";
import AuthorDashboard from "@/components/author/AuthorDashboard";
import AuthGate from "@/components/auth/AuthGate";

export default function AuthorDashboardPage() {
  return (
    <Suspense fallback={<main className="home-section home-section--popular"><p role="status">Loading…</p></main>}>
      <AuthGate mode="author"><AuthorDashboard /></AuthGate>
    </Suspense>
  );
}
