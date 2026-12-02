import type { Metadata } from "next";
import { publicPageMetadata } from "@/lib/public-page-metadata";

export const metadata: Metadata = publicPageMetadata.updates;

export default function UpdatesLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return children;
}
