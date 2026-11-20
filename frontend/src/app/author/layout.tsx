import type { ReactNode } from "react";
import AuthorPortalDocumentLanguage from "@/components/author/AuthorPortalDocumentLanguage";

export default function AuthorLayout({ children }: Readonly<{ children: ReactNode }>) {
  return <AuthorPortalDocumentLanguage>{children}</AuthorPortalDocumentLanguage>;
}
