import test from "node:test";
import assert from "node:assert/strict";
import { buildSitemap } from "../src/lib/sitemap.ts";

const origin = "https://seaoftales.com";
const apiBase = "http://backend.test/api";

function response(body, status = 200) {
  return new Response(JSON.stringify(body), { status, headers: { "content-type": "application/json" } });
}

test("builds canonical static and numeric novel/chapter URLs, excluding paywalled chapters", async () => {
  const requests = [];
  const fetcher = async (url) => {
    requests.push(url);
    if (url.includes("catalog")) return response({ content: [{ id: 12 }], totalPages: 1 });
    return response({ chapters: [
      { id: 34, accessState: "RELEASED", updatedAt: "2026-11-28T10:00:00Z" },
      { id: 35, accessState: "EARLY_ACCESS_PAYWALL" },
      { id: 36, accessState: "TEMPORARILY_UNAVAILABLE" },
    ] });
  };

  const sitemap = await buildSitemap(origin, apiBase, fetcher);
  const urls = sitemap.map((entry) => entry.url);
  assert.ok(urls.includes(`${origin}/`));
  assert.ok(urls.includes(`${origin}/terms`));
  assert.ok(urls.includes(`${origin}/content-policy`));
  assert.ok(urls.includes(`${origin}/novels/12`));
  assert.ok(urls.includes(`${origin}/novels/12/chapters/34`));
  assert.ok(!urls.includes(`${origin}/novels/12/chapters/35`));
  assert.ok(!urls.includes(`${origin}/novels/12/chapters/36`));
  assert.ok(sitemap.find((entry) => entry.url.endsWith("/chapters/34")).lastModified instanceof Date);
  assert.equal(requests[0], `${apiBase}/novels/catalog?page=0&size=100`);
});

test("paginates all catalog pages and preserves novels when a detail API is unavailable", async () => {
  const fetcher = async (url) => {
    if (url.includes("catalog?page=0")) return response({ content: [{ id: 1 }], totalPages: 2 });
    if (url.includes("catalog?page=1")) return response({ content: [{ id: 2 }], totalPages: 2 });
    return response({}, 503);
  };
  const urls = (await buildSitemap(origin, apiBase, fetcher)).map((entry) => entry.url);
  assert.ok(urls.includes(`${origin}/novels/1`));
  assert.ok(urls.includes(`${origin}/novels/2`));
  assert.ok(!urls.some((url) => url.includes("/chapters/")));
});

test("returns static routes when catalog data is unavailable and omits invalid site URLs", async () => {
  const urls = (await buildSitemap(origin, apiBase, async () => response({}, 503))).map((entry) => entry.url);
  assert.ok(urls.includes(`${origin}/about`));
  assert.equal(urls.some((url) => url.includes("/novels/")), false);
  assert.deepEqual(await buildSitemap(undefined, apiBase, async () => response({})), []);
  assert.deepEqual(await buildSitemap("javascript:alert(1)", apiBase, async () => response({})), []);
});
