import assert from "node:assert/strict";
import test from "node:test";
import { listInvitationHistory, InvitationHistoryApiError } from "../src/components/admin/invitations-api.ts";
import { readFile } from "node:fs/promises";

test("history requests server pagination with same-origin credentials and no cache", async (t) => {
  const originalFetch = globalThis.fetch;
  let request;
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json({ content: [], page: 1, size: 10, totalElements: 11, totalPages: 2 });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const result = await listInvitationHistory(1, 10);
  assert.equal(request.url, "/api/admin/invitations?page=1&size=10");
  assert.equal(request.options.credentials, "same-origin");
  assert.equal(request.options.cache, "no-store");
  assert.deepEqual(result, { content: [], page: 1, size: 10, totalElements: 11, totalPages: 2 });
});

test("history API maps authorization and service errors", async (t) => {
  const originalFetch = globalThis.fetch;
  t.after(() => { globalThis.fetch = originalFetch; });
  globalThis.fetch = async () => new Response(null, { status: 403 });
  await assert.rejects(listInvitationHistory(), (error) => {
    assert.ok(error instanceof InvitationHistoryApiError);
    assert.equal(error.status, 403);
    assert.match(error.message, /permission/);
    return true;
  });
  globalThis.fetch = async () => Response.json({ message: "Invalid page." }, { status: 400 });
  await assert.rejects(listInvitationHistory(), /Invalid page/);
});

test("existing invitation page keeps creation and resend flow and adds history states", async () => {
  const page = await readFile(new URL("../src/app/admin/invitations/page.tsx", import.meta.url), "utf8");
  assert.match(page, /AuthGate mode="admin"/);
  assert.match(page, /api\/invitations/);
  assert.match(page, /\/api\/invitations\/author\/resend/);
  assert.match(page, /Invitation history/);
  assert.match(page, /Loading invitation history/);
  assert.match(page, /No invitations have been recorded/);
  assert.match(page, /Try again/);
  assert.ok(page.includes("Available / Pending"));
  assert.match(page, /unconsumed pending registration currently references this invitation/);
  assert.match(page, /Invitation history pages/);
});
