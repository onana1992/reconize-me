import Link from "next/link";
import { StatusBadge, type BadgeTone } from "@/brand";
import { DataTable, LoadError } from "../../../../../components/data-table";
import { canOpenExtracts } from "../../../../../lib/role";
import { getMe } from "../../../../../lib/session";
import { staffGet, text, when } from "../../../../../lib/staff";
import { ExtractButton, ExtractPanel, ExtractProvider, ExtractResults } from "./extract-panel";

export const dynamic = "force-dynamic";

const PATHS: Record<string, { title: string; path: string }> = {
  identite: { title: "Identité", path: "/v1/admin/verifications" },
  authentification: { title: "Authentification", path: "/v1/admin/authentications" },
  aml: { title: "AML", path: "/v1/admin/screenings" },
  enrolement: { title: "Enrôlement", path: "/v1/admin/enrollments" },
};

export default async function DossierPage({ params }: { params: Promise<{ kind: string; id: string }> }) {
  const { kind, id } = await params;
  const me = await getMe();
  const spec = PATHS[kind];
  if (!spec) {
    return (
      <div className="rm-page">
        <LoadError message="Dossier inconnu." />
      </div>
    );
  }
  const result = await staffGet<Record<string, unknown>>(`${spec.path}/${id}`);
  if (!result.ok) {
    return (
      <div className="rm-page">
        <LoadError message={result.message} />
      </div>
    );
  }
  if (kind === "identite") {
    return <IdentityDossier id={id} data={result.data} canExtract={canOpenExtracts(me.role)} />;
  }
  if (kind === "authentification") {
    return <AuthenticationDossier id={id} data={result.data} canExtract={canOpenExtracts(me.role)} />;
  }
  if (kind === "aml") {
    return <AmlDossier id={id} data={result.data} canExtract={canOpenExtracts(me.role)} />;
  }
  if (kind === "enrolement") {
    return <EnrollmentDossier id={id} data={result.data} canExtract={canOpenExtracts(me.role)} />;
  }
  const fields = Object.entries(result.data).filter(([key]) => key !== "hits");
  const hits = Array.isArray(result.data.hits) ? (result.data.hits as Record<string, unknown>[]) : [];
  return (
    <div className="rm-page">
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>{spec.title}</h1>
            <p className="rm-lead">{id}</p>
          </div>
        </header>
        <DataTable
          columns={["Champ", "Valeur"]}
          rows={fields.map(([key, value]) => [key, whenish(key, value)])}
        />
        {hits.length > 0 ? (
          <>
            <h2>Correspondances</h2>
            <DataTable
              columns={["Catégorie", "Score", "Qualification"]}
              rows={hits.map((hit) => [text(hit.category as string), text(hit.score as number), text(hit.disposition as string)])}
            />
          </>
        ) : null}
        {canOpenExtracts(me.role) ? (
          <ExtractPanel kind={kind} id={id} />
        ) : (
          <p>Les extraits et les médias sont réservés à la conformité.</p>
        )}
      </main>
    </div>
  );
}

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

const SOURCE: Record<string, string> = {
  idv: "Identité",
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

const CATEGORY: Record<string, string> = {
  sanction: "Sanction",
  debarment: "Exclusion",
  crime: "Crime",
  pep: "PPE",
  rca: "Proche",
};

const DISPOSITION: Record<string, string> = {
  unreviewed: "Non revue",
  false_positive: "Faux positif",
  true_positive: "Vrai positif",
};

const VERDICT: Record<string, string> = {
  conforme: "Conforme",
  a_verifier: "À vérifier",
  suspect: "Suspect",
};

function named(map: Record<string, string>, value: unknown): string {
  if (typeof value !== "string" || value.length === 0) {
    return "—";
  }
  return map[value] ?? value;
}

function tone(status: string): BadgeTone {
  if (status === "approved" || status === "completed" || status === "active") {
    return "success";
  }
  if (status === "declined" || status === "cancelled" || status === "expired" || status === "failed" || status === "revoked") {
    return "danger";
  }
  if (status === "review" || status === "retired") {
    return "warning";
  }
  return "info";
}

function score(value: unknown): string {
  const number = typeof value === "number" ? value : typeof value === "string" ? Number(value) : Number.NaN;
  if (Number.isNaN(number)) {
    return "—";
  }
  return new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 3 }).format(number);
}

function IdentityDossier({
  id,
  data,
  canExtract,
}: {
  id: string;
  data: Record<string, unknown>;
  canExtract: boolean;
}) {
  const status = typeof data.status === "string" ? data.status : "";
  const organizationId = typeof data.organization_id === "string" ? data.organization_id : null;
  const organization = typeof data.organization_name === "string" && data.organization_name ? data.organization_name : "Identité";
  const reference = typeof data.external_id === "string" && data.external_id ? data.external_id : null;
  const screeningId = typeof data.screening_id === "string" ? data.screening_id : null;
  const hasAuthenticity = ["authenticity_verdict", "authenticity_score", "authenticity_zone_count", "template_id", "authenticity_version"].some(
    (key) => data[key] !== null && data[key] !== undefined && data[key] !== "",
  );
  const page = (
    <div className="rm-page">
      <main className="rm-dash">
        <p className="rm-back">
          <Link href="/dossiers">
            <span className="rm-back-chevron" aria-hidden="true" />
            Dossiers
          </Link>
        </p>
        <header className="rm-page-head">
          <div>
            <div className="rm-int-title-row">
              <h1>{organization}</h1>
              <StatusBadge label={named(STATUS, status)} tone={tone(status)} />
            </div>
            <p className="rm-lead">{reference ?? "Sans référence"}</p>
          </div>
          {canExtract ? (
            <div className="rm-page-head-actions">
              <ExtractButton kind="identite" id={id} />
            </div>
          ) : null}
        </header>
        <div className="rm-int-settings">
          <section className="rm-int-panel rm-id-card">
            <h2>Fiche</h2>
            <dl className="rm-id-grid">
              <div>
                <dt>Organisation</dt>
                <dd>
                  {organizationId ? <Link href={`/organisations/${organizationId}`}>{organization}</Link> : organization}
                </dd>
              </div>
              <div>
                <dt>Référence</dt>
                <dd>{reference ?? "—"}</dd>
              </div>
              <div>
                <dt>Décision</dt>
                <dd>{named(DECISION, data.decision)}</dd>
              </div>
              <div>
                <dt>Motifs</dt>
                <dd>{text(data.reasons as string | null)}</dd>
              </div>
              <div>
                <dt>Créé</dt>
                <dd>{when(data.created_at as string | null)}</dd>
              </div>
              <div>
                <dt>Mise à jour</dt>
                <dd>{when(data.updated_at as string | null)}</dd>
              </div>
              <div>
                <dt>Filtrage</dt>
                <dd>
                  {screeningId ? <Link href={`/dossiers/aml/${screeningId}`}>Ouvrir</Link> : "—"}
                </dd>
              </div>
              <div>
                <dt>Identifiant</dt>
                <dd>
                  <code>{id}</code>
                </dd>
              </div>
            </dl>
          </section>
          {hasAuthenticity ? (
            <section className="rm-int-panel rm-id-card">
              <h2>Authenticité</h2>
              <dl className="rm-id-grid">
                <div>
                  <dt>Verdict</dt>
                  <dd>{named(VERDICT, data.authenticity_verdict)}</dd>
                </div>
                <div>
                  <dt>Score</dt>
                  <dd>{score(data.authenticity_score)}</dd>
                </div>
                <div>
                  <dt>Zones</dt>
                  <dd>{text(data.authenticity_zone_count as number | null)}</dd>
                </div>
                <div>
                  <dt>Gabarit</dt>
                  <dd>{data.template_id ? <code>{String(data.template_id)}</code> : "—"}</dd>
                </div>
                <div>
                  <dt>Version</dt>
                  <dd>{text(data.authenticity_version as string | null)}</dd>
                </div>
              </dl>
            </section>
          ) : null}
          <section className="rm-int-panel rm-id-card">
            <h2>Contexte</h2>
            <dl className="rm-id-grid">
              <div>
                <dt>Intégration</dt>
                <dd>{data.integration_id ? <code>{String(data.integration_id)}</code> : "—"}</dd>
              </div>
              <div>
                <dt>Règles</dt>
                <dd>{text(data.rules_version as string | null)}</dd>
              </div>
              <div>
                <dt>Politique</dt>
                <dd>{text(data.policy_version as number | null)}</dd>
              </div>
              <div>
                <dt>Scénario</dt>
                <dd>{text(data.sandbox_scenario as string | null)}</dd>
              </div>
            </dl>
          </section>
          {canExtract ? (
            <ExtractResults />
          ) : (
            <p className="rm-set-empty">Les extraits et les médias sont réservés à la conformité.</p>
          )}
        </div>
      </main>
    </div>
  );
  return canExtract ? <ExtractProvider>{page}</ExtractProvider> : page;
}

function AuthenticationDossier({
  id,
  data,
  canExtract,
}: {
  id: string;
  data: Record<string, unknown>;
  canExtract: boolean;
}) {
  const status = typeof data.status === "string" ? data.status : "";
  const organizationId = typeof data.organization_id === "string" ? data.organization_id : null;
  const organization = typeof data.organization_name === "string" && data.organization_name ? data.organization_name : "Authentification";
  const reference = typeof data.external_id === "string" && data.external_id ? data.external_id : null;
  const enrollmentId = typeof data.enrollment_id === "string" ? data.enrollment_id : null;
  const page = (
    <div className="rm-page">
      <main className="rm-dash">
        <p className="rm-back">
          <Link href="/dossiers?onglet=authentification">
            <span className="rm-back-chevron" aria-hidden="true" />
            Dossiers
          </Link>
        </p>
        <header className="rm-page-head">
          <div>
            <div className="rm-int-title-row">
              <h1>{organization}</h1>
              <StatusBadge label={named(STATUS, status)} tone={tone(status)} />
            </div>
            <p className="rm-lead">{reference ?? "Sans référence"}</p>
          </div>
          {canExtract ? (
            <div className="rm-page-head-actions">
              <ExtractButton kind="authentification" id={id} />
            </div>
          ) : null}
        </header>
        <div className="rm-int-settings">
          <section className="rm-int-panel rm-id-card">
            <h2>Fiche</h2>
            <dl className="rm-id-grid">
              <div>
                <dt>Organisation</dt>
                <dd>
                  {organizationId ? <Link href={`/organisations/${organizationId}`}>{organization}</Link> : organization}
                </dd>
              </div>
              <div>
                <dt>Référence</dt>
                <dd>{reference ?? "—"}</dd>
              </div>
              <div>
                <dt>Motifs</dt>
                <dd>{text(data.reasons as string | null)}</dd>
              </div>
              <div>
                <dt>Échec</dt>
                <dd>{text(data.failure_reason as string | null)}</dd>
              </div>
              <div>
                <dt>Créé</dt>
                <dd>{when(data.created_at as string | null)}</dd>
              </div>
              <div>
                <dt>Décidé</dt>
                <dd>{when(data.decided_at as string | null)}</dd>
              </div>
              <div>
                <dt>Enrôlement</dt>
                <dd>{enrollmentId ? <Link href={`/dossiers/enrolement/${enrollmentId}`}>Ouvrir</Link> : "—"}</dd>
              </div>
              <div>
                <dt>Identifiant</dt>
                <dd>
                  <code>{id}</code>
                </dd>
              </div>
            </dl>
          </section>
          <section className="rm-int-panel rm-id-card">
            <h2>Correspondance</h2>
            <dl className="rm-id-grid">
              <div>
                <dt>Score</dt>
                <dd>{score(data.match_score)}</dd>
              </div>
              <div>
                <dt>Tentatives</dt>
                <dd>{text(data.attempts as number | null)}</dd>
              </div>
              <div>
                <dt>Moteur</dt>
                <dd>{text(data.engine as string | null)}</dd>
              </div>
            </dl>
          </section>
          <section className="rm-int-panel rm-id-card">
            <h2>Contexte</h2>
            <dl className="rm-id-grid">
              <div>
                <dt>Intégration</dt>
                <dd>{data.integration_id ? <code>{String(data.integration_id)}</code> : "—"}</dd>
              </div>
              <div>
                <dt>Politique</dt>
                <dd>{text(data.policy_version as string | null)}</dd>
              </div>
            </dl>
          </section>
          {canExtract ? (
            <ExtractResults />
          ) : (
            <p className="rm-set-empty">Les extraits et les médias sont réservés à la conformité.</p>
          )}
        </div>
      </main>
    </div>
  );
  return canExtract ? <ExtractProvider>{page}</ExtractProvider> : page;
}

function AmlDossier({
  id,
  data,
  canExtract,
}: {
  id: string;
  data: Record<string, unknown>;
  canExtract: boolean;
}) {
  const status = typeof data.status === "string" ? data.status : "";
  const organizationId = typeof data.organization_id === "string" ? data.organization_id : null;
  const organization = typeof data.organization_name === "string" && data.organization_name ? data.organization_name : "AML";
  const reference = typeof data.external_id === "string" && data.external_id ? data.external_id : null;
  const verificationId = typeof data.verification_id === "string" ? data.verification_id : null;
  const hits = Array.isArray(data.hits) ? data.hits.filter((hit) => typeof hit === "object" && hit !== null) : [];
  const page = (
    <div className="rm-page">
      <main className="rm-dash">
        <p className="rm-back">
          <Link href="/dossiers?onglet=aml">
            <span className="rm-back-chevron" aria-hidden="true" />
            Dossiers
          </Link>
        </p>
        <header className="rm-page-head">
          <div>
            <div className="rm-int-title-row">
              <h1>{organization}</h1>
              <StatusBadge label={named(STATUS, status)} tone={tone(status)} />
            </div>
            <p className="rm-lead">{reference ?? "Sans référence"}</p>
          </div>
          {canExtract ? (
            <div className="rm-page-head-actions">
              <ExtractButton kind="aml" id={id} />
            </div>
          ) : null}
        </header>
        <div className="rm-int-settings">
          <section className="rm-int-panel rm-id-card">
            <h2>Fiche</h2>
            <dl className="rm-id-grid">
              <div>
                <dt>Organisation</dt>
                <dd>
                  {organizationId ? <Link href={`/organisations/${organizationId}`}>{organization}</Link> : organization}
                </dd>
              </div>
              <div>
                <dt>Référence</dt>
                <dd>{reference ?? "—"}</dd>
              </div>
              <div>
                <dt>Issue</dt>
                <dd>{named(OUTCOME, data.outcome)}</dd>
              </div>
              <div>
                <dt>Échec</dt>
                <dd>{text(data.failure_reason as string | null)}</dd>
              </div>
              <div>
                <dt>Créé</dt>
                <dd>{when(data.created_at as string | null)}</dd>
              </div>
              <div>
                <dt>Identité</dt>
                <dd>{verificationId ? <Link href={`/dossiers/identite/${verificationId}`}>Ouvrir</Link> : "—"}</dd>
              </div>
              <div>
                <dt>Identifiant</dt>
                <dd>
                  <code>{id}</code>
                </dd>
              </div>
            </dl>
          </section>
          <section className="rm-int-panel rm-set-card">
            <header className="rm-set-head">
              <h2>Correspondances</h2>
            </header>
            {hits.length === 0 ? (
              <p className="rm-set-empty">Aucune correspondance.</p>
            ) : (
              <DataTable
                columns={["Catégorie", "Score", "Qualification"]}
                rows={hits.map((hit) => {
                  const row = hit as Record<string, unknown>;
                  return [named(CATEGORY, row.category), score(row.score), named(DISPOSITION, row.disposition)];
                })}
              />
            )}
          </section>
          <section className="rm-int-panel rm-id-card">
            <h2>Contexte</h2>
            <dl className="rm-id-grid">
              <div>
                <dt>Intégration</dt>
                <dd>{data.integration_id ? <code>{String(data.integration_id)}</code> : "—"}</dd>
              </div>
              <div>
                <dt>Moteur</dt>
                <dd>{text(data.engine as string | null)}</dd>
              </div>
              <div>
                <dt>Politique</dt>
                <dd>{text(data.policy_version as string | null)}</dd>
              </div>
              <div>
                <dt>Corpus</dt>
                <dd>{text(data.corpus_version as string | null)}</dd>
              </div>
            </dl>
          </section>
          {canExtract ? (
            <ExtractResults />
          ) : (
            <p className="rm-set-empty">Les extraits et les médias sont réservés à la conformité.</p>
          )}
        </div>
      </main>
    </div>
  );
  return canExtract ? <ExtractProvider>{page}</ExtractProvider> : page;
}

function EnrollmentDossier({
  id,
  data,
  canExtract,
}: {
  id: string;
  data: Record<string, unknown>;
  canExtract: boolean;
}) {
  const status = typeof data.status === "string" ? data.status : "";
  const organizationId = typeof data.organization_id === "string" ? data.organization_id : null;
  const organization = typeof data.organization_name === "string" && data.organization_name ? data.organization_name : "Enrôlement";
  const reference = typeof data.external_id === "string" && data.external_id ? data.external_id : null;
  const verificationId = typeof data.source_verification_id === "string" ? data.source_verification_id : null;
  const page = (
    <div className="rm-page">
      <main className="rm-dash">
        <p className="rm-back">
          <Link href="/dossiers?onglet=enrolements">
            <span className="rm-back-chevron" aria-hidden="true" />
            Dossiers
          </Link>
        </p>
        <header className="rm-page-head">
          <div>
            <div className="rm-int-title-row">
              <h1>{organization}</h1>
              <StatusBadge label={named(STATUS, status)} tone={tone(status)} />
            </div>
            <p className="rm-lead">{reference ?? "Sans référence"}</p>
          </div>
          {canExtract ? (
            <div className="rm-page-head-actions">
              <ExtractButton kind="enrolement" id={id} />
            </div>
          ) : null}
        </header>
        <div className="rm-int-settings">
          <section className="rm-int-panel rm-id-card">
            <h2>Fiche</h2>
            <dl className="rm-id-grid">
              <div>
                <dt>Organisation</dt>
                <dd>
                  {organizationId ? <Link href={`/organisations/${organizationId}`}>{organization}</Link> : organization}
                </dd>
              </div>
              <div>
                <dt>Référence</dt>
                <dd>{reference ?? "—"}</dd>
              </div>
              <div>
                <dt>Source</dt>
                <dd>{named(SOURCE, data.source)}</dd>
              </div>
              <div>
                <dt>Identité</dt>
                <dd>{verificationId ? <Link href={`/dossiers/identite/${verificationId}`}>Ouvrir</Link> : "—"}</dd>
              </div>
              <div>
                <dt>Créé</dt>
                <dd>{when(data.created_at as string | null)}</dd>
              </div>
              <div>
                <dt>Terminé</dt>
                <dd>{when(data.ended_at as string | null)}</dd>
              </div>
              <div>
                <dt>Identifiant</dt>
                <dd>
                  <code>{id}</code>
                </dd>
              </div>
            </dl>
          </section>
          {canExtract ? (
            <ExtractResults />
          ) : (
            <p className="rm-set-empty">Les extraits et les médias sont réservés à la conformité.</p>
          )}
        </div>
      </main>
    </div>
  );
  return canExtract ? <ExtractProvider>{page}</ExtractProvider> : page;
}

function whenish(key: string, value: unknown): string {
  if (typeof value === "string" && key.endsWith("_at")) {
    return when(value);
  }
  if (value === null || value === undefined) {
    return "—";
  }
  return String(value);
}
