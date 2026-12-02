import assert from "node:assert/strict";
import test from "node:test";
import { readFile } from "node:fs/promises";
import { AdminCommentsApiError, listAdminComments } from "../src/components/admin/comments-api.ts";

test("requests server-paginated Admin comments with the expected response structure", async (t) => {
  const originalFetch = globalThis.fetch;
  const response = {
    content: [{
      id: 22,
      body: "A reply",
      authorUsername: "reader",
      targetType: "CHAPTER",
      targetId: 5,
      targetTitle: "Chapter title",
      novelTitle: "Novel title",
      chapterNumber: "3",
      reply: true,
      parentCommentId: 20,
      parentContext: { id: 20, authorUsername: "author", body: "Parent text" },
      createdAt: "2026-11-27T10:00:00Z",
      editedAt: null,
    }],
    page: 1,
    size: 20,
    totalElements: 21,
    totalPages: 2,
  };
  let request;
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json(response);
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  assert.deepEqual(await listAdminComments(1, 20), response);
  assert.equal(request.url, "/api/admin/comments?page=1&size=20");
  assert.equal(request.options.credentials, "same-origin");
  assert.equal(request.options.cache, "no-store");
});

test("maps authentication, authorization, and network failures", async (t) => {
  const originalFetch = globalThis.fetch;
  t.after(() => { globalThis.fetch = originalFetch; });
  for (const [status, expected] of [[401, "session has expired"], [403, "do not have permission"]]) {
    globalThis.fetch = async () => new Response(null, { status });
    await assert.rejects(listAdminComments(), (error) => {
      assert.ok(error instanceof AdminCommentsApiError);
      assert.equal(error.status, status);
      assert.ok(error.message.includes(expected));
      return true;
    });
  }
  globalThis.fetch = async () => { throw new TypeError("offline"); };
  await assert.rejects(listAdminComments(), (error) => error instanceof AdminCommentsApiError && error.status === 0);
});

test("Admin Comments page renders target and reply context with pagination and retry states", async () => {
  const page = await readFile(new URL("../src/app/admin/comments/page.tsx", import.meta.url), "utf8");
  const navigation = await readFile(new URL("../src/components/admin/AdminNavigation.tsx", import.meta.url), "utf8");
  assert.match(page, /listAdminComments\(page, PAGE_SIZE, controller\.signal\)/);
  assert.match(page, /Loading comments/);
  assert.match(page, /No comments have been recorded/);
  assert.match(page, /Try again/);
  assert.match(page, /comment\.targetType === "NOVEL" \? "Novel" : "Chapter"/);
  assert.match(page, /comment\.reply \? "Reply" : "Comment"/);
  assert.match(page, /parentContext/);
  assert.match(page, /Comment pages/);
  assert.match(page, /AuthGate mode="admin"/);
  assert.match(navigation, /href: "\/admin\/comments", label: "Comments"/);
});
