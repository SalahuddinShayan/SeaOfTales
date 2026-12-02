import assert from "node:assert/strict";
import test from "node:test";
import {
  getAdminNovel,
  getNovelOptions,
  listAdminNovelAuthors,
  updateAdminNovel,
  NovelAdminApiError,
} from "../src/components/admin/novel-admin-api.ts";
import { readFile } from "node:fs/promises";

test("edit API loads existing values, Author options, and the existing status options", async (t) => {
  const originalFetch = globalThis.fetch;
  const requests = [];
  globalThis.fetch = async (url, options) => {
    requests.push({ url, options });
    if (url === "/api/admin/novels/17") {
      return Response.json({ id: 17, title: "Novel", authorUsername: "writer", sourceLanguage: "JAPANESE", description: "Description", coverUrl: null, status: "ONGOING" });
    }
    if (url === "/api/admin/novels/authors") return Response.json([{ username: "writer", enabled: true }]);
    return Response.json({ sourceLanguages: ["ENGLISH", "JAPANESE", "KOREAN"], statuses: ["UPCOMING", "ONGOING", "DROPPED", "HIATUS", "COMPLETED"] });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const [novel, authors, options] = await Promise.all([
    getAdminNovel(17), listAdminNovelAuthors(), getNovelOptions(),
  ]);
  assert.equal(novel.authorUsername, "writer");
  assert.equal(novel.description, "Description");
  assert.equal(authors[0].enabled, true);
  assert.deepEqual(options.statuses, ["UPCOMING", "ONGOING", "DROPPED", "HIATUS", "COMPLETED"]);
  assert.ok(requests.every(({ options: init }) => init.credentials === "same-origin" && init.cache === "no-store"));
});

test("novel update sends existing form values as multipart PUT and reports API failures", async (t) => {
  const originalFetch = globalThis.fetch;
  let request;
  globalThis.fetch = async (url, options) => {
    request = { url, options };
    return Response.json({ id: 17, title: "Updated", authorUsername: "writer_2", status: "COMPLETED" });
  };
  t.after(() => { globalThis.fetch = originalFetch; });

  const payload = new FormData();
  payload.set("title", "Updated");
  payload.set("authorUsername", "writer_2");
  payload.set("status", "COMPLETED");
  const result = await updateAdminNovel(17, payload);
  assert.equal(request.url, "/api/admin/novels/17");
  assert.equal(request.options.method, "PUT");
  assert.equal(request.options.body.get("authorUsername"), "writer_2");
  assert.equal(request.options.body.get("status"), "COMPLETED");
  assert.equal(result.title, "Updated");

  globalThis.fetch = async () => Response.json({ message: "Select a registered Author." }, { status: 400 });
  await assert.rejects(updateAdminNovel(17, payload), (error) => {
    assert.ok(error instanceof NovelAdminApiError);
    assert.equal(error.status, 400);
    assert.match(error.message, /registered Author/);
    return true;
  });
});

test("novel list links to an Admin edit page with populated fields and selectors", async () => {
  const [list, editPage] = await Promise.all([
    readFile(new URL("../src/app/admin/novels/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../src/app/admin/novels/[novelId]/edit/page.tsx", import.meta.url), "utf8"),
  ]);
  assert.match(list, /novel\.id.*\/edit/);
  assert.match(editPage, /AuthGate mode="admin"/);
  assert.match(editPage, /getAdminNovel\(novelId/);
  assert.match(editPage, /listAdminNovelAuthors\(/);
  assert.match(editPage, /options\.statuses\.map/);
  assert.match(editPage, /currentNovel\.title/);
  for (const field of ["Title", "Author", "Source language", "Novel status"]) {
    assert.match(editPage, new RegExp(`${field} <span aria-hidden="true" className="font-semibold text-rose-300">\\*</span>`));
  }
  assert.match(editPage, /Fields marked <span className="font-semibold text-rose-300">\*<\/span> are required\./);
  assert.match(editPage, /maxLength=\{255\}/);
  assert.match(editPage, /disabled=\{submitting \|\| loading\}/);
  assert.match(editPage, /role="alert"/);
  assert.match(editPage, /role="status"/);
});
