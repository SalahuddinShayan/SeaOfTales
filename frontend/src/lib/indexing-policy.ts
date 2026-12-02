import { canonicalSiteUrl, canonicalUrl } from "./site-config.mjs";

export const PUBLIC_CRAWL_PATHS = [
  "/",
  "/novels",
  "/novels/",
  "/updates",
  "/authors",
  "/about",
  "/contact",
  "/faq",
  "/terms",
  "/privacy",
  "/copyright",
  "/content-policy",
] as const;

export const CRAWLABLE_NOINDEX_PATHS = [
  "/login",
  "/register",
  "/forgot-password",
  "/reset-password",
  "/account",
  "/library",
  "/support-author",
  "/invite",
  "/profiles",
] as const;

export const DISALLOWED_CRAWL_PATHS = [
  "/author",
  "/admin",
  "/novels/new",
] as const;

export function buildRobotsPolicy(siteUrl = canonicalSiteUrl()) {
  return {
    rules: {
      userAgent: "*",
      allow: [...PUBLIC_CRAWL_PATHS, ...CRAWLABLE_NOINDEX_PATHS],
      disallow: [...DISALLOWED_CRAWL_PATHS],
    },
    sitemap: canonicalUrl("/sitemap.xml", siteUrl),
  };
}
