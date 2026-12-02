import { apiFetch as fetch } from "../../lib/api-fetch.mjs";
export interface TerminologyEntry {
  id: number;
  scope: string;
  language: string | null;
  novelId: number | null;
  sourceTerm: string;
  translatedTerm: string;
  type: string;
  nameStyle: string | null;
  gender: string | null;
  notes: string | null;
  enabled: boolean;
}

export interface TerminologyUpdate {
  scope: string;
  language: string | null;
  novelId: number | null;
  sourceTerm: string;
  translatedTerm: string;
  type: string;
  nameStyle: string | null;
  gender: string | null;
  notes: string | null;
  enabled: boolean;
}

export function filterTerminology(
  entries: TerminologyEntry[],
  search: string,
  scope: "ALL" | "LANGUAGE" | "NOVEL",
  status: "ALL" | "ENABLED" | "DISABLED",
): TerminologyEntry[] {
  const query = search.trim().toLowerCase();
  return entries.filter((entry) => {
    const matchesSearch = !query
      || entry.sourceTerm.toLowerCase().includes(query)
      || entry.translatedTerm.toLowerCase().includes(query);
    const matchesScope = scope === "ALL" || entry.scope === scope;
    const matchesStatus = status === "ALL" || entry.enabled === (status === "ENABLED");
    return matchesSearch && matchesScope && matchesStatus;
  });
}

export async function updateTerminology(id: number, values: TerminologyUpdate): Promise<TerminologyEntry> {
  const response = await fetch(`/api/terminology/${id}`, {
    method: "PUT",
    credentials: "same-origin",
    cache: "no-store",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(values),
  });
  const text = await response.text();
  const data = text ? JSON.parse(text) : null;
  if (!response.ok) throw new Error(data?.message || "Failed to update terminology.");
  return data as TerminologyEntry;
}
