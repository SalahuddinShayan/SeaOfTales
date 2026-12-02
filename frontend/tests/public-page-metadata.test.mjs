import test from "node:test";
import assert from "node:assert/strict";
import { createNovelMetadata, createPageMetadata, publicPageMetadata } from "../src/lib/public-page-metadata.ts";
import { canonicalSiteUrl } from "../src/lib/site-config.mjs";

const expectedPages = {
  home: "/",
  novels: "/novels",
  updates: "/updates",
  authors: "/authors",
  about: "/about",
  contact: "/contact",
  faq: "/faq",
  terms: "/terms",
  privacy: "/privacy",
  copyright: "/copyright",
  contentPolicy: "/content-policy",
};

test("static public metadata has distinct descriptions and canonical routes", () => {
  const descriptions = new Set();
  for (const [key, path] of Object.entries(expectedPages)) {
    const metadata = publicPageMetadata[key];
    assert.ok(metadata.title);
    assert.ok(metadata.description.length > 20);
    assert.equal(metadata.alternates.canonical, `https://seaoftales.com${path}`);
    descriptions.add(metadata.description);
  }
  assert.equal(descriptions.size, Object.keys(expectedPages).length);
  assert.deepEqual(publicPageMetadata.home.title, { absolute: "Sea of Tales" });
});

test("novel metadata uses the public API title and synopsis with a numeric canonical route", async () => {
  let requested;
  const metadata = await createNovelMetadata("42", async (url, init) => {
    requested = { url, init };
    return new Response(JSON.stringify({
      novel: { id: 42, title: "Moonlit Harbor", description: "<p>A cartographer follows <strong>strange tides</strong>.</p>" },
      chapters: [{ id: 6, accessState: "EARLY_ACCESS_PAYWALL", title: "Private preview" }],
    }), { status: 200 });
  }, "https://api.example.test/api");

  assert.deepEqual(metadata.title, { absolute: "Moonlit Harbor | Sea of Tales" });
  assert.equal(metadata.description, "A cartographer follows strange tides.");
  assert.equal(metadata.alternates.canonical, "https://seaoftales.com/novels/42");
  assert.equal(requested.url, "https://api.example.test/api/novels/42/public");
  assert.equal(requested.init.cache, "no-store");
});

test("novel metadata safely falls back for unavailable, missing, and invalid API data", async () => {
  const unavailable = await createNovelMetadata("7", async () => { throw new Error("API unavailable"); }, "https://api.example.test/api");
  assert.deepEqual(unavailable.title, { absolute: "Novel | Sea of Tales" });
  assert.equal(unavailable.alternates.canonical, "https://seaoftales.com/novels/7");

  const missingSynopsis = await createNovelMetadata("8", async () => new Response(
    JSON.stringify({ novel: { id: 8, title: "  <i>Paper Stars</i>  ", description: "" } }),
    { status: 200 },
  ), "https://api.example.test/api");
  assert.deepEqual(missingSynopsis.title, { absolute: "Paper Stars | Sea of Tales" });
  assert.match(missingSynopsis.description, /Paper Stars/);

  let calls = 0;
  const invalidId = await createNovelMetadata("../secret", async () => { calls += 1; throw new Error("must not fetch"); }, "https://api.example.test/api");
  assert.equal(calls, 0);
  assert.equal(invalidId.alternates.canonical, "https://seaoftales.com/novels");
});

test("canonical base configuration is shared with the sitemap setting", () => {
  const previous = process.env.SITE_URL;
  process.env.SITE_URL = "https://preview.example.test/subpath/";
  try {
    assert.equal(canonicalSiteUrl(), "https://preview.example.test");
    assert.equal(createPageMetadata("Novels", "Browse novels.", "/novels", canonicalSiteUrl()).alternates.canonical,
      "https://preview.example.test/novels");
  } finally {
    if (previous === undefined) delete process.env.SITE_URL;
    else process.env.SITE_URL = previous;
  }
});
