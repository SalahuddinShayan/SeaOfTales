import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { File } from "node:buffer";
import test from "node:test";
import {
  ProfilePictureApiError,
  updateProfilePicture,
  validateProfilePicture,
} from "../src/components/profiles/profile-picture-api.ts";

test("profile-picture validation accepts supported non-empty images up to one megabyte", () => {
  assert.equal(validateProfilePicture({ size: 10, type: "image/png" }), null);
  assert.equal(validateProfilePicture({ size: 1_048_576, type: "image/jpeg" }), null);
  assert.match(validateProfilePicture({ size: 0, type: "image/png" }) ?? "", /non-empty/);
  assert.match(validateProfilePicture({ size: 1_048_577, type: "image/png" }) ?? "", /1 MB/);
  assert.match(validateProfilePicture({ size: 10, type: "image/svg+xml" }) ?? "", /JPEG, PNG, or GIF/);
});

test("profile-picture update submits multipart data and returns the refreshed public profile", async (t) => {
  let request;
  t.mock.method(globalThis, "fetch", async (url, options) => {
    request = { url, options };
    return { ok: true, json: async () => ({ username: "reader", role: "READER", profilePicture: "/api/profiles/reader/picture" }) };
  });

  const result = await updateProfilePicture(new File([new Uint8Array([1])], "picture.png", { type: "image/png" }));
  assert.equal(request.url, "/api/profiles/me");
  assert.equal(request.options.method, "PATCH");
  assert.equal(request.options.credentials, "same-origin");
  assert.ok(request.options.body instanceof FormData);
  assert.equal(request.options.body.get("profilePicture").name, "picture.png");
  assert.equal(result.profilePicture, "/api/profiles/reader/picture");
});

test("profile-picture update returns a useful backend validation message", async (t) => {
  t.mock.method(globalThis, "fetch", async () => ({
    ok: false,
    status: 400,
    json: async () => ({ message: "Choose a valid JPEG, PNG, or GIF image." }),
  }));

  await assert.rejects(
    updateProfilePicture(new File(["bad"], "bad.png", { type: "image/png" })),
    (error) => error instanceof ProfilePictureApiError && /valid JPEG/.test(error.message),
  );
});

test("profile page provides an upload interaction and refreshes its displayed picture", () => {
  const source = readFileSync(new URL("../src/app/account/profile/page.tsx", import.meta.url), "utf8");
  const styles = readFileSync(new URL("../src/app/globals.css", import.meta.url), "utf8");
  assert.match(source, /type="file"/);
  assert.match(source, /Update profile picture/);
  assert.match(source, /setProfile\(updated\)/);
  assert.match(source, /setPictureVersion\(Date\.now\(\)\)/);
  assert.match(source, /role="alert"/);
  assert.match(source, /role="status"/);
  assert.match(styles, /\.profile-page\s*\{\s*box-sizing:\s*border-box;/);
  assert.match(styles, /\.profile-picture-form\s*>\s*\*\s*\{\s*min-width:\s*0;\s*max-width:\s*100%;/);
  assert.match(styles, /\.profile-picture-form input\[type="file"\]\s*\{\s*display:\s*block;\s*width:\s*100%;\s*box-sizing:\s*border-box;/);
});
