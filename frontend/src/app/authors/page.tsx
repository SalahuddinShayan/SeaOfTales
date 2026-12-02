import { AuthorsDirectoryPage } from "@/components/authors/AuthorsPages";
import { publicPageMetadata } from "@/lib/public-page-metadata";

export const metadata = publicPageMetadata.authors;

export default function AuthorsPage() {
  return <AuthorsDirectoryPage />;
}
