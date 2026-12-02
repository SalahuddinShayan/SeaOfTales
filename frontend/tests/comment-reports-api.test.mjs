import assert from "node:assert/strict";
import test from "node:test";
import {
  CommentReportsApiError,
  getCommentReport,
  listCommentReports,
  resolveCommentReport,
} from "../src/components/admin/comment-reports-api.ts";
import { readFile } from "node:fs/promises";

test("lists comment reports using the backend status and pageable response contract", async (t) => {
  const originalFetch = globalThis.fetch;
  let request;
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json({ content: [], page: 1, size: 20, totalElements: 20, totalPages: 1 });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const page = await listCommentReports("PENDING", 1, 20);
  assert.equal(request.url, "/api/admin/comment-reports?status=PENDING&page=1&size=20");
  assert.equal(request.options.credentials, "same-origin");
  assert.deepEqual(page, { content: [], page: 1, size: 20, totalElements: 20, totalPages: 1 });
});

test("resolves with supported DISMISSED or ACTIONED request values", async (t) => {
  const originalFetch = globalThis.fetch;
  const requests = [];
  globalThis.fetch = async (url, options) => {
    requests.push({ url, options });
    return Response.json({ id: 8, commentId: 3, status: JSON.parse(options.body).status });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  await resolveCommentReport(8, "DISMISSED");
  await resolveCommentReport(8, "ACTIONED");
  assert.deepEqual(requests.map(({ url, options }) => [url, options.method, JSON.parse(options.body)]), [
    ["/api/admin/comment-reports/8", "PATCH", { status: "DISMISSED" }],
    ["/api/admin/comment-reports/8", "PATCH", { status: "ACTIONED" }],
  ]);
});

test("reports authentication and permission failures without treating them as success", async (t) => {
  const originalFetch = globalThis.fetch;
  t.after(() => { globalThis.fetch = originalFetch; });
  for (const [status, expected] of [[401, "Your admin session has expired."], [403, "You do not have permission"]]) {
    globalThis.fetch = async () => new Response(null, { status });
    await assert.rejects(listCommentReports("PENDING"), (error) => {
      assert.ok(error instanceof CommentReportsApiError);
      assert.equal(error.status, status);
      assert.ok(error.message.startsWith(expected));
      return true;
    });
  }
});

test("loads existing report detail including nullable identity and resolution fields", async (t) => {
  const originalFetch = globalThis.fetch;
  let request;
  const pendingDetail = {
    id: 8,
    commentId: 3,
    commentAvailable: true,
    reporterUsername: "reporter",
    category: "SPAM",
    status: "PENDING",
    createdAt: "2026-11-26T10:00:00Z",
    resolvedAt: null,
    resolverUsername: null,
    commentBody: "Reported text",
    commentAuthorUsername: "author",
    targetType: "NOVEL",
    targetId: 14,
    parentCommentId: null,
  };
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json(pendingDetail);
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  assert.deepEqual(await getCommentReport(8), pendingDetail);
  assert.equal(request.url, "/api/admin/comment-reports/8");
  assert.equal(request.options.credentials, "same-origin");
});

test("report details display identities and only show resolution fields for handled reports", async () => {
  const page = await readFile(new URL("../src/app/admin/comment-reports/page.tsx", import.meta.url), "utf8");
  const api = await readFile(new URL("../src/components/admin/comment-reports-api.ts", import.meta.url), "utf8");
  assert.match(page, /getCommentReport\(reportId\)/);
  assert.match(page, /Reported by/);
  assert.match(page, /Comment author/);
  assert.match(page, /reporterUsername \?\? "Unavailable"/);
  assert.match(page, /commentAuthorUsername \?\? "Unavailable"/);
  assert.match(page, /commentAvailable/);
  assert.match(page, /associated comment is no longer available/i);
  assert.match(page, /original text and author cannot be retrieved/i);
  assert.match(page, /reportDetails\[report\.id\]\.status !== "PENDING"/);
  assert.match(page, /Resolved by/);
  assert.match(page, /Resolved at/);
  assert.match(page, /resolverUsername \?\? "Unavailable"/);
  assert.match(page, /formatDate\(reportDetails\[report\.id\]\.resolvedAt\)/);
  assert.match(api, /resolvedAt: string \| null/);
  assert.match(api, /commentAuthorUsername: string \| null/);
  assert.match(api, /commentAvailable: boolean/);
});

test("deleted-comment report detail preserves report metadata without displaying unavailable comment content", async (t) => {
  const originalFetch = globalThis.fetch;
  const deletedCommentDetail = {
    id: 9,
    commentId: 33,
    commentAvailable: false,
    reporterUsername: "reporter",
    category: "ABUSE",
    status: "ACTIONED",
    createdAt: "2026-11-26T10:00:00Z",
    resolvedAt: "2026-11-26T11:00:00Z",
    resolverUsername: "admin",
    commentBody: null,
    commentAuthorUsername: null,
    targetType: null,
    targetId: null,
    parentCommentId: null,
  };
  globalThis.fetch = async () => Response.json(deletedCommentDetail);
  t.after(() => { globalThis.fetch = originalFetch; });
  const result = await getCommentReport(9);
  assert.equal(result.id, 9);
  assert.equal(result.commentId, 33);
  assert.equal(result.commentAvailable, false);
  assert.equal(result.commentBody, null);
  assert.equal(result.commentAuthorUsername, null);
  assert.equal(result.resolverUsername, "admin");
  assert.equal(result.resolvedAt, "2026-11-26T11:00:00Z");
});
