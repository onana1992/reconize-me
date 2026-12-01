import { DataTable, LoadError } from "../../../../../components/data-table";
import { canOpenExtracts } from "../../../../../lib/role";
import { getMe } from "../../../../../lib/session";
import { staffGet, text, when } from "../../../../../lib/staff";
import { ExtractPanel } from "./extract-panel";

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

function whenish(key: string, value: unknown): string {
  if (typeof value === "string" && key.endsWith("_at")) {
    return when(value);
  }
  if (value === null || value === undefined) {
    return "—";
  }
  return String(value);
}
