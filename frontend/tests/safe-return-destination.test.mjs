import assert from "node:assert/strict";
import test from "node:test";
import { safeReturnDestination } from "../src/lib/safe-return-destination.ts";

test("preserves an internal chapter URL including query and fragment", () => {
  assert.equal(
    safeReturnDestination("/novels/42/chapters/17?source=updates#chapter"),
    "/novels/42/chapters/17?source=updates#chapter",
  );
});

test("preserves valid Support Author sources through login", () => {
  for (const value of [
    "/support-author?sourceType=AUTHOR_PROFILE&authorUsername=Writer",
    "/support-author?sourceType=NOVEL&novelId=42",
    "/support-author?sourceType=CHAPTER&novelId=42&chapterId=17",
  ]) {
    assert.equal(safeReturnDestination(value), value);
  }
});

test("rejects external, protocol-relative, malformed, and unsupported destinations", () => {
  for (const value of [
    "https://example.com/",
    "//example.com/",
    "/\\example.com/",
    "/login?returnTo=/",
    "/novels/not-a-number/chapters/17",
    "/support-author?sourceType=AUTHOR_PROFILE&authorUsername=",
    "/support-author?sourceType=NOVEL&novelId=0",
    "/support-author?sourceType=CHAPTER&chapterId=17",
    "/support-author?sourceType=CHAPTER&chapterId=17&unexpected=value",
    "/support-author?sourceType=CHAPTER&chapterId=17&novelId=42&novelId=43",
    "/support-author?sourceType=NOVEL&novelId=42&novelId=43",
    null,
  ]) {
    assert.equal(safeReturnDestination(value), "/");
  }
});
