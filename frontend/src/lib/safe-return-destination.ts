const CHAPTER_DESTINATION = /^\/novels\/\d+\/chapters\/\d+\/?$/;
const SUPPORT_AUTHOR_DESTINATION = /^\/support-author\/?$/;
const AUTHOR_PORTAL_DESTINATION = /^\/author(?:\/chapters\/new)?\/?$/;

function validSupportAuthorQuery(searchParams: URLSearchParams): boolean {
  const sourceType = searchParams.get("sourceType");
  const allowedKeys = sourceType === "AUTHOR_PROFILE"
    ? ["sourceType", "authorUsername"]
    : sourceType === "NOVEL"
      ? ["sourceType", "novelId"]
      : sourceType === "CHAPTER"
        ? ["sourceType", "novelId", "chapterId"]
        : [];
  if (allowedKeys.length === 0 || [...searchParams.keys()].some((key) => !allowedKeys.includes(key))) {
    return false;
  }
  if (searchParams.getAll("sourceType").length !== 1) return false;

  if (sourceType === "AUTHOR_PROFILE") {
    if (searchParams.getAll("authorUsername").length !== 1) return false;
    const username = searchParams.get("authorUsername");
    return username !== null && username.trim().length > 0 && username.length <= 50;
  }
  const novelId = searchParams.get("novelId");
  if (sourceType === "NOVEL") {
    return searchParams.getAll("novelId").length === 1
      && novelId !== null && /^[1-9]\d*$/.test(novelId);
  }
  if (sourceType === "CHAPTER") {
    if (searchParams.getAll("chapterId").length !== 1
      || searchParams.getAll("novelId").length !== 1) return false;
    const chapterId = searchParams.get("chapterId");
    return chapterId !== null && /^[1-9]\d*$/.test(chapterId)
      && novelId !== null && /^[1-9]\d*$/.test(novelId);
  }
  return false;
}

export function safeReturnDestination(value: string | null | undefined): string {
  if (!value || !value.startsWith("/") || value.startsWith("//") || value.includes("\\")
    || /[\u0000-\u001f]/.test(value)) {
    return "/";
  }

  try {
    const destination = new URL(value, "https://sea-of-tales.invalid");
    const isChapter = CHAPTER_DESTINATION.test(destination.pathname);
    const isSupportAuthor = SUPPORT_AUTHOR_DESTINATION.test(destination.pathname)
      && validSupportAuthorQuery(destination.searchParams);
    const authorQueryKeys = [...destination.searchParams.keys()];
    const validDashboardQuery = destination.pathname === "/author"
      && authorQueryKeys.length > 0
      && authorQueryKeys.every((key) => key === "submitted" || key === "novelId")
      && destination.searchParams.getAll("submitted").length <= 1
      && destination.searchParams.getAll("novelId").length <= 1
      && (destination.searchParams.get("submitted") === null
        || /^[1-9]\d*$/.test(destination.searchParams.get("submitted") ?? ""))
      && (destination.searchParams.get("novelId") === null
        || /^[1-9]\d*$/.test(destination.searchParams.get("novelId") ?? ""));
    const isAuthorPortal = AUTHOR_PORTAL_DESTINATION.test(destination.pathname)
      && (authorQueryKeys.length === 0 || validDashboardQuery);
    if (destination.origin !== "https://sea-of-tales.invalid" || (!isChapter && !isSupportAuthor && !isAuthorPortal)) {
      return "/";
    }
    return `${destination.pathname}${destination.search}${destination.hash}`;
  } catch {
    return "/";
  }
}
