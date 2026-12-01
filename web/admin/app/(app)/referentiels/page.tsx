import { LoadError } from "../../../components/data-table";
import { getMe } from "../../../lib/session";
import { staffGet } from "../../../lib/staff";
import { FloorCards, type Floors } from "./floor-cards";
import { CataloguePanel, FloorEditor, TemplatePanel, type DocumentRow, type TemplateRow } from "./reference-forms";

export const dynamic = "force-dynamic";

type Documents = { documents: DocumentRow[] };
type Templates = { templates: TemplateRow[] };

const TABS = [
  { id: "catalogues", label: "Catalogues" },
  { id: "gabarits", label: "Gabarits" },
  { id: "plancher", label: "Plancher" },
] as const;

type TabId = (typeof TABS)[number]["id"];

export default async function ReferencesPage({
  searchParams,
}: {
  searchParams: Promise<{ onglet?: string }>;
}) {
  const requested = (await searchParams).onglet;
  const tab: TabId = requested === "gabarits" || requested === "plancher" ? requested : "catalogues";
  const me = await getMe();
  const canWrite = me.role === "administrateur";

  return (
    <div className="rm-page">
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>Référentiels</h1>
            <p className="rm-lead">
              Catalogue, gabarits et planchers. Ouvrir une définition montre ses versions, ses champs et ses règles. L’écriture est réservée à l’administrateur, avec un motif.
            </p>
          </div>
        </header>
        <div className="rm-ref-tabs" role="tablist" aria-label="Référentiels">
          {TABS.map((item) => (
            <a
              key={item.id}
              href={item.id === "catalogues" ? "/referentiels" : `/referentiels?onglet=${item.id}`}
              role="tab"
              aria-selected={tab === item.id}
              aria-controls={`ref-${item.id}`}
            >
              {item.label}
            </a>
          ))}
        </div>
        <div role="tabpanel" id={`ref-${tab}`}>
          {tab === "catalogues" ? <Catalogue canWrite={canWrite} /> : null}
          {tab === "gabarits" ? <Gabarits canWrite={canWrite} /> : null}
          {tab === "plancher" ? <Plancher canWrite={canWrite} /> : null}
        </div>
      </main>
    </div>
  );
}

async function Catalogue({ canWrite }: { canWrite: boolean }) {
  const documents = await staffGet<Documents>("/v1/admin/references/documents");
  if (!documents.ok) {
    return <LoadError message={documents.message} />;
  }
  return <CataloguePanel rows={documents.data.documents} canWrite={canWrite} />;
}

async function Gabarits({ canWrite }: { canWrite: boolean }) {
  const templates = await staffGet<Templates>("/v1/admin/references/templates");
  if (!templates.ok) {
    return <LoadError message={templates.message} />;
  }
  return <TemplatePanel rows={templates.data.templates} canWrite={canWrite} />;
}

async function Plancher({ canWrite }: { canWrite: boolean }) {
  const floors = await staffGet<Floors>("/v1/admin/references/floors");
  if (!floors.ok) {
    return <LoadError message={floors.message} />;
  }
  return canWrite ? <FloorEditor floors={floors.data} /> : <FloorCards floors={floors.data} />;
}
