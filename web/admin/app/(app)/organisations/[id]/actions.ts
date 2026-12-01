"use server";

import { revalidatePath } from "next/cache";
import { staffApi } from "../../../../lib/api";
import { sessionCookieHeader } from "../../../../lib/session";

async function post(path: string, body: unknown): Promise<{ ok: true } | { ok: false; message: string }> {
  const header = await sessionCookieHeader();
  const result = await staffApi(path, {
    method: "POST",
    headers: { Cookie: header },
    body: JSON.stringify(body),
  });
  if (!result.ok) {
    return { ok: false, message: result.code === "validation_error" ? "Le motif est obligatoire." : result.message || "Action refusée." };
  }
  return { ok: true };
}

export async function suspendOrganization(id: string, reason: string) {
  const result = await post(`/v1/admin/organizations/${id}/suspend`, { reason });
  if (result.ok) revalidatePath(`/organisations/${id}`);
  return result;
}

export async function reactivateOrganization(id: string, reason: string) {
  const result = await post(`/v1/admin/organizations/${id}/reactivate`, { reason });
  if (result.ok) revalidatePath(`/organisations/${id}`);
  return result;
}

export async function adjustOrganization(
  id: string,
  direction: string,
  amountMinor: number,
  reason: string,
) {
  const result = await post(`/v1/admin/organizations/${id}/adjustments`, {
    direction,
    amount_minor: amountMinor,
    reason,
  });
  if (result.ok) revalidatePath(`/organisations/${id}`);
  return result;
}
