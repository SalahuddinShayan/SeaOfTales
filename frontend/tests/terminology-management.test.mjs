import assert from "node:assert/strict";
import test from "node:test";
import { readFile } from "node:fs/promises";
import { filterTerminology, updateTerminology } from "../src/components/admin/terminology-api.ts";

const entries = [
  { id: 1, scope: "LANGUAGE", sourceTerm: "Moon", translatedTerm: "Tsuki", enabled: true },
  { id: 2, scope: "NOVEL", sourceTerm: "Moon King", translatedTerm: "Lunar King", enabled: false },
  { id: 3, scope: "NOVEL", sourceTerm: "River", translatedTerm: "Kawa", enabled: true },
].map((entry) => ({ language: null, novelId: null, type: "OTHER", nameStyle: null, gender: null, notes: null, ...entry }));

test("search is case-insensitive and matches either term, combined with scope and status filters", () => {
  assert.deepEqual(filterTerminology(entries, "tSuKi", "ALL", "ALL").map((entry) => entry.id), [1]);
  assert.deepEqual(filterTerminology(entries, "moon", "NOVEL", "DISABLED").map((entry) => entry.id), [2]);
  assert.deepEqual(filterTerminology(entries, "moon", "LANGUAGE", "ENABLED").map((entry) => entry.id), [1]);
  assert.deepEqual(filterTerminology(entries, "missing", "ALL", "ALL"), []);
  assert.deepEqual(filterTerminology(entries, "", "ALL", "DISABLED").map((entry) => entry.id), [2]);
});

test("update API uses the existing entry route and sends editable fields only", async (t) => {
  const originalFetch = globalThis.fetch;
  let request;
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json({ id: 2, sourceTerm: "Moon King", enabled: false });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const result = await updateTerminology(2, {
    scope: "NOVEL", language: null, novelId: 3, sourceTerm: "Moon King", translatedTerm: "Lunar King",
    type: "OTHER", nameStyle: null, gender: null, notes: "note", enabled: false,
  });
  assert.equal(request.url, "/api/terminology/2");
  assert.equal(request.options.method, "PUT");
  assert.equal(request.options.credentials, "same-origin");
  assert.equal(request.options.cache, "no-store");
  assert.equal("id" in JSON.parse(request.options.body), false);
  assert.equal(result.enabled, false);
});

test("terminology management page wires editing, status actions, and combined filters", async () => {
  const page = await readFile(new URL("../src/components/admin/TerminologyPage.tsx", import.meta.url), "utf8");
  assert.match(page, /filterTerminology\(entries, search, scopeFilter, statusFilter\)/);
  assert.match(page, /onChange=\{\(event\) => setSearch\(event\.target\.value\)\}/);
  assert.match(page, /startEditing\(entry\)/);
  assert.match(page, /toggleEnabled\(entry\)/);
  assert.match(page, /Cancel Editing/);
  assert.match(page, /No terminology entries match these search and filter settings/);
  assert.match(page, /disabled=\{updatingId !== null \|\| submitting\}/);
});
