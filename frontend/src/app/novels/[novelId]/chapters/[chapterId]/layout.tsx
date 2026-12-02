import type { Metadata } from "next";
import { createChapterMetadata } from "@/lib/public-page-metadata";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ novelId: string; chapterId: string }>;
}): Promise<Metadata> {
  const { novelId, chapterId } = await params;
  return createChapterMetadata(novelId, chapterId);
}

export default function ChapterReaderLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return children;
}
