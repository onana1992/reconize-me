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
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>Intégrations</h1>
            <p className="rm-lead">Chaque entreprise et le nombre d’intégrations.</p>
          </div>
        </header>
        {!result.ok ? (
          <LoadError message={result.message} />
        ) : (
          <PagedTable
            columns={["Entreprise", "Intégrations"]}
            rows={organizations.map((org) => ({
              key: org.id,
              text: [org.name, String(org.integration_count)],
              cells: [
                text(org.name),
                <Link key={org.id} href={`/integrations/${org.id}`}>
                  {text(org.integration_count)}
                </Link>,
              ],
            }))}
          />
        )}
      </main>
    </div>
  );
}
