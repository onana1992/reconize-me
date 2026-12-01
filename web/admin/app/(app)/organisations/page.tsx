import Link from "next/link";
import { DataTable, LoadError } from "../../../components/data-table";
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

export default async function OrganizationsPage() {
  const result = await staffGet<{ organizations: Organization[] }>("/v1/admin/organizations?limit=50");
  return (
    <div className="rm-page">
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>Organisations</h1>
            <p className="rm-lead">Nom, statut et solde. La suspension se fait sur la fiche, avec un motif.</p>
          </div>
        </header>
        {!result.ok ? (
          <LoadError message={result.message} />
        ) : (
          <DataTable
            columns={["Nom", "Slug", "Statut", "Solde", "Intégrations", "Créée le"]}
            rows={result.data.organizations.map((org) => [
              <Link key={org.id} href={`/organisations/${org.id}`}>
                {org.name}
              </Link>,
              text(org.slug),
              text(org.status),
              money(org.balance_minor),
              text(org.integration_count),
              when(org.created_at),
            ])}
          />
        )}
      </main>
    </div>
  );
}
