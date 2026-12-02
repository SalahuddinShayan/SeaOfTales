import NovelCatalogPage from "@/components/catalog/NovelCatalogPage";
import { publicPageMetadata } from "@/lib/public-page-metadata";

export const metadata = publicPageMetadata.novels;

export default function NovelsPage() {
  return <NovelCatalogPage />;
}
