"use server";

import { revalidatePath } from "next/cache";
import { staffApi } from "../../../lib/api";
import { sessionCookieHeader } from "../../../lib/session";

export async function retryWebhook(id: string, reason: string) {
  const header = await sessionCookieHeader();
  const result = await staffApi(`/v1/admin/webhooks/${id}/retry`, {
    method: "POST",
    headers: { Cookie: header },
    body: JSON.stringify({ reason }),
  });
  if (!result.ok) {
    return {
      ok: false as const,
      message: result.code === "validation_error" ? "Le motif est obligatoire." : result.message || "Relance refusée.",
    };
  }
  revalidatePath("/webhooks");
  return { ok: true as const };
}
