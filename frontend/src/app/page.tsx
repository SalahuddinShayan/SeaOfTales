import SeaOfTalesHome from "@/components/home/SeaOfTalesHome";
import { publicPageMetadata } from "@/lib/public-page-metadata";

export const metadata = publicPageMetadata.home;

export default function Home() {
  return <SeaOfTalesHome />;
}
