import Link from "next/link";
import { PagedTable } from "../../../components/paged-table";
import { LoadError } from "../../../components/data-table";
import { staffGet, text } from "../../../lib/staff";

export const dynamic = "force-dynamic";

type Organization = {
  id: string;
  name: string;
  integration_count: number;
};

export default async function IntegrationsPage() {
  const result = await staffGet<{ organizations: Organization[] }>("/v1/admin/organizations?limit=100");
  const organizations = result.ok
    ? [...result.data.organizations].sort((left, right) => left.name.localeCompare(right.name, "fr"))
    : [];

  return (
    <div className="rm-page">
      <main className="rm-idv">
        <header className="rm-page-head">
          <div>
            <h1>Intégrations</h1>
            <p className="rm-lead">Liste des intégrations.</p>
          </div>
        </header>
        {!result.ok ? (
          <LoadError message={result.message} />
        ) : (
          <PagedTable
            columns={["Organisation", "Intégrations"]}
            unfiltered={[1]}
            rows={organizations.map((org) => {
              const count = text(org.integration_count);
              return {
                key: org.id,
                text: [org.name, count],
                cells: [text(org.name), count],
                action: (
                  <Link href={`/integrations/${org.id}`} className="rm-button" data-variant="secondary">
                    Ouvrir
                  </Link>
                ),
              };
            })}
          />
        )}
      </main>
    </div>
  );
}
