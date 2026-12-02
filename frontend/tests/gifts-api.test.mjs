import assert from "node:assert/strict";
import test from "node:test";
import { listAdminGifts, GiftsApiError } from "../src/components/admin/gifts-api.ts";
import { readFile } from "node:fs/promises";

test("Admin gift history requests server-side pagination with session credentials", async (t) => {
  const originalFetch = globalThis.fetch;
  let request;
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json({ content: [], page: 1, size: 10, totalElements: 10, totalPages: 1 });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const result = await listAdminGifts(1, 10);
  assert.equal(request.url, "/api/admin/gifts?page=1&size=10");
  assert.equal(request.options.credentials, "same-origin");
  assert.equal(request.options.cache, "no-store");
  assert.deepEqual(result, { content: [], page: 1, size: 10, totalElements: 10, totalPages: 1 });
});

test("gift history API surfaces authorization and server errors", async (t) => {
  const originalFetch = globalThis.fetch;
  t.after(() => { globalThis.fetch = originalFetch; });
  for (const [status, message] of [[401, "session has expired"], [403, "permission"], [500, "Gifts could not be loaded"]]) {
    globalThis.fetch = async () => new Response(null, { status });
    await assert.rejects(listAdminGifts(), (error) => {
      assert.ok(error instanceof GiftsApiError);
      assert.equal(error.status, status);
      assert.match(error.message, new RegExp(message, "i"));
      return true;
    });
  }
});

test("Admin gift history displays support context, amount, ledger, and operational states", async () => {
  const page = await readFile(new URL("../src/app/admin/gifts/page.tsx", import.meta.url), "utf8");
  const navigation = await readFile(new URL("../src/components/admin/AdminNavigation.tsx", import.meta.url), "utf8");
  assert.match(page, /AuthGate mode="admin"/);
  assert.match(page, /listAdminGifts\(page, PAGE_SIZE/);
  assert.match(page, /Loading gifts/);
  assert.match(page, /No support gifts have been recorded/);
  assert.match(page, /role="alert"/);
  assert.match(page, /setRetry\(\(value\) => value \+ 1\)/);
  assert.match(page, /aria-label="Gift pages"/);
  assert.match(page, /changePage\(page - 1\)/);
  assert.match(page, /changePage\(page \+ 1\)/);
  assert.match(page, /gift\.sender\.username/);
  assert.match(page, /gift\.recipientAuthor\.username/);
  assert.match(page, /gift\.pearlQuantity/);
  assert.match(page, /gift\.seashellsSpent/);
  assert.match(page, /sourceLabel\(gift\)/);
  assert.match(page, /gift\.walletLedgerEntryId/);
  assert.match(page, /not Author earnings, wallet credits, or payouts/);
  assert.match(navigation, /href: "\/admin\/gifts", label: "Gifts"/);
});
