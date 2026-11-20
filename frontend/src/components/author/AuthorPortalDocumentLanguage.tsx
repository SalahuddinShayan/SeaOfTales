"use client";

import { useEffect, type ReactNode } from "react";
import { useAuth } from "@/components/auth/AuthProvider";
import { authorPortalDocumentLanguage } from "@/lib/author-portal-copy";

export default function AuthorPortalDocumentLanguage({ children }: Readonly<{ children: ReactNode }>) {
  const { user } = useAuth();
  const preferredLanguage = user?.preferredLanguage;

  useEffect(() => {
    if (!preferredLanguage) return;
    const root = document.documentElement;
    const previousLanguage = root.lang;
    root.lang = authorPortalDocumentLanguage(preferredLanguage);
    return () => {
      root.lang = previousLanguage;
    };
  }, [preferredLanguage]);

  return children;
}
