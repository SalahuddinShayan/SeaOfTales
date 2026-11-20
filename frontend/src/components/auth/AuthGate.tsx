"use client";

import { useEffect, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "./AuthProvider";
import { safeReturnDestination } from "@/lib/safe-return-destination";

export default function AuthGate({
  mode,
  children,
}: {
  mode: "guest" | "authenticated" | "admin" | "author";
  children: ReactNode;
}) {
  const router = useRouter();
  const { status, user } = useAuth();
  const allowed =
    (mode === "guest" && status === "unauthenticated") ||
    (mode === "authenticated" && status === "authenticated") ||
    (mode === "admin" && status === "authenticated" && user?.role === "ROLE_ADMIN") ||
    (mode === "author" && status === "authenticated" && user?.role === "ROLE_AUTHOR");

  useEffect(() => {
    if (status === "loading") return;
    if (mode === "guest" && status === "authenticated") {
      const returnTo = new URLSearchParams(window.location.search).get("returnTo");
      router.replace(safeReturnDestination(returnTo));
    }
    if (mode === "authenticated" && status === "unauthenticated") {
      router.replace("/login");
    }
    if (mode === "admin" && status === "unauthenticated") router.replace("/login");
    if (mode === "author" && status === "unauthenticated") {
      const returnTo = safeReturnDestination(`${window.location.pathname}${window.location.search}`);
      router.replace(`/login?returnTo=${encodeURIComponent(returnTo)}`);
    }
    if (mode === "admin" && status === "authenticated" && user?.role !== "ROLE_ADMIN") {
      router.replace("/");
    }
    if (mode === "author" && status === "authenticated" && user?.role !== "ROLE_AUTHOR") {
      router.replace("/");
    }
  }, [mode, router, status, user?.role]);

  return allowed ? children : null;
}
