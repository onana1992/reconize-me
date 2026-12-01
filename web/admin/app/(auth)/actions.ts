"use server";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { SESSION_COOKIE, SESSION_MAX_AGE, staffApi, staffSessionValue } from "../../lib/api";
import { safeNextPath } from "../../lib/session";

async function rememberStaffCookie(setCookies: string[]): Promise<boolean> {
  const value = staffSessionValue(setCookies);
  if (!value) {
    return false;
  }
  const jar = await cookies();
  jar.set(SESSION_COOKIE, value, {
    httpOnly: true,
    sameSite: "lax",
    path: "/",
    maxAge: SESSION_MAX_AGE,
  });
  return true;
}

export async function loginAction(formData: FormData): Promise<{ ok: false; code: string }> {
  const result = await staffApi<void>("/v1/admin/login", {
    method: "POST",
    body: JSON.stringify({
      email: String(formData.get("email") ?? "").trim(),
      password: String(formData.get("password") ?? ""),
    }),
  });
  if (!result.ok) {
    return { ok: false, code: result.code };
  }
  const header = result.setCookie ? [`${SESSION_COOKIE}=${result.setCookie}`] : [];
  if (!(await rememberStaffCookie(header))) {
    return { ok: false, code: "dependency_unavailable" };
  }
  redirect(safeNextPath(String(formData.get("next") ?? "/")));
}

export async function acceptInviteAction(formData: FormData): Promise<{ ok: false; code: string }> {
  const result = await staffApi<void>("/v1/admin/invites/accept", {
    method: "POST",
    body: JSON.stringify({
      token: String(formData.get("token") ?? ""),
      password: String(formData.get("password") ?? ""),
    }),
  });
  if (!result.ok) {
    return { ok: false, code: result.code };
  }
  const header = result.setCookie ? [`${SESSION_COOKIE}=${result.setCookie}`] : [];
  if (!(await rememberStaffCookie(header))) {
    return { ok: false, code: "dependency_unavailable" };
  }
  redirect("/");
}

export async function logoutAction(): Promise<void> {
  const jar = await cookies();
  const session = jar.get(SESSION_COOKIE)?.value;
  if (session) {
    await staffApi("/v1/admin/logout", {
      method: "POST",
      headers: { Cookie: `${SESSION_COOKIE}=${session}` },
    });
  }
  jar.delete(SESSION_COOKIE);
  redirect("/login");
}
