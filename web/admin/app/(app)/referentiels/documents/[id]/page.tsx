import Link from "next/link";
import { StatusBadge, type BadgeTone } from "@/brand";
import { DataTable, LoadError } from "../../../../../components/data-table";
import { getMe } from "../../../../../lib/session";
import { staffGet, text, when } from "../../../../../lib/staff";
import { DocumentActions } from "./document-actions";
import { type FieldRow, type RuleRow, type VersionDetail } from "./document-editor";

export const dynamic = "force-dynamic";

type DocumentDetail = {
  id: string;
  code: string;
  country: string;
  document_type: string;
  side: string;
  mrz_format: string;
  enabled: boolean;
  created_at: string;
  updated_at: string;
  versions: VersionView[];
};

type VersionView = VersionDetail & {
  status: string;
  activated_at: string | null;
  retired_at: string | null;
};

const STATUS: Record<string, string> = {
  ACTIVE: "Active",
  DRAFT: "Brouillon",
  RETIRED: "Retirée",
};

function versionTone(status: string): BadgeTone {
  if (status === "ACTIVE") {
    return "success";
  }
  if (status === "DRAFT") {
    return "warning";
  }
  return "neutral";
}

export default async function DocumentPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const me = await getMe();
  const result = await staffGet<DocumentDetail>(`/v1/admin/references/documents/${id}`);
  if (!result.ok) {
    return (
      <div className="rm-page">
        <LoadError message={result.message} />
      </div>
    );
  }
  const document = result.data;
  const canWrite = me.role === "administrateur";
  const source = document.versions.find((version) => version.status === "ACTIVE") ?? document.versions[0] ?? null;
  const draft: VersionDetail = source ?? {
    id: "new",
    version: "",
    issuing_jurisdiction: null,
    reading: null,
    marks: [],
    fields: [],
    rules: [],
  };

  return (
    <div className="rm-page">
      <main className="rm-dash">
        <p className="rm-back">
          <Link href="/referentiels">
            <span className="rm-back-chevron" aria-hidden="true" />
            Référentiels
          </Link>
        </p>
        <header className="rm-page-head">
          <div>
            <div className="rm-int-title-row">
              <h1>{document.code}</h1>
              <StatusBadge
                label={document.enabled ? "Active" : "Inactive"}
                tone={document.enabled ? "success" : "neutral"}
              />
            </div>
            <p className="rm-lead">
              {document.side} · {document.country} · {document.document_type}
            </p>
          </div>
          {canWrite ? (
            <DocumentActions
              documentId={document.id}
              country={document.country}
              documentType={document.document_type}
              mrzFormat={document.mrz_format}
              enabled={document.enabled}
              version={draft}
            />
          ) : null}
        </header>
        <div className="rm-int-settings">
            <section className="rm-int-panel rm-id-card">
              <h2>Fiche</h2>
              <dl className="rm-id-grid">
                <div>
                  <dt>MRZ</dt>
                  <dd>{document.mrz_format}</dd>
                </div>
                <div>
                  <dt>État</dt>
                  <dd>{document.enabled ? "Active" : "Inactive"}</dd>
                </div>
                <div>
                  <dt>Créée</dt>
                  <dd>{when(document.created_at)}</dd>
                </div>
                <div>
                  <dt>Mise à jour</dt>
                  <dd>{when(document.updated_at)}</dd>
                </div>
              </dl>
            </section>
            {document.versions.length > 0 ? (
              document.versions.map((version) => <VersionBody key={version.id} version={version} />)
            ) : (
              <p className="rm-set-empty">Aucune version.</p>
            )}
        </div>
      </main>
    </div>
  );
}

function VersionBody({ version }: { version: VersionView }) {
  const meta = [
    version.activated_at ? `Activée le ${when(version.activated_at)}` : null,
    version.retired_at ? `Retirée le ${when(version.retired_at)}` : null,
    version.issuing_jurisdiction ? `Juridiction ${version.issuing_jurisdiction}` : null,
  ].filter((item) => item != null);

  return (
    <section className="rm-int-panel rm-set-card">
      <header className="rm-set-head">
        <div>
          <h2>Version {version.version}</h2>
          {meta.length > 0 ? <p className="rm-lead">{meta.join(" · ")}</p> : null}
        </div>
        <StatusBadge label={STATUS[version.status] ?? version.status} tone={versionTone(version.status)} />
      </header>
      {(version.marks ?? []).length > 0 ? (
        <div className="rm-int-snippet">
          <div className="rm-int-snippet-head">Signes</div>
          <ul>
            {(version.marks ?? []).map((mark) => (
              <li key={mark}>{mark}</li>
            ))}
          </ul>
        </div>
      ) : null}
      <div>
        <div className="rm-section-head">
          <h3>Champs</h3>
        </div>
        <FieldList fields={version.fields} />
      </div>
      <div>
        <div className="rm-section-head">
          <h3>Règles</h3>
        </div>
        <RuleList rules={version.rules} />
      </div>
    </section>
  );
}

function FieldList({ fields }: { fields: FieldRow[] }) {
  if (fields.length === 0) {
    return <p className="rm-set-empty">Aucun champ.</p>;
  }
  return (
    <DataTable
      columns={["Nom", "Type", "Requis", "Normaliseur", "Formats", "Indication"]}
      widths={["17%", "16%", "8%", "18%", "14%", "27%"]}
      rows={fields.map((field) => [
        <code key="name">{field.name}</code>,
        text(field.type),
        field.required ? "oui" : "non",
        text(field.normalizer),
        field.formats.length > 0 ? field.formats.join(", ") : "—",
        text(field.hint),
      ])}
    />
  );
}

function RuleList({ rules }: { rules: RuleRow[] }) {
  if (rules.length === 0) {
    return <p className="rm-set-empty">Aucune règle.</p>;
  }
  return (
    <DataTable
      columns={["Expression", "Niveau", "Sévérité", "Code"]}
      rows={rules.map((rule) => [
        <code key="expression">{rule.expression}</code>,
        text(rule.level),
        text(rule.severity),
        text(rule.code),
      ])}
    />
  );
}
