"use server";

import { revalidatePath } from "next/cache";
import { staffApi } from "../../../lib/api";
import { sessionCookieHeader } from "../../../lib/session";

export async function revokeKey(id: string, reason: string) {
  const header = await sessionCookieHeader();
  const result = await staffApi(`/v1/admin/api-keys/${id}/revoke`, {
    method: "POST",
    headers: { Cookie: header },
    body: JSON.stringify({ reason }),
  });
  if (!result.ok) {
    return { ok: false as const, message: result.code === "validation_error" ? "Le motif est obligatoire." : result.message || "Révocation refusée." };
  }
  revalidatePath("/integrations", "layout");
  return { ok: true as const };
}
