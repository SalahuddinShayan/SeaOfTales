import assert from "node:assert/strict";
import test from "node:test";
import { getPerson, listPeople, PeopleApiError } from "../src/components/admin/people-api.ts";
import { readFile } from "node:fs/promises";

test("directory requests server pagination and optional username/email search", async (t) => {
  const originalFetch = globalThis.fetch;
  const requests = [];
  globalThis.fetch = async (url, options) => {
    requests.push({ url, options });
    return Response.json({ content: [], page: 1, size: 10, totalElements: 10, totalPages: 1 });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const result = await listPeople("  writer@example.com  ", 1, 10);
  assert.equal(requests[0].url, "/api/admin/people?page=1&size=10&search=writer%40example.com");
  assert.equal(requests[0].options.credentials, "same-origin");
  assert.equal(requests[0].options.cache, "no-store");
  assert.deepEqual(result, { content: [], page: 1, size: 10, totalElements: 10, totalPages: 1 });
});

test("user details request includes contribution pagination", async (t) => {
  const originalFetch = globalThis.fetch;
  let request;
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json({ id: 42, username: "writer", role: "AUTHOR", authorDetails: { assignedNovels: [], contributions: { content: [] } } });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const result = await getPerson(42, 2, 10);
  assert.equal(request.url, "/api/admin/people/42?contributionPage=2&contributionSize=10");
  assert.equal(result.id, 42);
});

test("API errors preserve useful authorization and not-found messages", async (t) => {
  const originalFetch = globalThis.fetch;
  t.after(() => { globalThis.fetch = originalFetch; });
  for (const [status, expected] of [[401, "session has expired"], [403, "permission"], [404, "could not be found"]]) {
    globalThis.fetch = async () => new Response(null, { status });
    await assert.rejects(getPerson(5), (error) => {
      assert.ok(error instanceof PeopleApiError);
      assert.equal(error.status, status);
      assert.ok(error.message.includes(expected));
      return true;
    });
  }
});

test("People routes use the Admin gate and shared navigation recognizes nested details", async () => {
  const [directory, details, navigation] = await Promise.all([
    readFile(new URL("../src/app/admin/people/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../src/app/admin/people/[userId]/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../src/components/admin/AdminNavigation.tsx", import.meta.url), "utf8"),
  ]);
  assert.match(directory, /AuthGate mode="admin"/);
  assert.match(directory, /href=\{`\/admin\/people\/\$\{person\.id\}`\}/);
  assert.match(details, /AuthGate mode="admin"/);
  assert.match(details, /person\.authorDetails &&/);
  assert.match(navigation, /href: "\/admin\/people", label: "People"/);
  assert.match(navigation, /pathname\.startsWith\(`\$\{item\.href\}\/`\)/);
});
