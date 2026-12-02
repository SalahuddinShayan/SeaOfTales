import assert from "node:assert/strict";
import test from "node:test";
import { listAdminEntitlements, EntitlementsApiError } from "../src/components/admin/entitlements-api.ts";
import { readFile } from "node:fs/promises";

test("Admin entitlement history requests server pagination with session credentials", async (t) => {
  const originalFetch = globalThis.fetch;
  let request;
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json({ content: [], page: 1, size: 10, totalElements: 11, totalPages: 2 });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const result = await listAdminEntitlements(1, 10);
  assert.equal(request.url, "/api/admin/entitlements?page=1&size=10");
  assert.equal(request.options.credentials, "same-origin");
  assert.equal(request.options.cache, "no-store");
  assert.deepEqual(result, { content: [], page: 1, size: 10, totalElements: 11, totalPages: 2 });
});

test("entitlement history API surfaces authorization and server errors", async (t) => {
  const originalFetch = globalThis.fetch;
  t.after(() => { globalThis.fetch = originalFetch; });
  for (const [status, message] of [[401, "session has expired"], [403, "permission"], [500, "Entitlements could not be loaded"]]) {
    globalThis.fetch = async () => new Response(null, { status });
    await assert.rejects(listAdminEntitlements(), (error) => {
      assert.ok(error instanceof EntitlementsApiError);
      assert.equal(error.status, status);
      assert.match(error.message, new RegExp(message, "i"));
      return true;
    });
  }
});

test("Admin entitlement page presents records, purchase basis, policy caveat, and paging states", async () => {
  const page = await readFile(new URL("../src/app/admin/entitlements/page.tsx", import.meta.url), "utf8");
  const navigation = await readFile(new URL("../src/components/admin/AdminNavigation.tsx", import.meta.url), "utf8");
  assert.match(page, /AuthGate mode="admin"/);
  assert.match(page, /listAdminEntitlements\(page, PAGE_SIZE/);
  assert.match(page, /Loading entitlements/);
  assert.match(page, /No chapter entitlements have been recorded/);
  assert.match(page, /role="alert"/);
  assert.match(page, /Try again/);
  assert.match(page, /aria-label="Entitlement pages"/);
  assert.match(page, /changePage\(page - 1\)/);
  assert.match(page, /changePage\(page \+ 1\)/);
  assert.match(page, /item\.purchaseId/);
  assert.match(page, /item\.purchase\.matchesEntitlement/);
  assert.match(page, /item\.reconciledEditionVersion/);
  assert.match(page, /released chapters are public without an entitlement/);
  assert.match(page, /temporary unavailability blocks access/);
  assert.match(navigation, /href: "\/admin\/entitlements", label: "Entitlements"/);
});
