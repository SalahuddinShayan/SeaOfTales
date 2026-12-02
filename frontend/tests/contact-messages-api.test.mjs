import assert from "node:assert/strict";
import test from "node:test";
import { readFile } from "node:fs/promises";
import {
  getContactMessage,
  listContactMessages,
  updateContactMessageStatus,
} from "../src/components/admin/contact-messages-api.ts";

test("requests all messages by default and preserves server-side pagination", async (t) => {
  const originalFetch = globalThis.fetch;
  let request;
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json({ content: [], page: 1, size: 20, totalElements: 21, totalPages: 2 });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const page = await listContactMessages(1, 20);
  assert.equal(request.url, "/api/admin/contact-messages?page=1&size=20");
  assert.equal(request.options.credentials, "same-origin");
  assert.equal(request.options.cache, "no-store");
  assert.equal(page.page, 1);
  assert.equal(page.totalPages, 2);
});

test("applies each status filter across paged requests", async (t) => {
  const originalFetch = globalThis.fetch;
  const urls = [];
  globalThis.fetch = async (url) => { urls.push(url); return Response.json({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }); };
  t.after(() => { globalThis.fetch = originalFetch; });

  for (const status of ["NEW", "IN_PROGRESS", "RESOLVED", "SPAM"]) await listContactMessages(0, 20, status);
  await listContactMessages(2, 10, "RESOLVED");
  assert.deepEqual(urls, [
    "/api/admin/contact-messages?page=0&size=20&status=NEW",
    "/api/admin/contact-messages?page=0&size=20&status=IN_PROGRESS",
    "/api/admin/contact-messages?page=0&size=20&status=RESOLVED",
    "/api/admin/contact-messages?page=0&size=20&status=SPAM",
    "/api/admin/contact-messages?page=2&size=10&status=RESOLVED",
  ]);
});

test("retains message detail and status update API behavior", async (t) => {
  const originalFetch = globalThis.fetch;
  const requests = [];
  globalThis.fetch = async (url, options) => {
    requests.push({ url, options });
    return Response.json({ id: 7, subject: "Subject", message: "Body", status: "IN_PROGRESS" });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  await getContactMessage(7);
  await updateContactMessageStatus(7, "IN_PROGRESS");
  assert.equal(requests[0].url, "/api/admin/contact-messages/7");
  assert.equal(requests[1].url, "/api/admin/contact-messages/7/status");
  assert.equal(requests[1].options.method, "PATCH");
  assert.deepEqual(JSON.parse(requests[1].options.body), { status: "IN_PROGRESS" });
});

test("inbox wires status and pagination state into server requests and exposes list retry", async () => {
  const page = await readFile(new URL("../src/app/admin/contact/page.tsx", import.meta.url), "utf8");
  assert.match(page, /listContactMessages\(page, PAGE_SIZE, status === "ALL" \? undefined : status\)/);
  assert.match(page, /\[page, status, retry\]/);
  assert.match(page, /value="ALL">All messages/);
  for (const status of ["NEW", "IN_PROGRESS", "RESOLVED", "SPAM"]) assert.match(page, new RegExp(`value="${status}"`));
  assert.match(page, /setPage\(0\)/);
  assert.match(page, /Page \{data\.page \+ 1\} of \{data\.totalPages\}/);
  assert.match(page, /setRetry\(\(value\) => value \+ 1\)/);
  assert.match(page, /Try again/);
  assert.match(page, /mailto:\$\{detail\.email\}/);
});

test("All messages empty state uses the correct singular phrase without changing filtered copy", async () => {
  const page = await readFile(new URL("../src/app/admin/contact/page.tsx", import.meta.url), "utf8");
  assert.match(page, /status === "ALL" \? "No contact messages\." : `No \$\{statusLabel\(status\)\} messages\.`/);
  assert.doesNotMatch(page, /No contact messages messages\./);
});
