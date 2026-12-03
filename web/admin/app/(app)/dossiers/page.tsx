import Link from "next/link";
import { PagedTable } from "../../../components/paged-table";
import { LoadError } from "../../../components/data-table";
import { staffGet, text, when } from "../../../lib/staff";

export const dynamic = "force-dynamic";

type Row = {
  id: string;
  organization_name: string | null;
  status: string;
  external_id: string | null;
  created_at: string;
  decision?: string | null;
  outcome?: string | null;
};

const TABS = [
  { id: "identite", label: "Identité" },
  { id: "authentification", label: "Authentification" },
  { id: "aml", label: "AML" },
  { id: "enrolements", label: "Enrôlements" },
] as const;

type TabId = (typeof TABS)[number]["id"];

const STATUS: Record<string, string> = {
  created: "Créé",
  pending_consent: "Consentement",
  pending_applicant: "Demandeur",
  document: "Document",
  recapture_requested: "Reprise",
  selfie: "Selfie",
  processing: "Traitement",
  review: "Revue",
  approved: "Approuvé",
  declined: "Refusé",
  expired: "Expiré",
  cancelled: "Annulé",
  failed: "Échec",
  completed: "Terminé",
  active: "Actif",
  retired: "Retiré",
  revoked: "Révoqué",
};

const DECISION: Record<string, string> = {
  approved: "Approuvée",
  declined: "Refusée",
  review: "Revue",
};

const OUTCOME: Record<string, string> = {
  clear: "Sans correspondance",
  potential_match: "Correspondance possible",
  confirmed_match: "Correspondance confirmée",
};

function named(map: Record<string, string>, value: string | null | undefined): string {
  if (!value) {
    return "—";
  }
  return map[value] ?? value;
}

function open(href: string) {
  return (
    <Link href={href} className="rm-button" data-variant="secondary">
      Ouvrir
    </Link>
  );
}

export default async function DossiersPage({
  searchParams,
}: {
  searchParams: Promise<{ onglet?: string }>;
}) {
  const requested = (await searchParams).onglet;
  const tab: TabId = TABS.some((item) => item.id === requested) ? (requested as TabId) : "identite";

  return (
    <div className="rm-page">
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>Dossiers</h1>
            <p className="rm-lead">Liste des dossiers.</p>
          </div>
        </header>
        <div className="rm-ref-tabs" role="tablist" aria-label="Dossiers">
          {TABS.map((item) => (
            <a
              key={item.id}
              href={item.id === "identite" ? "/dossiers" : `/dossiers?onglet=${item.id}`}
              role="tab"
              aria-selected={tab === item.id}
              aria-controls={`dossiers-${item.id}`}
            >
              {item.label}
            </a>
          ))}
        </div>
        <div role="tabpanel" id={`dossiers-${tab}`}>
          {tab === "identite" ? <Identity /> : null}
          {tab === "authentification" ? <Authentications /> : null}
          {tab === "aml" ? <Screenings /> : null}
          {tab === "enrolements" ? <Enrollments /> : null}
        </div>
      </main>
    </div>
  );
}

async function Identity() {
  const result = await staffGet<{ verifications: Row[] }>("/v1/admin/verifications?limit=100");
  if (!result.ok) {
    return <LoadError message={result.message} />;
  }
  return (
    <PagedTable
      columns={["Organisation", "Statut", "Décision", "Référence", "Date"]}
      rows={result.data.verifications.map((row) => {
        const organization = text(row.organization_name);
        const status = named(STATUS, row.status);
        const decision = named(DECISION, row.decision);
        const reference = text(row.external_id);
        const created = when(row.created_at);
        return {
          key: row.id,
          text: [organization, status, decision, reference, created],
          cells: [organization, status, decision, reference, created],
          action: open(`/dossiers/identite/${row.id}`),
        };
      })}
    />
  );
}

async function Authentications() {
  const result = await staffGet<{ authentications: Row[] }>("/v1/admin/authentications?limit=100");
  if (!result.ok) {
    return <LoadError message={result.message} />;
  }
  return (
    <PagedTable
      columns={["Organisation", "Statut", "Référence", "Date"]}
      rows={result.data.authentications.map((row) => {
        const organization = text(row.organization_name);
        const status = named(STATUS, row.status);
        const reference = text(row.external_id);
        const created = when(row.created_at);
        return {
          key: row.id,
          text: [organization, status, reference, created],
          cells: [organization, status, reference, created],
          action: open(`/dossiers/authentification/${row.id}`),
        };
      })}
    />
  );
}

async function Screenings() {
  const result = await staffGet<{ screenings: Row[] }>("/v1/admin/screenings?limit=100");
  if (!result.ok) {
    return <LoadError message={result.message} />;
  }
  return (
    <PagedTable
      columns={["Organisation", "Statut", "Issue", "Date"]}
      rows={result.data.screenings.map((row) => {
        const organization = text(row.organization_name);
        const status = named(STATUS, row.status);
        const outcome = named(OUTCOME, row.outcome);
        const created = when(row.created_at);
        return {
          key: row.id,
          text: [organization, status, outcome, created],
          cells: [organization, status, outcome, created],
          action: open(`/dossiers/aml/${row.id}`),
        };
      })}
    />
  );
}

async function Enrollments() {
  const result = await staffGet<{ enrollments: Row[] }>("/v1/admin/enrollments?limit=100");
  if (!result.ok) {
    return <LoadError message={result.message} />;
  }
  return (
    <PagedTable
      columns={["Organisation", "Statut", "Référence", "Date"]}
      rows={result.data.enrollments.map((row) => {
        const organization = text(row.organization_name);
        const status = named(STATUS, row.status);
        const reference = text(row.external_id);
        const created = when(row.created_at);
        return {
          key: row.id,
          text: [organization, status, reference, created],
          cells: [organization, status, reference, created],
          action: open(`/dossiers/enrolement/${row.id}`),
        };
      })}
    />
  );
}
