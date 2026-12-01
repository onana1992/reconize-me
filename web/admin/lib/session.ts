import { cache } from "react";
import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { getMeWithCookie, SESSION_COOKIE, type StaffMe } from "./api";

export { SESSION_COOKIE };

export const sessionCookieHeader = cache(async (): Promise<string> => {
  const jar = await cookies();
  const value = jar.get(SESSION_COOKIE)?.value;
  return value ? `${SESSION_COOKIE}=${value}` : "";
});

export function safeNextPath(next: string | undefined): string {
  if (!next || !next.startsWith("/") || next.startsWith("//") || next.includes("\\") || next.includes(":")) {
    return "/";
  }
  const path = next.split("?")[0] ?? next;
  if (path === "/login" || path.startsWith("/login/")) {
    return "/";
  }
  return next;
}

export const getMe = cache(async (): Promise<StaffMe> => {
  const header = await sessionCookieHeader();
  if (!header) {
    redirect("/login?next=/");
  }
  const result = await getMeWithCookie(header);
  if (!result.ok) {
    if (result.status === 401) {
      redirect("/login/clear");
    }
    redirect("/login");
  }
  return result.data;
});

export async function redirectHomeIfSignedIn(next = "/"): Promise<void> {
  const header = await sessionCookieHeader();
  if (!header) {
    return;
  }
  const me = await getMeWithCookie(header);
  if (me.ok) {
    redirect(safeNextPath(next));
  }
}
