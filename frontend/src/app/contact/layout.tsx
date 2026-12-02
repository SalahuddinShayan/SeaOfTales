import type { Metadata } from "next";
import { publicPageMetadata } from "@/lib/public-page-metadata";

export const metadata: Metadata = publicPageMetadata.contact;

export default function ContactLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return children;
}
