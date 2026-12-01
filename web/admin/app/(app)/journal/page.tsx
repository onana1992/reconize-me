import { PagedTable } from "../../../components/paged-table";
import { staffApi, type StaffAuditEvent, type StaffAuditList } from "../../../lib/api";
import { sessionCookieHeader } from "../../../lib/session";

export const dynamic = "force-dynamic";

const ACTIONS: Record<string, string> = {
  "staff.login": "Connexion",
  "staff.logout": "Déconnexion",
  "staff.invited": "Invitation",
  "staff.invite_accepted": "Invitation acceptée",
  "staff.removed": "Retrait",
  "staff.role_changed": "Changement de rôle",
  "staff.extract_opened": "Ouverture d’extrait",
  "staff.media_opened": "Ouverture de média",
  "staff.suspended": "Suspension",
  "staff.reactivated": "Réactivation",
  "staff.key_revoked": "Révocation",
  "staff.webhook_retried": "Relance",
  "staff.adjusted": "Ajustement",
  "staff.document_created": "Définition ajoutée",
  "staff.document_updated": "Définition modifiée",
  "staff.document_deleted": "Définition retirée",
  "staff.template_created": "Gabarit ajouté",
  "staff.template_updated": "Gabarit modifié",
  "staff.template_deleted": "Gabarit retiré",
  "staff.floors_updated": "Planchers modifiés",
};

function actionLabel(action: string): string {
  return ACTIONS[action] ?? action;
}

function dash(value: string | null | undefined): string {
  const text = value?.trim();
  return text ? text : "—";
}

function resource(event: StaffAuditEvent): string {
  if (!event.resource_id) {
    return event.resource_type;
  }
  return `${event.resource_type} · ${event.resource_id}`;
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

async function loadJournal(header: string): Promise<{ ok: true; events: StaffAuditEvent[] } | { ok: false; message: string }> {
  const events: StaffAuditEvent[] = [];
  const seen = new Set<string>();
  let cursor: string | null = null;
  for (let page = 0; page < 20; page += 1) {
    const query = new URLSearchParams({ limit: "100" });
    if (cursor) {
      query.set("cursor", cursor);
    }
    const audit = await staffApi<StaffAuditList>(`/v1/admin/audit?${query}`, {
      headers: { Cookie: header },
    });
    if (!audit.ok) {
      return { ok: false, message: audit.message || "Le journal n’a pas pu être chargé." };
    }
    events.push(...audit.data.events);
    const next = audit.data.next_cursor;
    if (!next || seen.has(next)) {
      return { ok: true, events };
    }
    seen.add(next);
    cursor = next;
  }
  return { ok: true, events };
}

export default async function JournalPage() {
  const header = await sessionCookieHeader();
  const audit = await loadJournal(header);

  return (
    <div className="rm-page">
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>Journal</h1>
            <p className="rm-lead">Actions de l’équipe. Les lignes ne se modifient pas.</p>
          </div>
        </header>
        {!audit.ok ? (
          <p role="alert" className="rm-alert">
            {audit.message}
          </p>
        ) : audit.events.length === 0 ? (
          <p>Aucune action.</p>
        ) : (
          <PagedTable
            columns={["Date", "Action", "E-mail", "Ressource", "Organisation", "Motif", "Adresse IP"]}
            rows={audit.events.map((event) => ({
              key: String(event.id),
              cells: [
                formatWhen(event.created_at),
                actionLabel(event.action),
                dash(event.email),
                resource(event),
                dash(event.organization_id),
                dash(event.reason),
                dash(event.ip_address),
              ],
            }))}
          />
        )}
      </main>
    </div>
  );
}
