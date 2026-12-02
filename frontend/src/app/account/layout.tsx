import type { Metadata } from "next";
import { privateRouteMetadata } from "@/lib/public-page-metadata";

export const metadata: Metadata = privateRouteMetadata;

export default function AccountLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return children;
}
