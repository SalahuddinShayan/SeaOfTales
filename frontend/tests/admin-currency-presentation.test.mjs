import assert from "node:assert/strict";
import test from "node:test";
import { readFile } from "node:fs/promises";

async function source(path) {
  return readFile(new URL(path, import.meta.url), "utf8");
}

test("Admin purchase and entitlement amounts use the shared Seashell display", async () => {
  const purchases = await source("../src/app/admin/purchases/page.tsx");
  const entitlements = await source("../src/app/admin/entitlements/page.tsx");

  assert.match(purchases, /import \{ SeashellAmount \} from "@\/components\/content\/EarlyAccessIndicators"/);
  assert.match(purchases, /<SeashellAmount amount=\{purchase\.amountCharged\} \/>/);
  assert.match(purchases, /<SeashellAmount amount=\{Math\.abs\(purchase\.walletLedgerEntry\.amount\)\} \/>/);
  assert.match(purchases, /purchase\.walletLedgerEntry\.amount > 0 \? "\+" : purchase\.walletLedgerEntry\.amount < 0 \? "−" : ""/);
  assert.doesNotMatch(purchases, /purchase\.currencyId/);

  assert.match(entitlements, /<SeashellAmount amount=\{item\.purchase\.amountCharged\} \/>/);
  assert.match(entitlements, /<SeashellAmount amount=\{item\.originalPrice\} \/>/);
  assert.match(entitlements, /<SeashellAmount amount=\{item\.reconciledPrice\} \/>/);
  assert.match(entitlements, /<SeashellAmount amount=\{item\.cumulativePriceCredits\} \/>/);
  assert.doesNotMatch(entitlements, /item\.purchase\.currencyId|credits/);
});

test("Admin wallet activity keeps transaction types while showing signed Seashell amounts", async () => {
  const activity = await source("../src/app/admin/wallet-activity/page.tsx");
  const wallet = await source("../src/app/admin/wallet/page.tsx");

  for (const page of [activity, wallet]) {
    assert.match(page, /SeashellAmount/);
    assert.match(page, /entry\.amount > 0 \? "\+" : entry\.amount < 0 \? "−" : ""/);
    assert.match(page, /Math\.abs\(entry\.amount\)/);
    assert.match(page, /SeashellAmount amount=\{entry\.balanceAfter\}/);
    assert.match(page, /entry\.transactionType\.replaceAll\("_", " "\)/);
  }

  assert.match(activity, /entry\.amount > 0 \? "Credit" : entry\.amount < 0 \? "Debit" : "No change"/);
  assert.match(wallet, /New balance: \$\{body\.resultingBalance\} Seashells/);
  assert.doesNotMatch(activity, /entry\.currencyId/);
});

test("signed wallet presentation preserves positive, negative, and zero sign rules", async () => {
  const activity = await source("../src/app/admin/wallet-activity/page.tsx");
  assert.match(activity, /entry\.amount > 0 \? "\+" : entry\.amount < 0 \? "−" : ""/);
  assert.match(activity, /Math\.abs\(entry\.amount\)/);
  assert.match(activity, /entry\.amount > 0 \? "Credit" : entry\.amount < 0 \? "Debit" : "No change"/);
});
