import { apiFetch as fetch } from "../../lib/api-fetch.mjs";
export interface PromptInstructionUpdate {
  scope: string;
  language: string | null;
  novelId: number | null;
  instruction: string;
  priority: number;
  enabled: boolean;
}

export interface PromptInstructionRecord extends PromptInstructionUpdate {
  id: number;
}

export async function updatePromptInstruction(
  id: number,
  values: PromptInstructionUpdate,
): Promise<PromptInstructionRecord> {
  const response = await fetch(`/api/prompt-instructions/${id}`, {
    method: "PUT",
    credentials: "same-origin",
    cache: "no-store",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(values),
  });
  const text = await response.text();
  const data = text ? JSON.parse(text) : null;
  if (!response.ok) throw new Error(data?.message || "Failed to update prompt instruction.");
  return data as PromptInstructionRecord;
}
