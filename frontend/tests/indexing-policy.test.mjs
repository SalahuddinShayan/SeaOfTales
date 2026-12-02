import test from "node:test";
import assert from "node:assert/strict";
import { buildRobotsPolicy, CRAWLABLE_NOINDEX_PATHS, DISALLOWED_CRAWL_PATHS, PUBLIC_CRAWL_PATHS } from "../src/lib/indexing-policy.ts";
import { createChapterMetadata, privateRouteMetadata, publicPageMetadata } from "../src/lib/public-page-metadata.ts";
import { buildSitemap } from "../src/lib/sitemap.ts";
import { readFile } from "node:fs/promises";
import { resolve } from "node:path";

test("robots policy allows public paths, disallows private route families, and uses shared sitemap origin", () => {
  const policy = buildRobotsPolicy("https://preview.example.test/");
  assert.deepEqual(policy.rules.allow, [...PUBLIC_CRAWL_PATHS, ...CRAWLABLE_NOINDEX_PATHS]);
  assert.deepEqual(policy.rules.disallow, DISALLOWED_CRAWL_PATHS);
  assert.equal(policy.sitemap, "https://preview.example.test/sitemap.xml");
  for (const expected of ["/author", "/admin", "/novels/new"]) {
    assert.ok(policy.rules.disallow.includes(expected));
  }
  for (const expected of ["/login", "/register", "/forgot-password", "/reset-password", "/account", "/library", "/support-author", "/invite", "/profiles"]) {
    assert.ok(policy.rules.allow.includes(expected));
  }
  assert.equal(DISALLOWED_CRAWL_PATHS.some((path) => CRAWLABLE_NOINDEX_PATHS.includes(path)), false);
  assert.equal(policy.rules.disallow.some((path) => path.includes("chapters")), false);
});

test("private route metadata is noindex while public route metadata remains indexable", () => {
  assert.deepEqual(privateRouteMetadata.robots, { index: false, follow: false });
  for (const metadata of Object.values(publicPageMetadata)) {
    assert.equal(metadata.robots, undefined);
  }
});

test("private route families attach the shared noindex metadata", async () => {
  const layouts = [
    "src/app/account/layout.tsx",
    "src/app/library/layout.tsx",
    "src/app/support-author/layout.tsx",
    "src/app/login/layout.tsx",
    "src/app/register/layout.tsx",
    "src/app/forgot-password/layout.tsx",
    "src/app/reset-password/layout.tsx",
    "src/app/invite/layout.tsx",
    "src/app/profiles/layout.tsx",
  ];
  for (const layout of layouts) {
    const source = await readFile(resolve(process.cwd(), layout), "utf8");
    assert.match(source, /metadata:\s*Metadata\s*=\s*privateRouteMetadata/);
  }
  const chapterLayout = await readFile(resolve(process.cwd(), "src/app/novels/[novelId]/chapters/[chapterId]/layout.tsx"), "utf8");
  assert.match(chapterLayout, /createChapterMetadata/);
});

test("crawl-prevention routes do not rely on noindex metadata", async () => {
  for (const layout of ["src/app/admin/layout.tsx", "src/app/author/layout.tsx"]) {
    const source = await readFile(resolve(process.cwd(), layout), "utf8");
    assert.doesNotMatch(source, /privateRouteMetadata/);
  }
  await assert.rejects(readFile(resolve(process.cwd(), "src/app/novels/new/layout.tsx"), "utf8"), { code: "ENOENT" });
});

test("chapter reader metadata indexes only chapters readable to an anonymous visitor", async () => {
  const apiBase = "https://api.example.test/api";
  const released = await createChapterMetadata("5", "13", async () => new Response(JSON.stringify({
    outcome: "READABLE",
    reader: {
      novel: { id: 5, title: "Tidal Letters" },
      chapter: { id: 13, chapterNumber: "2", title: "The First Crossing", content: "not copied into metadata" },
    },
  }), { status: 200 }), apiBase);
  assert.deepEqual(released.title, { absolute: "Tidal Letters — Chapter 2: The First Crossing | Sea of Tales" });
  assert.equal(released.alternates.canonical, "https://seaoftales.com/novels/5/chapters/13");
  assert.equal(released.robots, undefined);
  assert.ok(!released.description.includes("not copied"));

  for (const outcome of ["PURCHASE_REQUIRED", "TEMPORARILY_UNAVAILABLE", "NOT_FOUND", "UNSUPPORTED_ACCESS_MODE"]) {
    const privateChapter = await createChapterMetadata("5", "14", async () => new Response(
      JSON.stringify({ outcome, reader: null }), { status: 200 },
    ), apiBase);
    assert.deepEqual(privateChapter.robots, { index: false, follow: false });
  }

  const failedLookup = await createChapterMetadata("5", "15", async () => new Response("", { status: 503 }), apiBase);
  assert.deepEqual(failedLookup.robots, { index: false, follow: false });
});

test("sitemap contains only public pages, novels, and released chapters", async () => {
  const fetcher = async (url) => {
    if (url.includes("catalog")) return new Response(JSON.stringify({ content: [{ id: 9 }], totalPages: 1 }), { status: 200 });
    return new Response(JSON.stringify({ chapters: [
      { id: 3, accessState: "RELEASED" },
      { id: 4, accessState: "EARLY_ACCESS_PAYWALL" },
    ] }), { status: 200 });
  };
  const urls = (await buildSitemap("https://seaoftales.com", "https://api.example.test/api", fetcher)).map(({ url }) => url);
  assert.ok(urls.includes("https://seaoftales.com/novels/9"));
  assert.ok(urls.includes("https://seaoftales.com/novels/9/chapters/3"));
  assert.ok(!urls.some((url) => /\/(account|library|author|admin|support-author|login|register)(\/|$)/.test(new URL(url).pathname)));
  assert.ok(!urls.includes("https://seaoftales.com/novels/9/chapters/4"));
});
