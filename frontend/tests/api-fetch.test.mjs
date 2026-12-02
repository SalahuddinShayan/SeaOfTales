import test from "node:test";
import assert from "node:assert/strict";
import { apiFetch } from "../src/lib/api-fetch.mjs";

function installBrowser(cookie = "") {
  globalThis.window = { location: { href: "http://localhost:3000/admin/people", origin: "http://localhost:3000" } };
  globalThis.document = { cookie };
}

function setCookie(value) {
  Object.defineProperty(globalThis.document, "cookie", {
    configurable: true,
    get: () => value.current,
    set: (next) => { value.current = next; },
  });
}

test("safe requests do not initialize or attach a CSRF token", async (t) => {
  installBrowser();
  let calls = [];
  globalThis.fetch = async (...args) => { calls.push(args); return new Response(null, { status: 200 }); };
  t.after(() => { delete globalThis.window; delete globalThis.document; });

  await apiFetch("/api/people");
  await apiFetch("/api/people", { method: "HEAD" });
  await apiFetch("/api/people", { method: "OPTIONS" });
  assert.equal(calls.length, 3);
  for (const call of calls) {
    assert.equal(call[0], "/api/people");
    assert.equal(new Headers(call[1]?.headers).has("X-XSRF-TOKEN"), false);
  }
});

test("unsafe same-origin API requests use the CSRF cookie and preserve request headers", async (t) => {
  installBrowser("XSRF-TOKEN=token%2Bvalue");
  let sent;
  globalThis.fetch = async (input, init) => { sent = { input, init }; return new Response(null, { status: 204 }); };
  t.after(() => { delete globalThis.window; delete globalThis.document; });

  await apiFetch("/api/comments", { method: "POST", headers: { "Content-Type": "application/json" }, body: "{}" });
  assert.equal(sent.init.headers.get("X-XSRF-TOKEN"), "token+value");
  assert.equal(sent.init.headers.get("Content-Type"), "application/json");
  assert.equal(sent.init.credentials, "same-origin");
});

test("missing token initializes through the proxy before sending mutation exactly once", async (t) => {
  installBrowser();
  const cookie = { current: "" };
  setCookie(cookie);
  const calls = [];
  globalThis.fetch = async (input, init) => {
    calls.push({ input, init });
    if (input === "/api/auth/csrf") {
      cookie.current = "XSRF-TOKEN=csrf-value";
      return new Response(null, { status: 204 });
    }
    return new Response(null, { status: 403 });
  };
  t.after(() => { delete globalThis.window; delete globalThis.document; });

  const result = await apiFetch("/api/auth/login", { method: "POST", body: "{}" });
  assert.equal(result.status, 403);
  assert.equal(calls.length, 2);
  assert.equal(calls[0].input, "/api/auth/csrf");
  assert.equal(calls[0].init.method, "GET");
  assert.equal(calls[1].input, "/api/auth/login");
  assert.equal(calls[1].init.headers.get("X-XSRF-TOKEN"), "csrf-value");
});

test("failed token initialization prevents mutation and is not silently retried", async (t) => {
  installBrowser();
  const calls = [];
  globalThis.fetch = async (input, init) => {
    calls.push({ input, init });
    return new Response(null, { status: input === "/api/auth/csrf" ? 503 : 204 });
  };
  t.after(() => { delete globalThis.window; delete globalThis.document; });

  await assert.rejects(apiFetch("/api/account", { method: "DELETE" }), /Unable to initialize request security token/);
  assert.equal(calls.length, 1);
  assert.equal(calls[0].input, "/api/auth/csrf");
});

test("unsafe requests outside the same-origin API proxy are passed through", async (t) => {
  installBrowser();
  let sent;
  globalThis.fetch = async (...args) => { sent = args; return new Response(null, { status: 200 }); };
  t.after(() => { delete globalThis.window; delete globalThis.document; });

  await apiFetch("https://example.test/api/write", { method: "POST" });
  assert.equal(sent[0], "https://example.test/api/write");
  assert.equal(new Headers(sent[1]?.headers).has("X-XSRF-TOKEN"), false);
});
