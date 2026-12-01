import Link from "next/link";
import { staffApi, type ClientAuditEvent, type ClientAuditList } from "../../../../../lib/api";
import { sessionCookieHeader } from "../../../../../lib/session";

export const dynamic = "force-dynamic";

function dash(value: string | null | undefined): string {
  const text = value?.trim();
  return text ? text : "—";
}

function formatWhen(value: string): string {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return new Intl.DateTimeFormat("fr-FR", {
    dateStyle: "short",
    timeStyle: "medium",
    timeZone: "UTC",
  }).format(date);
}

function payload(event: ClientAuditEvent): string {
  if (!event.payload || Object.keys(event.payload).length === 0) {
    return "—";
  }
  return JSON.stringify(event.payload);
}

export default async function ClientJournalPage({
  params,
  searchParams,
}: {
  params: Promise<{ id: string }>;
  searchParams: Promise<{ cursor?: string }>;
}) {
  const { id } = await params;
  const { cursor } = await searchParams;
  const header = await sessionCookieHeader();
  const query = new URLSearchParams({ limit: "50" });
  if (cursor) {
    query.set("cursor", cursor);
  }
  const audit = await staffApi<ClientAuditList>(`/v1/admin/organizations/${id}/audit?${query}`, {
    headers: { Cookie: header },
  });

  return (
    <div className="rm-page">
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>Journal client</h1>
            <p className="rm-lead">Événements de cette organisation. Les lignes ne se modifient pas.</p>
          </div>
        </header>
        <p>
          <Link href={`/organisations/${id}`}>Retour à l’organisation</Link>
        </p>
        {!audit.ok ? (
          <p role="alert" className="rm-alert">
            {audit.message || "Le journal n’a pas pu être chargé."}
          </p>
        ) : audit.data.events.length === 0 ? (
          <p>Aucun événement.</p>
        ) : (
          <>
            <div className="rm-table-wrap">
              <table className="rm-table">
                <thead>
                  <tr>
                    <th>Date</th>
                    <th>Action</th>
                    <th>Acteur</th>
                    <th>Ressource</th>
                    <th>Détail</th>
                  </tr>
                </thead>
                <tbody>
                  {audit.data.events.map((event) => (
                    <tr key={event.id}>
                      <td>{formatWhen(event.created_at)}</td>
                      <td>{event.action}</td>
                      <td>{dash(event.actor_type)}</td>
                      <td>
                        {event.resource_type} · {event.resource_id}
                      </td>
                      <td>{payload(event)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {audit.data.next_cursor ? (
              <p>
                <Link href={`/organisations/${id}/journal?cursor=${encodeURIComponent(audit.data.next_cursor)}`}>
                  Suite
                </Link>
              </p>
            ) : null}
          </>
        )}
      </main>
    </div>
  );
}
