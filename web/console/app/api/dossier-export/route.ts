import { sessionCookieHeader } from "../../../lib/session";

const API_BASE = process.env.API_BASE_URL ?? "http://127.0.0.1:8080";

export async function POST(request: Request) {
  const cookie = await sessionCookieHeader();
  if (!cookie) {
    return Response.json({ error: { code: "unauthorized", message: "Session expirée" } }, { status: 401 });
  }
  const payload = (await request.json().catch(() => ({}))) as {
    ids?: string[];
    integrationId?: string;
  };
  const query = payload.integrationId ? `?integration_id=${encodeURIComponent(payload.integrationId)}` : "";
  const upstream = await fetch(`${API_BASE}/v1/console/verifications/export${query}`, {
    method: "POST",
    cache: "no-store",
    headers: {
      "Content-Type": "application/json",
      Cookie: cookie,
    },
    body: JSON.stringify({ ids: payload.ids ?? [] }),
  });
  if (!upstream.ok) {
    const text = await upstream.text();
    return new Response(text, {
      status: upstream.status,
      headers: { "Content-Type": upstream.headers.get("Content-Type") ?? "application/json" },
    });
  }
  return new Response(upstream.body, {
    status: 200,
    headers: {
      "Content-Type": "application/zip",
      "Content-Disposition": upstream.headers.get("Content-Disposition") ?? "attachment; filename=\"dossiers.zip\"",
      "X-Dossier-Absent-Count": upstream.headers.get("X-Dossier-Absent-Count") ?? "0",
    },
  });
}
