export const API_BASE = process.env.API_BASE_URL ?? "http://127.0.0.1:8080";

export const SESSION_COOKIE = "rm_admin_session";
export const SESSION_MAX_AGE = 60 * 60 * 8;

export type StaffMe = {
  email: string;
  role: string;
};

export type StaffAuditEvent = {
  id: number;
  staff_user_id: string;
  email: string | null;
  action: string;
  resource_type: string;
  resource_id: string | null;
  organization_id: string | null;
  reason: string | null;
  payload: Record<string, unknown>;
  ip_address: string | null;
  created_at: string;
};

export type StaffAuditList = {
  events: StaffAuditEvent[];
  next_cursor: string | null;
};

export type ClientAuditEvent = {
  id: number;
  action: string;
  actor_type: string;
  actor_id: string | null;
  resource_type: string;
  resource_id: string;
  payload: Record<string, unknown>;
  ip_address: string | null;
  created_at: string;
};

export type ClientAuditList = {
  events: ClientAuditEvent[];
  next_cursor: string | null;
};

export type StaffMember = {
  id: string;
  email: string;
  role: string;
  status: string;
  last_seen_at: string | null;
  created_at: string;
};

export type StaffInvite = {
  id: string;
  email: string;
  role: string;
  expires_at: string;
};

export type StaffTeam = {
  members: StaffMember[];
  invites: StaffInvite[];
};

export type StaffInvitePreview = {
  email: string;
  role: string;
  expires_at: string;
};

export type ApiResult<T> =
  | { ok: true; data: T }
  | { ok: false; status: number; code: string; message: string };

type WithSetCookie<T> = ApiResult<T> & { setCookie?: string | null };

function errorBody(status: number, code: string, message: string): ApiResult<never> {
  return { ok: false, status, code, message };
}

async function parseError(response: Response): Promise<ApiResult<never>> {
  const body = (await response.json().catch(() => ({}))) as {
    error?: { code?: string; message?: string };
  };
  return {
    ok: false,
    status: response.status,
    code: body.error?.code ?? "error",
    message: body.error?.message ?? "",
  };
}

async function readBody<T>(response: Response): Promise<ApiResult<T>> {
  if (response.status === 204) {
    return { ok: true, data: undefined as T };
  }
  const text = await response.text();
  if (!text) {
    return { ok: true, data: undefined as T };
  }
  return { ok: true, data: JSON.parse(text) as T };
}

/** Valeur du cookie staff, nom entier. `rm_session` n’est pas un préfixe accepté. */
export function staffSessionValue(setCookies: string[]): string | null {
  const prefix = `${SESSION_COOKIE}=`;
  for (const header of setCookies) {
    const first = header.split(";")[0]?.trim() ?? "";
    if (first.startsWith(prefix)) {
      return first.slice(prefix.length);
    }
  }
  return null;
}

export async function staffApi<T>(path: string, init?: RequestInit): Promise<WithSetCookie<T>> {
  try {
    const response = await fetch(`${API_BASE}${path}`, {
      ...init,
      cache: "no-store",
      headers: {
        ...(init?.body instanceof FormData ? {} : { "Content-Type": "application/json" }),
        ...(init?.headers ?? {}),
      },
    });
    const setCookies =
      typeof response.headers.getSetCookie === "function" ? response.headers.getSetCookie() : [];
    const setCookie = staffSessionValue(setCookies);
    if (!response.ok) {
      return { ...(await parseError(response)), setCookie };
    }
    return { ...(await readBody<T>(response)), setCookie };
  } catch {
    return errorBody(503, "dependency_unavailable", "API indisponible");
  }
}

export async function getMeWithCookie(cookieHeader: string): Promise<ApiResult<StaffMe>> {
  if (!cookieHeader.startsWith(`${SESSION_COOKIE}=`)) {
    return errorBody(401, "unauthorized", "Invalid or missing session");
  }
  return staffApi<StaffMe>("/v1/admin/me", {
    headers: { Cookie: cookieHeader },
  });
}
