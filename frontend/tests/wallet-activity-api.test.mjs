import assert from "node:assert/strict";
import test from "node:test";
import { listAdminWalletActivity, WalletActivityApiError } from "../src/components/admin/wallet-activity-api.ts";
import { readFile } from "node:fs/promises";

test("Admin wallet activity requests paginated platform ledger with session credentials", async (t) => {
  const originalFetch = globalThis.fetch;
  let request;
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json({ content: [], page: 1, size: 10, totalElements: 11, totalPages: 2 });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const result = await listAdminWalletActivity(1, 10);
  assert.equal(request.url, "/api/admin/wallet-activity?page=1&size=10");
  assert.equal(request.options.credentials, "same-origin");
  assert.equal(request.options.cache, "no-store");
  assert.deepEqual(result, { content: [], page: 1, size: 10, totalElements: 11, totalPages: 2 });
});

test("wallet activity API surfaces authorization and server errors", async (t) => {
  const originalFetch = globalThis.fetch;
  t.after(() => { globalThis.fetch = originalFetch; });
  for (const [status, message] of [[401, "session has expired"], [403, "permission"], [500, "Wallet activity could not be loaded"]]) {
    globalThis.fetch = async () => new Response(null, { status });
    await assert.rejects(listAdminWalletActivity(), (error) => {
      assert.ok(error instanceof WalletActivityApiError);
      assert.equal(error.status, status);
      assert.match(error.message, new RegExp(message, "i"));
      return true;
    });
  }
});

test("Admin wallet activity page renders signed direction and operational references", async () => {
  const page = await readFile(new URL("../src/app/admin/wallet-activity/page.tsx", import.meta.url), "utf8");
  const navigation = await readFile(new URL("../src/components/admin/AdminNavigation.tsx", import.meta.url), "utf8");
  assert.match(page, /AuthGate mode="admin"/);
  assert.match(page, /listAdminWalletActivity\(page, PAGE_SIZE/);
  assert.match(page, /entry\.amount > 0 \? "Credit" : entry\.amount < 0 \? "Debit"/);
  assert.match(page, /entry\.amount > 0 \? "\+" : entry\.amount < 0 \? "−" : ""/);
  assert.match(page, /<SeashellAmount amount=\{Math\.abs\(entry\.amount\)\} \/>/);
  assert.match(page, /Balance after: <SeashellAmount amount=\{entry\.balanceAfter\} \/>/);
  assert.match(page, /entry\.transactionType\.replaceAll/);
  assert.match(page, /entry\.balanceAfter/);
  assert.match(page, /entry\.actor/);
  assert.match(page, /entry\.creditReason/);
  assert.match(page, /entry\.creditNote/);
  assert.match(page, /entry\.relatedPurchaseId/);
  assert.match(page, /entry\.relatedGiftId/);
  assert.match(page, /Loading wallet activity/);
  assert.match(page, /No wallet transactions have been recorded/);
  assert.match(page, /role="alert"/);
  assert.match(page, /Try again/);
  assert.match(page, /aria-label="Wallet activity pages"/);
  assert.match(navigation, /href: "\/admin\/wallet-activity", label: "Wallet activity"/);
});
