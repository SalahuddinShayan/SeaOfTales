import type { Metadata } from "next";
import { createNovelMetadata } from "@/lib/public-page-metadata";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ novelId: string }>;
}): Promise<Metadata> {
  const { novelId } = await params;
  return createNovelMetadata(novelId);
}

export default function NovelLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return children;
}
