import Link from "next/link";
import { PagedTable } from "../../../components/paged-table";
import { LoadError } from "../../../components/data-table";
import { money, staffGet, text, when } from "../../../lib/staff";

export const dynamic = "force-dynamic";

type Organization = {
  id: string;
  name: string;
  slug: string;
  status: string;
  created_at: string;
  balance_minor: number;
  integration_count: number;
};

function statusLabel(status: string): string {
  if (status === "active") {
    return "Actif";
  }
  if (status === "suspended") {
    return "Suspendu";
  }
  return status;
}

export default async function OrganizationsPage() {
  const result = await staffGet<{ organizations: Organization[] }>("/v1/admin/organizations?limit=100");
  return (
    <div className="rm-page">
      <main className="rm-idv">
        <header className="rm-page-head">
          <div>
            <h1>Organisations</h1>
            <p className="rm-lead">Liste des organisations clientes.</p>
          </div>
        </header>
        {!result.ok ? (
          <LoadError message={result.message} />
        ) : (
          <PagedTable
            columns={["Nom", "Slug", "Statut", "Solde", "Intégrations", "Créée le"]}
            rows={result.data.organizations.map((org) => {
              const status = statusLabel(org.status);
              const balance = money(org.balance_minor);
              const integrations = text(org.integration_count);
              const created = when(org.created_at);
              return {
                key: org.id,
                text: [org.name, org.slug, status, balance, integrations, created],
                cells: [text(org.name), text(org.slug), status, balance, integrations, created],
                action: (
                  <Link href={`/organisations/${org.id}`} className="rm-button" data-variant="secondary">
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
