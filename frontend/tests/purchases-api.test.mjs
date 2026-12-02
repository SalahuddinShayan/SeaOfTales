import assert from "node:assert/strict";
import test from "node:test";
import { listAdminPurchases, PurchasesApiError } from "../src/components/admin/purchases-api.ts";
import { readFile } from "node:fs/promises";

test("Admin purchase history requests server-side pagination with session credentials", async (t) => {
  const originalFetch = globalThis.fetch;
  let request;
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json({ content: [], page: 2, size: 5, totalElements: 12, totalPages: 3 });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const page = await listAdminPurchases(2, 5);
  assert.equal(request.url, "/api/admin/purchases?page=2&size=5");
  assert.equal(request.options.credentials, "same-origin");
  assert.equal(request.options.cache, "no-store");
  assert.deepEqual(page, { content: [], page: 2, size: 5, totalElements: 12, totalPages: 3 });
});

test("purchase history API surfaces authorization and server errors", async (t) => {
  const originalFetch = globalThis.fetch;
  t.after(() => { globalThis.fetch = originalFetch; });
  for (const [status, message] of [[401, "session has expired"], [403, "permission"], [500, "Purchases could not be loaded"]]) {
    globalThis.fetch = async () => new Response(null, { status });
    await assert.rejects(listAdminPurchases(), (error) => {
      assert.ok(error instanceof PurchasesApiError);
      assert.equal(error.status, status);
      assert.match(error.message, new RegExp(message, "i"));
      return true;
    });
  }
});

test("Admin purchases page covers record details, loading, empty, error, retry, and paging states", async () => {
  const page = await readFile(new URL("../src/app/admin/purchases/page.tsx", import.meta.url), "utf8");
  const navigation = await readFile(new URL("../src/components/admin/AdminNavigation.tsx", import.meta.url), "utf8");
  assert.match(page, /AuthGate mode="admin"/);
  assert.match(page, /listAdminPurchases\(page, PAGE_SIZE/);
  assert.match(page, /Loading purchases/);
  assert.match(page, /No chapter purchases have been recorded/);
  assert.match(page, /role="alert"/);
  assert.match(page, /setRetry\(\(value\) => value \+ 1\)/);
  assert.match(page, /aria-label="Purchase pages"/);
  assert.match(page, /changePage\(page - 1\)/);
  assert.match(page, /changePage\(page \+ 1\)/);
  assert.match(page, /purchase\.buyer\.username/);
  assert.match(page, /purchase\.novelTitle/);
  assert.match(page, /purchase\.chapterNumber/);
  assert.match(page, /purchase\.walletLedgerEntryId/);
  assert.match(page, /purchase\.entitlement/);
  assert.match(navigation, /href: "\/admin\/purchases", label: "Purchases"/);
});
