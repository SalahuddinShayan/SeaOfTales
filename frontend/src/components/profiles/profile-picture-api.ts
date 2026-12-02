import { apiFetch as fetch } from "../../lib/api-fetch.mjs";
export type ProfilePictureProfile = {
  username: string;
  role: string;
  profilePicture: string | null;
};

export class ProfilePictureApiError extends Error {}

export function validateProfilePicture(file: Pick<File, "size" | "type">): string | null {
  if (file.size === 0) return "Choose a non-empty image file.";
  if (file.size > 1_048_576) return "Profile pictures must be 1 MB or smaller.";
  if (!["image/jpeg", "image/png", "image/gif"].includes(file.type.toLowerCase())) {
    return "Choose a JPEG, PNG, or GIF image.";
  }
  return null;
}

export async function updateProfilePicture(file: File): Promise<ProfilePictureProfile> {
  const form = new FormData();
  form.append("profilePicture", file);
  const response = await fetch("/api/profiles/me", {
    method: "PATCH",
    credentials: "same-origin",
    body: form,
  });
  const body = await response.json().catch(() => null) as ProfilePictureProfile | { message?: string } | null;
  if (!response.ok) {
    throw new ProfilePictureApiError(
      body && "message" in body && typeof body.message === "string"
        ? body.message
        : "Profile picture could not be updated. Please try again.",
    );
  }
  if (!body || !("profilePicture" in body) || typeof body.username !== "string") {
    throw new ProfilePictureApiError("The updated profile could not be confirmed. Please reload the page.");
  }
  return body;
}
