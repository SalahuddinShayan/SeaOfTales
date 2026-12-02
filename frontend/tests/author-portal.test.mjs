import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";
import {
  AUTHOR_CHAPTER_CONTENT_MAX_LENGTH,
  acceptAuthorChapterContentInput,
  authorPortalCopy,
  authorPortalDocumentLanguage,
  displayAuthorPortalNovelTitle,
  formatAuthorChapterSubmissionSuccess,
  isAuthorChapterContentTooLong,
  localizedDate,
  localizedNovelStatus,
  localizedSourceLanguage,
  localizedStatus,
  isValidPositiveChapterNumber,
  validateAuthorChapterSubmission,
  localizedAuthorChapterFieldError,
} from "../src/lib/author-portal-copy.ts";

test("author portal provides navigation, form, empty, and status copy in each supported language", () => {
  for (const language of ["ENGLISH", "JAPANESE", "KOREAN"]) {
    const copy = authorPortalCopy(language);
    assert.ok(copy.nav);
    assert.ok(copy.dashboard);
    assert.ok(copy.chooseNovel);
    assert.ok(copy.chapterNumber);
    assert.ok(copy.originalTitle);
    assert.ok(copy.sourceContent);
    assert.ok(copy.translationInstructions);
    assert.ok(copy.submit);
    assert.ok(copy.noNovels);
    assert.ok(copy.noChapters);
    assert.ok(copy.statuses.UPLOADED);
    assert.ok(copy.statuses.WAITING_TRANSLATION);
    assert.ok(copy.statuses.WAITING_EDIT);
    assert.ok(copy.statuses.EDITED);
    assert.ok(copy.statuses.RELEASED);
    for (const status of ["UPCOMING", "ONGOING", "DROPPED", "HIATUS", "COMPLETED"]) {
      assert.ok(copy.novelStatuses[status], `${language} should translate ${status}`);
    }
    for (const sourceLanguage of ["ENGLISH", "JAPANESE", "KOREAN"]) {
      assert.ok(copy.sourceLanguages[sourceLanguage], `${language} should translate ${sourceLanguage}`);
    }
    assert.ok(copy.invalidSourceContent);
    assert.ok(copy.positiveChapterNumber);
  }
});

test("author portal maps preferred languages to valid document language codes", () => {
  assert.equal(authorPortalDocumentLanguage("ENGLISH"), "en");
  assert.equal(authorPortalDocumentLanguage("JAPANESE"), "ja");
  assert.equal(authorPortalDocumentLanguage("KOREAN"), "ko");
  assert.equal(authorPortalCopy("JAPANESE").dashboard, "著者ポータル");
  assert.equal(authorPortalCopy("JAPANESE").submit, "章を提出");
});

test("author portal removes only a complete h1 wrapper from a stored novel title", async () => {
  assert.equal(displayAuthorPortalNovelTitle("<h1>The Clockwork Sea</h1>"), "The Clockwork Sea");
  assert.equal(displayAuthorPortalNovelTitle("The Clockwork Sea"), "The Clockwork Sea");
  assert.equal(displayAuthorPortalNovelTitle("<strong>The Clockwork Sea</strong>"), "<strong>The Clockwork Sea</strong>");

  const dashboard = await readFile(new URL("../src/components/author/AuthorDashboard.tsx", import.meta.url), "utf8");
  const submission = await readFile(new URL("../src/components/author/AuthorChapterSubmission.tsx", import.meta.url), "utf8");
  assert.match(dashboard, /displayAuthorPortalNovelTitle\(novel\.title\)/);
  assert.match(submission, /displayAuthorPortalNovelTitle\(novel\.title\)/);
});

test("submission success is interpolated naturally in every supported language", () => {
  assert.equal(formatAuthorChapterSubmissionSuccess("3", "ENGLISH"),
    "Chapter 3 was submitted and is now received by the translation team.");
  assert.equal(formatAuthorChapterSubmissionSuccess("3", "JAPANESE"),
    "第3章を提出しました。翻訳チームが受け付けました。");
  assert.equal(formatAuthorChapterSubmissionSuccess("3", "KOREAN"),
    "3 챕터를 제출했습니다. 번역팀에서 접수했습니다.");
  for (const language of ["ENGLISH", "JAPANESE", "KOREAN"]) {
    assert.doesNotMatch(formatAuthorChapterSubmissionSuccess("3", language), /\{chapter\}/);
  }
});

test("submission success uses the chapter number returned by the backend", async () => {
  const form = await readFile(new URL("../src/components/author/AuthorChapterSubmission.tsx", import.meta.url), "utf8");
  const dashboard = await readFile(new URL("../src/components/author/AuthorDashboard.tsx", import.meta.url), "utf8");
  assert.match(form, /submitted=\$\{encodeURIComponent\(result\.chapterNumber\)\}/);
  assert.match(dashboard, /formatAuthorChapterSubmissionSuccess\(submittedChapter, language\)/);
});

test("author portal localizes status labels and safely formats dates", () => {
  assert.equal(localizedStatus("UPLOADED", "ENGLISH"), "Received");
  assert.equal(localizedStatus("UPLOADED", "JAPANESE"), authorPortalCopy("JAPANESE").statuses.UPLOADED);
  assert.equal(localizedStatus("UPLOADED", "KOREAN"), authorPortalCopy("KOREAN").statuses.UPLOADED);
  assert.equal(authorPortalCopy("KOREAN").positiveChapterNumber, "챕터 번호는 1 이상의 정수로 입력해 주세요.");
  assert.equal(localizedStatus(null, "ENGLISH"), "—");
  assert.equal(localizedDate("not-a-date", "ENGLISH"), "—");
  assert.notEqual(localizedDate("2026-01-02T00:00:00Z", "JAPANESE"), "—");
});

test("novel status and source language use selected UI language with readable unknown-value fallback", () => {
  assert.equal(localizedNovelStatus("ONGOING", "JAPANESE"), "連載中");
  assert.equal(localizedNovelStatus("COMPLETED", "KOREAN"), "완결");
  assert.equal(localizedSourceLanguage("JAPANESE", "ENGLISH"), "Japanese");
  assert.equal(localizedSourceLanguage("UNKNOWN_LANGUAGE", "KOREAN"), "UNKNOWN LANGUAGE");
  assert.equal(localizedNovelStatus(null, "ENGLISH"), "—");
});

test("chapter number accepts positive integers and rejects zero, negatives, and decimals", () => {
  assert.equal(isValidPositiveChapterNumber("1"), true);
  assert.equal(isValidPositiveChapterNumber("01"), true);
  assert.equal(isValidPositiveChapterNumber("-1"), false);
  assert.equal(isValidPositiveChapterNumber("0"), false);
  assert.equal(isValidPositiveChapterNumber("1.5"), false);
  assert.equal(isValidPositiveChapterNumber("chapter one"), false);
});

test("submission validation localizes required fields and accepts optional instructions", () => {
  for (const language of ["ENGLISH", "JAPANESE", "KOREAN"]) {
    const errors = validateAuthorChapterSubmission({
      novelId: "", chapterNumber: "0", title: " ", content: "\n", translationInstructions: "",
    }, language);
    const copy = authorPortalCopy(language);
    assert.equal(errors.novelId, copy.requiredNovel);
    assert.equal(errors.chapterNumber, copy.positiveChapterNumber);
    assert.equal(errors.title, copy.requiredOriginalTitle);
    assert.equal(errors.content, copy.requiredSourceContent);
    assert.equal(errors.translationInstructions, undefined);
    assert.equal(localizedAuthorChapterFieldError("chapterNumber", "format", language), authorPortalCopy(language).positiveChapterNumber);
  }
  const valid = { novelId: "12", chapterNumber: "1", title: "Title", content: "Source", translationInstructions: "" };
  assert.deepEqual(validateAuthorChapterSubmission(valid, "ENGLISH"), {});
  assert.equal(validateAuthorChapterSubmission({ ...valid, chapterNumber: "" }, "ENGLISH").chapterNumber,
    authorPortalCopy("ENGLISH").requiredChapterNumber);
  assert.equal(validateAuthorChapterSubmission({ ...valid, chapterNumber: "-1" }, "ENGLISH").chapterNumber,
    authorPortalCopy("ENGLISH").positiveChapterNumber);
  assert.equal(validateAuthorChapterSubmission({ ...valid, chapterNumber: "1.5" }, "ENGLISH").chapterNumber,
    authorPortalCopy("ENGLISH").positiveChapterNumber);
  assert.equal(validateAuthorChapterSubmission({ ...valid, chapterNumber: "chapter one" }, "ENGLISH").chapterNumber,
    authorPortalCopy("ENGLISH").positiveChapterNumber);
});

test("author source-content input rejects over-limit typing and paste without truncating accepted text", async () => {
  assert.equal(AUTHOR_CHAPTER_CONTENT_MAX_LENGTH, 100_000);
  const at99999 = "x".repeat(99_999);
  const at100000 = "x".repeat(100_000);
  const at100001 = "x".repeat(100_001);
  assert.equal(isAuthorChapterContentTooLong(at99999), false);
  assert.equal(isAuthorChapterContentTooLong(at100000), false);
  assert.equal(isAuthorChapterContentTooLong(at100001), true);
  const validForm = { novelId: "7", chapterNumber: "1", title: "Title", translationInstructions: "" };
  assert.deepEqual(validateAuthorChapterSubmission({ ...validForm, content: at100000 }, "ENGLISH"), {});
  assert.equal(validateAuthorChapterSubmission({ ...validForm, content: at100001 }, "ENGLISH").content,
    authorPortalCopy("ENGLISH").invalidSourceContent);
  assert.equal(authorPortalCopy("KOREAN").invalidSourceContent, "원문은 100,000자 이하여야 합니다.");
  assert.deepEqual(acceptAuthorChapterContentInput("", at99999), { content: at99999, rejected: false });
  assert.deepEqual(acceptAuthorChapterContentInput(at99999, at100000), { content: at100000, rejected: false });
  assert.deepEqual(acceptAuthorChapterContentInput(at100000, at100001), { content: at100000, rejected: true });
  assert.deepEqual(acceptAuthorChapterContentInput(at99999, at100001), { content: at99999, rejected: true });

  const form = await readFile(new URL("../src/components/author/AuthorChapterSubmission.tsx", import.meta.url), "utf8");
  assert.match(form, /acceptAuthorChapterContentInput\(form\.content, event\.currentTarget\.value\)/);
  assert.match(form, /setSourceContentLimitExceeded\(next\.rejected\)/);
  assert.match(form, /copy\.invalidSourceContent/);
  assert.match(form, /String\(form\.content\.length\)/);
  assert.match(form, /aria-invalid=\{!!fieldErrors\.content \|\| sourceContentLimitExceeded \|\| isAuthorChapterContentTooLong\(form\.content\)\}/);
  assert.match(form, /aria-describedby=\{fieldErrors\.content \|\| sourceContentLimitExceeded/);
  assert.match(form, /setFieldErrors\(validationErrors\)/);
  assert.match(form, /copy\.required/);
  assert.match(form, /aria-describedby=\{fieldErrors\.chapterNumber \?/);
  assert.match(form, /aria-describedby=\{fieldErrors\.title \?/);
  assert.match(form, /aria-describedby=\{fieldErrors\.novelId \?/);
  assert.match(form, /maxLength=\{4000\}/);
  assert.doesNotMatch(form, /id="chapter-content"[^>]*maxLength=/);
  assert.doesNotMatch(form, /form\.content\.slice/);
});

test("both portal routes use the author gate and the navigation keeps the public profile link", async () => {
  const dashboard = await readFile(new URL("../src/app/author/page.tsx", import.meta.url), "utf8");
  const submission = await readFile(new URL("../src/app/author/chapters/new/page.tsx", import.meta.url), "utf8");
  const gate = await readFile(new URL("../src/components/auth/AuthGate.tsx", import.meta.url), "utf8");
  const navbar = await readFile(new URL("../src/components/site/SiteNavbar.tsx", import.meta.url), "utf8");
  const dashboardComponent = await readFile(new URL("../src/components/author/AuthorDashboard.tsx", import.meta.url), "utf8");
  const submissionComponent = await readFile(new URL("../src/components/author/AuthorChapterSubmission.tsx", import.meta.url), "utf8");
  const authProvider = await readFile(new URL("../src/components/auth/AuthProvider.tsx", import.meta.url), "utf8");
  const authorLayout = await readFile(new URL("../src/app/author/layout.tsx", import.meta.url), "utf8");
  const languageComponent = await readFile(new URL("../src/components/author/AuthorPortalDocumentLanguage.tsx", import.meta.url), "utf8");
  assert.match(dashboard, /AuthGate mode="author"/);
  assert.match(submission, /AuthGate mode="author"/);
  assert.match(gate, /ROLE_AUTHOR/);
  assert.match(navbar, /user\?\.role === "ROLE_AUTHOR"/);
  assert.match(navbar, /\/author/);
  assert.match(navbar, /\/authors\//);
  assert.match(dashboardComponent, /user\?\.preferredLanguage/);
  assert.match(dashboardComponent, /formatAuthorChapterSubmissionSuccess\(submittedChapter, language\)/);
  assert.match(submissionComponent, /user\?\.preferredLanguage/);
  assert.match(authProvider, /fetch\("\/api\/auth\/me"/);
  assert.match(authProvider, /preferredLanguage: PreferredLanguage/);
  assert.match(authorLayout, /AuthorPortalDocumentLanguage/);
  assert.match(languageComponent, /user\?\.preferredLanguage/);
  assert.match(languageComponent, /root\.lang = authorPortalDocumentLanguage\(preferredLanguage\)/);
  assert.match(languageComponent, /root\.lang = previousLanguage/);
});

test("submission form contains the five agreed fields and sends only source submission values", async () => {
  const form = await readFile(new URL("../src/components/author/AuthorChapterSubmission.tsx", import.meta.url), "utf8");
  assert.equal((form.match(/<label\b/g) ?? []).length, 5);
  assert.match(form, /chapterNumber: form\.chapterNumber/);
  assert.match(form, /title: form\.title/);
  assert.match(form, /content: form\.content/);
  assert.match(form, /translationInstructions: form\.translationInstructions/);
  assert.doesNotMatch(form, /sourceUrl|fileUpload|publicationDate/);
});
