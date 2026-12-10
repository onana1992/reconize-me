export async function downloadDossierArchive(body: {
  ids: string[];
  integrationId?: string;
}): Promise<{ ok: true; absent: number } | { ok: false; message: string }> {
  const response = await fetch("/api/dossier-export", {
    method: "POST",
    credentials: "same-origin",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  const type = response.headers.get("Content-Type") ?? "";
  if (!response.ok || !type.includes("zip")) {
    const payload = (await response.json().catch(() => null)) as { error?: { message?: string } } | null;
    return { ok: false, message: payload?.error?.message ?? "" };
  }
  const blob = await response.blob();
  const disposition = response.headers.get("Content-Disposition") ?? "";
  const match = disposition.match(/filename="([^"]+)"/);
  const link = document.createElement("a");
  link.href = URL.createObjectURL(blob);
  link.download = match?.[1] ?? "dossiers.zip";
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(link.href);
  const absent = Number(response.headers.get("X-Dossier-Absent-Count") ?? "0");
  return { ok: true, absent: Number.isFinite(absent) ? absent : 0 };
}
