import type { PreferredLanguage } from "@/components/auth/AuthProvider";

export type AuthorPortalCopy = {
  nav: string;
  dashboard: string;
  dashboardIntro: string;
  assignedNovels: string;
  submitChapter: string;
  loading: string;
  loadError: string;
  retry: string;
  noNovels: string;
  noChapters: string;
  chapters: string;
  chapterCount: string;
  lastActivity: string;
  viewChapters: string;
  hideChapters: string;
  chapterNumber: string;
  originalTitle: string;
  sourceContent: string;
  translationInstructions: string;
  optional: string;
  chooseNovel: string;
  characterCount: string;
  submit: string;
  submitting: string;
  submissionTitle: string;
  submissionIntro: string;
  fieldRequired: string;
  required: string;
  requiredNovel: string;
  invalidNovelSelection: string;
  requiredChapterNumber: string;
  requiredOriginalTitle: string;
  requiredSourceContent: string;
  invalidChapterNumber: string;
  positiveChapterNumber: string;
  invalidTitle: string;
  invalidInstructions: string;
  invalidSourceContent: string;
  novelStatuses: Record<string, string>;
  sourceLanguages: Record<string, string>;
  duplicateChapter: string;
  submissionError: string;
  submissionSuccess: string;
  returnDashboard: string;
  loadMore: string;
  submittedAt: string;
  editorialProgress: string;
  publicationStatus: string;
  temporarilyUnavailable: string;
  statuses: Record<string, string>;
  locale: string;
};

const copy: Record<PreferredLanguage, AuthorPortalCopy> = {
  ENGLISH: {
    nav: "Author Portal", dashboard: "Author Portal", dashboardIntro: "Your assigned novels and submitted chapter progress.",
    assignedNovels: "Your novels", submitChapter: "Submit a chapter", loading: "Loading your portal…",
    loadError: "We couldn’t load your author portal.", retry: "Try again", noNovels: "No novels have been assigned to your account yet.",
    noChapters: "No chapters have been submitted for this novel yet.", chapters: "Chapters", chapterCount: "{count} chapters",
    lastActivity: "Latest chapter activity", viewChapters: "View chapters", hideChapters: "Hide chapters",
    chapterNumber: "Chapter number", originalTitle: "Original chapter title", sourceContent: "Raw original chapter content",
    translationInstructions: "Translation instructions", optional: "Optional", chooseNovel: "Select a novel",
    characterCount: "{count} characters", submit: "Submit chapter", submitting: "Submitting…",
    submissionTitle: "Submit a chapter", submissionIntro: "Submit an already-published original chapter for translation.",
    fieldRequired: "Complete all required fields.", invalidChapterNumber: "Chapter number must be 100 characters or fewer.",
    required: "Required", requiredNovel: "Select an assigned novel.", invalidNovelSelection: "Select a novel assigned to your account.",
    requiredChapterNumber: "Enter a chapter number.", requiredOriginalTitle: "Enter the original chapter title.", requiredSourceContent: "Enter the original chapter content.",
    positiveChapterNumber: "Chapter number must be a positive integer (1 or greater).",
    invalidTitle: "Title must be 255 characters or fewer.", invalidInstructions: "Instructions must be 4,000 characters or fewer.",
    invalidSourceContent: "Original chapter content must be 100,000 characters or fewer.",
    duplicateChapter: "That chapter number has already been submitted for this novel.",
    submissionError: "We couldn’t submit this chapter. Please try again.", submissionSuccess: "Chapter {chapter} was submitted and is now received by the translation team.",
    returnDashboard: "Return to dashboard", loadMore: "Load more chapters", submittedAt: "Submitted",
    editorialProgress: "Editorial progress", publicationStatus: "Publication status", temporarilyUnavailable: "Temporarily unavailable",
    statuses: {
      UPLOADED: "Received", WAITING_TRANSLATION: "Translation in progress", WAITING_EDIT: "Editing and review",
      EDITED: "Translation complete", EARLY_ACCESS_PAYWALL: "Early access · paywall",
      EARLY_ACCESS_AD_WALL: "Early access · ad access", RELEASED: "Released",
    }, locale: "en",
    novelStatuses: { UPCOMING: "Upcoming", ONGOING: "Ongoing", DROPPED: "Dropped", HIATUS: "On hiatus", COMPLETED: "Completed" },
    sourceLanguages: { ENGLISH: "English", JAPANESE: "Japanese", KOREAN: "Korean" },
  },
  JAPANESE: {
    nav: "著者ポータル", dashboard: "著者ポータル", dashboardIntro: "担当作品と、提出した章の進捗を確認できます。",
    assignedNovels: "担当作品", submitChapter: "章を提出", loading: "ポータルを読み込んでいます…",
    loadError: "著者ポータルを読み込めませんでした。", retry: "再試行", noNovels: "現在、担当作品はありません。",
    noChapters: "この作品にはまだ章が提出されていません。", chapters: "章", chapterCount: "{count} 章",
    lastActivity: "最新の章の更新", viewChapters: "章を表示", hideChapters: "章を閉じる",
    chapterNumber: "章番号", originalTitle: "原文の章タイトル", sourceContent: "原文の章本文",
    translationInstructions: "翻訳に関する指示", optional: "任意", chooseNovel: "作品を選択",
    characterCount: "{count} 文字", submit: "章を提出", submitting: "提出中…",
    submissionTitle: "章を提出", submissionIntro: "すでに公開されている原文の章を翻訳用に提出してください。",
    fieldRequired: "必須項目をすべて入力してください。", invalidChapterNumber: "章番号は100文字以内で入力してください。",
    positiveChapterNumber: "章番号は1以上の整数で入力してください。",
    invalidTitle: "タイトルは255文字以内で入力してください。", invalidInstructions: "指示は4,000文字以内で入力してください。",
    invalidSourceContent: "原文は100,000文字以内で入力してください。",
    duplicateChapter: "この章番号はすでにこの作品に提出されています。",
    submissionError: "章を提出できませんでした。もう一度お試しください。", submissionSuccess: "第{chapter}章を提出しました。翻訳チームが受け付けました。",
    returnDashboard: "ダッシュボードに戻る", loadMore: "さらに章を表示", submittedAt: "提出日",
    editorialProgress: "編集の進捗", publicationStatus: "公開状況", temporarilyUnavailable: "一時的に閲覧できません",
    statuses: {
      UPLOADED: "受付済み", WAITING_TRANSLATION: "翻訳中", WAITING_EDIT: "編集・確認中",
      EDITED: "翻訳完了", EARLY_ACCESS_PAYWALL: "先行公開・有料", EARLY_ACCESS_AD_WALL: "先行公開・広告アクセス",
      RELEASED: "公開済み",
    }, locale: "ja",
    required: "必須", requiredNovel: "担当作品を選択してください。", invalidNovelSelection: "担当作品から選択してください。",
    requiredChapterNumber: "章番号を入力してください。", requiredOriginalTitle: "原文の章タイトルを入力してください。", requiredSourceContent: "原文の章本文を入力してください。",
    novelStatuses: { UPCOMING: "公開予定", ONGOING: "連載中", DROPPED: "打ち切り", HIATUS: "休載中", COMPLETED: "完結" },
    sourceLanguages: { ENGLISH: "英語", JAPANESE: "日本語", KOREAN: "韓国語" },
  },
  KOREAN: {
    nav: "작가 포털", dashboard: "작가 포털", dashboardIntro: "배정된 작품과 제출한 챕터의 진행 상황을 확인하세요.",
    assignedNovels: "내 작품", submitChapter: "챕터 제출", loading: "포털을 불러오는 중…",
    loadError: "작가 포털을 불러오지 못했습니다.", retry: "다시 시도", noNovels: "아직 배정된 작품이 없습니다.",
    noChapters: "이 작품에 제출된 챕터가 아직 없습니다.", chapters: "챕터", chapterCount: "챕터 {count}개",
    lastActivity: "최근 챕터 활동", viewChapters: "챕터 보기", hideChapters: "챕터 숨기기",
    chapterNumber: "챕터 번호", originalTitle: "원문 챕터 제목", sourceContent: "원문 챕터 내용",
    translationInstructions: "번역 참고 사항", optional: "선택 사항", chooseNovel: "작품 선택",
    characterCount: "{count}자", submit: "챕터 제출", submitting: "제출 중…",
    submissionTitle: "챕터 제출", submissionIntro: "이미 공개된 원문 챕터를 번역용으로 제출하세요.",
    fieldRequired: "필수 항목을 모두 입력해 주세요.", invalidChapterNumber: "챕터 번호는 100자 이하여야 합니다.",
    positiveChapterNumber: "챕터 번호는 1 이상의 정수로 입력해 주세요.",
    invalidTitle: "제목은 255자 이하여야 합니다.", invalidInstructions: "참고 사항은 4,000자 이하여야 합니다.",
    invalidSourceContent: "원문은 100,000자 이하여야 합니다.",
    duplicateChapter: "이 챕터 번호는 해당 작품에 이미 제출되었습니다.",
    submissionError: "챕터를 제출하지 못했습니다. 다시 시도해 주세요.", submissionSuccess: "{chapter} 챕터를 제출했습니다. 번역팀에서 접수했습니다.",
    returnDashboard: "대시보드로 돌아가기", loadMore: "챕터 더 보기", submittedAt: "제출일",
    editorialProgress: "편집 진행 상태", publicationStatus: "공개 상태", temporarilyUnavailable: "일시적으로 이용할 수 없음",
    statuses: {
      UPLOADED: "접수 완료", WAITING_TRANSLATION: "번역 진행 중", WAITING_EDIT: "편집 및 검토 중",
      EDITED: "번역 완료", EARLY_ACCESS_PAYWALL: "얼리 액세스 · 유료", EARLY_ACCESS_AD_WALL: "얼리 액세스 · 광고 접근",
      RELEASED: "공개됨",
    }, locale: "ko",
    required: "필수", requiredNovel: "배정된 작품을 선택해 주세요.", invalidNovelSelection: "계정에 배정된 작품을 선택해 주세요.",
    requiredChapterNumber: "챕터 번호를 입력해 주세요.", requiredOriginalTitle: "원문 챕터 제목을 입력해 주세요.", requiredSourceContent: "원문 챕터 내용을 입력해 주세요.",
    novelStatuses: { UPCOMING: "연재 예정", ONGOING: "연재 중", DROPPED: "중단", HIATUS: "휴재 중", COMPLETED: "완결" },
    sourceLanguages: { ENGLISH: "영어", JAPANESE: "일본어", KOREAN: "한국어" },
  },
};

export function authorPortalCopy(language: PreferredLanguage): AuthorPortalCopy {
  return copy[language] ?? copy.ENGLISH;
}

export type AuthorChapterSubmissionField =
  | "novelId"
  | "chapterNumber"
  | "title"
  | "content"
  | "translationInstructions";

export type AuthorChapterSubmissionValues = {
  novelId: string;
  chapterNumber: string;
  title: string;
  content: string;
  translationInstructions: string;
};

export type AuthorChapterSubmissionErrors = Partial<Record<AuthorChapterSubmissionField, string>>;

export function validateAuthorChapterSubmission(
  values: AuthorChapterSubmissionValues,
  language: PreferredLanguage,
  sourceContentLimitExceeded = false,
): AuthorChapterSubmissionErrors {
  const copy = authorPortalCopy(language);
  const errors: AuthorChapterSubmissionErrors = {};

  if (!values.novelId.trim()) errors.novelId = copy.requiredNovel;

  if (!values.chapterNumber.trim()) errors.chapterNumber = copy.requiredChapterNumber;
  else if (values.chapterNumber.trim().length > 100) errors.chapterNumber = copy.invalidChapterNumber;
  else if (!isValidPositiveChapterNumber(values.chapterNumber)) errors.chapterNumber = copy.positiveChapterNumber;

  if (!values.title.trim()) errors.title = copy.requiredOriginalTitle;
  else if (values.title.length > 255) errors.title = copy.invalidTitle;

  if (!values.content.trim()) errors.content = copy.requiredSourceContent;
  else if (sourceContentLimitExceeded || isAuthorChapterContentTooLong(values.content)) {
    errors.content = copy.invalidSourceContent;
  }

  if (values.translationInstructions.length > 4000) {
    errors.translationInstructions = copy.invalidInstructions;
  }

  return errors;
}

export function localizedAuthorChapterFieldError(
  field: string,
  reason: string,
  language: PreferredLanguage,
): string {
  const copy = authorPortalCopy(language);
  if (field === "novelId") return reason === "required" ? copy.requiredNovel : copy.invalidNovelSelection;
  if (field === "chapterNumber") {
    if (reason === "required") return copy.requiredChapterNumber;
    if (reason === "too_long") return copy.invalidChapterNumber;
    return copy.positiveChapterNumber;
  }
  if (field === "title") {
    return reason === "required" ? copy.requiredOriginalTitle : copy.invalidTitle;
  }
  if (field === "content") {
    return reason === "required" ? copy.requiredSourceContent : copy.invalidSourceContent;
  }
  if (field === "translationInstructions") return copy.invalidInstructions;
  return copy.submissionError;
}

export function displayAuthorPortalNovelTitle(title: string): string {
  const headingWrapper = title.match(/^\s*<h1>([\s\S]*?)<\/h1>\s*$/i);
  return headingWrapper ? headingWrapper[1].trim() : title;
}

export function authorPortalDocumentLanguage(language: PreferredLanguage): string {
  return copy[language].locale;
}

export function formatAuthorChapterSubmissionSuccess(
  chapterNumber: string,
  language: PreferredLanguage,
): string {
  return authorPortalCopy(language).submissionSuccess.replace("{chapter}", chapterNumber);
}

export function localizedStatus(value: string | null | undefined, language: PreferredLanguage): string {
  if (!value) return "—";
  return copy[language].statuses[value] ?? value.replaceAll("_", " ");
}

function localizedValue(
  value: string | null | undefined,
  language: PreferredLanguage,
  values: Record<string, string>,
): string {
  if (!value) return "—";
  return values[value] ?? value.replaceAll("_", " ");
}

export function localizedNovelStatus(value: string | null | undefined, language: PreferredLanguage): string {
  return localizedValue(value, language, copy[language].novelStatuses);
}

export function localizedSourceLanguage(value: string | null | undefined, language: PreferredLanguage): string {
  return localizedValue(value, language, copy[language].sourceLanguages);
}

export const AUTHOR_CHAPTER_CONTENT_MAX_LENGTH = 100_000;

export function isAuthorChapterContentTooLong(content: string): boolean {
  return content.length > AUTHOR_CHAPTER_CONTENT_MAX_LENGTH;
}

export function isValidPositiveChapterNumber(value: string): boolean {
  return /^\s*0*[1-9][0-9]*\s*$/.test(value);
}

export function acceptAuthorChapterContentInput(
  currentContent: string,
  attemptedContent: string,
): { content: string; rejected: boolean } {
  return isAuthorChapterContentTooLong(attemptedContent)
    ? { content: currentContent, rejected: true }
    : { content: attemptedContent, rejected: false };
}

export function localizedDate(value: string | null | undefined, language: PreferredLanguage): string {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "—";
  return new Intl.DateTimeFormat(copy[language].locale, { dateStyle: "medium" }).format(date);
}
