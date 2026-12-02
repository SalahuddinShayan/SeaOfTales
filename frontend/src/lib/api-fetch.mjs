const SAFE_METHODS = new Set(["GET", "HEAD", "OPTIONS", "TRACE"]);
const CSRF_COOKIE_NAME = "XSRF-TOKEN";
const CSRF_HEADER_NAME = "X-XSRF-TOKEN";

let tokenInitialization;

function readCsrfCookie() {
  if (typeof document === "undefined") return undefined;
  const item = document.cookie
    .split(";")
    .map((cookie) => cookie.trim())
    .find((cookie) => cookie.startsWith(`${CSRF_COOKIE_NAME}=`));
  if (!item) return undefined;

  const value = item.slice(CSRF_COOKIE_NAME.length + 1);
  try {
    return decodeURIComponent(value);
  } catch {
    return value;
  }
}

async function initializeCsrfToken() {
  if (readCsrfCookie()) return;
  if (!tokenInitialization) {
    tokenInitialization = (async () => {
      const response = await globalThis.fetch("/api/auth/csrf", {
        method: "GET",
        credentials: "same-origin",
        cache: "no-store",
      });
      if (!response.ok || !readCsrfCookie()) {
        throw new Error("Unable to initialize request security token. Please reload and try again.");
      }
    })().finally(() => {
      tokenInitialization = undefined;
    });
  }
  await tokenInitialization;
}

/** Adds a CSRF header to unsafe, same-origin API requests made by the browser. */
export async function apiFetch(input, init) {
  const request = typeof Request !== "undefined" && input instanceof Request ? input : undefined;
  const method = (init?.method ?? request?.method ?? "GET").toUpperCase();
  if (SAFE_METHODS.has(method) || typeof window === "undefined") {
    return globalThis.fetch(input, init);
  }

  const url = new URL(typeof input === "string" ? input : input instanceof URL ? input.href : input.url, window.location.href);
  if (url.origin !== window.location.origin || !url.pathname.startsWith("/api/")) {
    return globalThis.fetch(input, init);
  }

  await initializeCsrfToken();
  const token = readCsrfCookie();
  if (!token) throw new Error("Unable to initialize request security token. Please reload and try again.");

  const headers = new Headers(request?.headers);
  new Headers(init?.headers).forEach((value, name) => headers.set(name, value));
  headers.set(CSRF_HEADER_NAME, token);

  return globalThis.fetch(input, {
    ...init,
    headers,
    credentials: init?.credentials ?? request?.credentials ?? "same-origin",
  });
}
