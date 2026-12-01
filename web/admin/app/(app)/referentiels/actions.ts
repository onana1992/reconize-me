"use server";

import { revalidatePath } from "next/cache";
import { staffApi } from "../../../lib/api";
import { sessionCookieHeader } from "../../../lib/session";

async function send(
  path: string,
  method: "POST" | "PUT" | "DELETE",
  body: unknown,
): Promise<{ ok: true } | { ok: false; code: string; message: string }> {
  const header = await sessionCookieHeader();
  const result = await staffApi(path, {
    method,
    headers: { Cookie: header },
    body: JSON.stringify(body),
  });
  if (!result.ok) {
    return {
      ok: false,
      code: result.code,
      message:
        result.code === "validation_error"
          ? "Vérifiez le motif et les champs."
          : result.code === "duplicate"
            ? "Cette valeur existe déjà."
            : result.message || "Enregistrement refusé.",
    };
  }
  revalidatePath("/referentiels");
  revalidatePath("/referentiels/documents/[id]", "page");
  return { ok: true };
}

export async function createDocument(body: unknown) {
  return send("/v1/admin/references/documents", "POST", body);
}

export async function updateDocument(id: string, body: unknown) {
  return send(`/v1/admin/references/documents/${id}`, "PUT", body);
}

export async function deleteDocument(id: string, reason: string) {
  const result = await send(`/v1/admin/references/documents/${id}`, "DELETE", { reason });
  if (!result.ok && result.code === "in_use") {
    return {
      ok: false as const,
      code: result.code,
      message: "Cette définition est encore citée par une analyse. Désactivez-la.",
    };
  }
  return result;
}

export async function publishDocumentVersion(id: string, body: unknown) {
  const result = await send(`/v1/admin/references/documents/${id}/versions`, "POST", body);
  if (!result.ok && result.code === "validation_error") {
    return { ok: false as const, code: result.code, message: "Le schéma est refusé. Vérifiez les champs, les dates et les règles." };
  }
  return result;
}

export async function createTemplate(body: unknown) {
  return send("/v1/admin/references/templates", "POST", body);
}

export async function updateTemplate(id: string, body: unknown) {
  return send(`/v1/admin/references/templates/${id}`, "PUT", body);
}

export async function deleteTemplate(id: string, reason: string) {
  return send(`/v1/admin/references/templates/${id}`, "DELETE", { reason });
}

export async function updateFloors(body: unknown) {
  return send("/v1/admin/references/floors", "PUT", body);
}
