import Link from "next/link";
import { StatusBadge, type BadgeTone } from "@/brand";
import { DataTable, LoadError } from "../../../../../components/data-table";
import { getMe } from "../../../../../lib/session";
import { staffGet, text, when } from "../../../../../lib/staff";
import { TemplateActions } from "./template-actions";

export const dynamic = "force-dynamic";

type TemplateDetail = {
  id: string;
  document_id: string;
  code: string;
  side: string;
  version: string;
  status: string;
  checksum_present: boolean;
  sha256: string | null;
  image_width: number | null;
  image_height: number | null;
  definition_id: string | null;
  created_at: string;
  updated_at: string;
  zones: { name: string; role: string }[];
};

const ROLES: Record<string, string> = {
  document: "Carte",
  fixed: "Marque fixe",
  value: "Champ",
  region: "Région",
};

function tone(status: string): BadgeTone {
  return status === "active" ? "success" : "warning";
}

function label(status: string): string {
  return status === "active" ? "Actif" : "Brouillon";
}

export default async function TemplatePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const me = await getMe();
  const result = await staffGet<TemplateDetail>(`/v1/admin/references/templates/${id}`);
  if (!result.ok) {
    return (
      <div className="rm-page">
        <LoadError message={result.message} />
      </div>
    );
  }
  const template = result.data;
  const canWrite = me.role === "administrateur";
  const size =
    template.image_width && template.image_height
      ? `${template.image_width} × ${template.image_height}`
      : "—";

  return (
    <div className="rm-page">
      <main className="rm-dash">
        <p className="rm-back">
          <Link href="/referentiels?onglet=gabarits">
            <span className="rm-back-chevron" aria-hidden="true" />
            Gabarits
          </Link>
        </p>
        <header className="rm-page-head">
          <div>
            <div className="rm-int-title-row">
              <h1>{template.code}</h1>
              <StatusBadge label={label(template.status)} tone={tone(template.status)} />
            </div>
            <p className="rm-lead">
              {template.side} · {template.version}
            </p>
          </div>
          {canWrite ? (
            <TemplateActions templateId={template.id} definitionId={template.definition_id} />
          ) : null}
        </header>
        <div className="rm-int-settings">
          <section className="rm-int-panel rm-id-card">
            <h2>Référence</h2>
            {template.checksum_present ? (
              <img
                className="rm-gabarit-photo"
                src={`/referentiels/gabarits/${template.id}/photo`}
                alt={`Spécimen ${template.document_id}`}
              />
            ) : (
              <p className="rm-set-empty">Aucune photo.</p>
            )}
          </section>
          <section className="rm-int-panel rm-id-card">
            <h2>Fiche</h2>
            <dl className="rm-id-grid">
              <div>
                <dt>Identifiant</dt>
                <dd>
                  <code>{template.document_id}</code>
                </dd>
              </div>
              <div>
                <dt>Face</dt>
                <dd>{text(template.side)}</dd>
              </div>
              <div>
                <dt>Version</dt>
                <dd>{text(template.version)}</dd>
              </div>
              <div>
                <dt>Somme</dt>
                <dd>{template.checksum_present && template.sha256 ? <code>{template.sha256}</code> : "absente"}</dd>
              </div>
              <div>
                <dt>Image</dt>
                <dd>{size}</dd>
              </div>
              <div>
                <dt>Créé</dt>
                <dd>{when(template.created_at)}</dd>
              </div>
              <div>
                <dt>Mise à jour</dt>
                <dd>{when(template.updated_at)}</dd>
              </div>
            </dl>
          </section>
          <section className="rm-int-panel rm-set-card">
            <header className="rm-set-head">
              <h2>Zones</h2>
            </header>
            {template.zones.length === 0 ? (
              <p className="rm-set-empty">Aucune zone.</p>
            ) : (
              <DataTable
                columns={["Nom", "Rôle"]}
                rows={template.zones.map((zone) => [
                  <code key="name">{zone.name}</code>,
                  ROLES[zone.role] ?? text(zone.role),
                ])}
              />
            )}
          </section>
        </div>
      </main>
    </div>
  );
}
