import assert from "node:assert/strict";
import test from "node:test";
import { readFile } from "node:fs/promises";
import { updatePromptInstruction } from "../src/components/admin/prompt-instructions-api.ts";

test("update API sends editable instruction values to the record endpoint", async (t) => {
  const originalFetch = globalThis.fetch;
  let request;
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json({ id: 8, enabled: false, instruction: "Updated" });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const result = await updatePromptInstruction(8, {
    scope: "GLOBAL", language: null, novelId: null, instruction: "Updated", priority: 4, enabled: false,
  });
  assert.equal(request.url, "/api/prompt-instructions/8");
  assert.equal(request.options.method, "PUT");
  assert.equal(request.options.credentials, "same-origin");
  assert.equal(request.options.cache, "no-store");
  assert.equal("id" in JSON.parse(request.options.body), false);
  assert.equal(result.enabled, false);
});

test("update API exposes backend validation and authorization messages", async (t) => {
  const originalFetch = globalThis.fetch;
  t.after(() => { globalThis.fetch = originalFetch; });
  globalThis.fetch = async () => Response.json({ message: "Priority must be zero or greater." }, { status: 400 });
  await assert.rejects(updatePromptInstruction(8, {
    scope: "GLOBAL", language: null, novelId: null, instruction: "Updated", priority: -1, enabled: true,
  }), /Priority must be zero or greater/);
});

test("instruction page supports edit, cancel, status updates, refresh, and retains create flow", async () => {
  const page = await readFile(new URL("../src/components/admin/PromptInstructionsPage.tsx", import.meta.url), "utf8");
  assert.match(page, /startEditing\(item\)/);
  assert.match(page, /setScope\(item\.scope\)/);
  assert.match(page, /setInstruction\(item\.instruction\)/);
  assert.match(page, /setPriority\(String\(item\.priority\)\)/);
  assert.match(page, /setEnabled\(item\.enabled\)/);
  assert.match(page, /Cancel Editing/);
  assert.match(page, /toggleEnabled\(item\)/);
  assert.match(page, /await loadData\(\)/);
  assert.match(page, /fetch\("\/api\/prompt-instructions",\s*\{\s*method: "POST"/);
  assert.match(page, /setError\(submitError instanceof Error \? submitError\.message/);
});
