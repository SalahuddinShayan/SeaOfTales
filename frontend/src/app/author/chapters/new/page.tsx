import AuthorChapterSubmission from "@/components/author/AuthorChapterSubmission";
import AuthGate from "@/components/auth/AuthGate";

export default function NewAuthorChapterPage() {
  return <AuthGate mode="author"><AuthorChapterSubmission /></AuthGate>;
}
