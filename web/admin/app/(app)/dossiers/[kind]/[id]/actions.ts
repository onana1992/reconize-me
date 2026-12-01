"use server";

import { staffApi } from "../../../../../lib/api";
import { sessionCookieHeader } from "../../../../../lib/session";

const PATHS: Record<string, string> = {
  identite: "/v1/admin/verifications",
  authentification: "/v1/admin/authentications",
  aml: "/v1/admin/screenings",
  enrolement: "/v1/admin/enrollments",
};

export async function openExtract(
  kind: string,
  id: string,
  reason: string,
): Promise<{ ok: true; data: Record<string, unknown> } | { ok: false; message: string }> {
  const path = PATHS[kind];
  if (!path) {
    return { ok: false, message: "Dossier inconnu." };
  }
  const header = await sessionCookieHeader();
  const result = await staffApi<Record<string, unknown>>(`${path}/${id}/extract`, {
    method: "POST",
    headers: { Cookie: header },
    body: JSON.stringify({ reason }),
  });
  if (!result.ok) {
    const message =
      result.code === "validation_error" ? "Le motif est obligatoire." : result.message || "Ouverture refusée.";
    return { ok: false, message };
  }
  return { ok: true, data: result.data };
}
