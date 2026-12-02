import type { MetadataRoute } from "next";
import { buildRobotsPolicy } from "../lib/indexing-policy";

export default function robots(): MetadataRoute.Robots {
  return buildRobotsPolicy();
}
