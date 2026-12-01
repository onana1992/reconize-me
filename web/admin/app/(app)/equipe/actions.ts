"use server";

import { revalidatePath } from "next/cache";
import { staffApi } from "../../../lib/api";
import { sessionCookieHeader } from "../../../lib/session";

async function postStaff(path: string, body?: unknown): Promise<{ ok: true } | { ok: false; code: string }> {
  const header = await sessionCookieHeader();
  const result = await staffApi(path, {
    method: "POST",
    headers: { Cookie: header },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!result.ok) {
    return { ok: false, code: result.code };
  }
  revalidatePath("/equipe");
  return { ok: true };
}

export async function inviteStaffAction(
  formData: FormData,
): Promise<{ ok: true } | { ok: false; code: string }> {
  return postStaff("/v1/admin/staff", {
    email: String(formData.get("email") ?? "").trim(),
    role: String(formData.get("role") ?? ""),
  });
}

export async function removeStaffAction(id: string): Promise<{ ok: true } | { ok: false; code: string }> {
  return postStaff(`/v1/admin/staff/${id}/remove`);
}

export async function changeStaffRoleAction(
  id: string,
  role: string,
): Promise<{ ok: true } | { ok: false; code: string }> {
  return postStaff(`/v1/admin/staff/${id}/role`, { role });
}
