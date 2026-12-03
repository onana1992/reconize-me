import { API_BASE, SESSION_COOKIE } from "../../../../../../lib/api";
import { sessionCookieHeader } from "../../../../../../lib/session";

export async function GET(_request: Request, context: { params: Promise<{ id: string }> }) {
  const { id } = await context.params;
  if (!/^[0-9a-fA-F-]{36}$/.test(id)) {
    return new Response(null, { status: 404 });
  }
  const header = await sessionCookieHeader();
  if (!header.startsWith(`${SESSION_COOKIE}=`)) {
    return new Response(null, { status: 401 });
  }
  const response = await fetch(`${API_BASE}/v1/admin/references/templates/${id}/photo`, {
    headers: { Cookie: header },
    cache: "no-store",
  });
  if (!response.ok) {
    return new Response(null, { status: response.status });
  }
  const type = response.headers.get("content-type") ?? "image/jpeg";
  const body = await response.arrayBuffer();
  return new Response(body, {
    status: 200,
    headers: {
      "Content-Type": type,
      "Cache-Control": "no-store",
    },
  });
}
