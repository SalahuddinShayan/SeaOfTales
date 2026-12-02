import type { MetadataRoute } from "next";
import { backendApiBaseUrl, buildSitemap, canonicalSiteUrl } from "@/lib/sitemap";

export const dynamic = "force-dynamic";

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  return buildSitemap(canonicalSiteUrl(), backendApiBaseUrl());
}
