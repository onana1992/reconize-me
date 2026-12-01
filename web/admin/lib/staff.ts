import { staffApi, type ApiResult } from "./api";
import { sessionCookieHeader } from "./session";

export async function staffGet<T>(path: string): Promise<ApiResult<T>> {
  const header = await sessionCookieHeader();
  return staffApi<T>(path, { headers: { Cookie: header } });
}

export function when(value: string | null | undefined): string {
  if (!value) {
    return "—";
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return new Intl.DateTimeFormat("fr-FR", {
    dateStyle: "short",
    timeStyle: "short",
    timeZone: "UTC",
  }).format(date);
}

export function money(minor: number): string {
  return new Intl.NumberFormat("fr-FR", { style: "currency", currency: "USD" }).format(minor / 100);
}

export function text(value: string | number | boolean | null | undefined): string {
  if (value === null || value === undefined || value === "") {
    return "—";
  }
  return String(value);
}
