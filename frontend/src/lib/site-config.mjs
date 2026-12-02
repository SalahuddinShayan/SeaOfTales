export function canonicalSiteUrl() {
  const configured = process.env.SITE_URL || "https://seaoftales.com";
  try {
    const parsed = new URL(configured);
    if (parsed.protocol === "http:" || parsed.protocol === "https:") return parsed.origin;
  } catch {
    // Keep the documented production origin when configuration is malformed.
  }
  return "https://seaoftales.com";
}

export function canonicalUrl(path, siteUrl = canonicalSiteUrl()) {
  const origin = new URL(siteUrl).origin;
  return new URL(path.startsWith("/") ? path : `/${path}`, `${origin}/`).toString();
}

export function backendApiBaseUrl() {
  return process.env.BACKEND_API_URL || "http://localhost:8081/api";
}
