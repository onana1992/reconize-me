"use server";

import { consoleApi, type ApiResult } from "../../../lib/api";
import { sessionCookieHeader } from "../../../lib/session";

export async function deleteDossierAction(
  kind: "verification" | "authentication" | "screening",
  id: string,
): Promise<ApiResult<void>> {
  const path =
    kind === "verification"
      ? `/v1/console/verifications/${encodeURIComponent(id)}`
      : kind === "authentication"
        ? `/v1/console/authentications/${encodeURIComponent(id)}`
        : `/v1/console/screenings/${encodeURIComponent(id)}`;
  return consoleApi(path, await sessionCookieHeader(), { method: "DELETE" });
}
