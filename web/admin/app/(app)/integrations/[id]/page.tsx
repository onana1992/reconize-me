import Link from "next/link";
import { PagedTable } from "../../../../components/paged-table";
import { LoadError } from "../../../../components/data-table";
import { getMe } from "../../../../lib/session";
import { staffGet, text, when } from "../../../../lib/staff";
import { RevokeKey } from "../revoke-key";

export const dynamic = "force-dynamic";

type Integration = {
  id: string;
  product: string;
  mode: string;
  name: string;
  prefix: string | null;
  revoked: boolean;
  created_at: string;
};

type Detail = {
  name: string;
  integrations: Integration[];
};

const PRODUCTS: Record<string, string> = {
  identity: "Identité",
  authentication: "Authentification",
  aml: "AML",
};

const MODES: Record<string, string> = {
  live: "Live",
  test: "Test",
};

function label(map: Record<string, string>, value: string | null): string {
  if (!value) {
    return "—";
  }
  return map[value] ?? value;
}

export default async function OrganizationIntegrationsPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const me = await getMe();
  const result = await staffGet<Detail>(`/v1/admin/organizations/${id}`);
  if (!result.ok) {
    return (
      <div className="rm-page">
        <LoadError message={result.message} />
      </div>
    );
  }
  const org = result.data;
  const canRevoke = me.role === "administrateur";

  return (
    <div className="rm-page">
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>{org.name}</h1>
            <p className="rm-lead">Le préfixe seulement. Un administrateur révoque une clé active avec un motif.</p>
          </div>
        </header>
        <p>
          <Link href="/integrations">Retour aux intégrations</Link>
        </p>
        <PagedTable
          columns={["Produit", "Mode", "Nom", "Préfixe", "Révoquée", "Date"]}
          rows={org.integrations.map((row) => ({
            key: row.id,
            cells: [
              label(PRODUCTS, row.product),
              label(MODES, row.mode),
              text(row.name),
              text(row.prefix),
              row.revoked ? "oui" : "non",
              when(row.created_at),
            ],
            action: canRevoke && row.prefix && !row.revoked ? <RevokeKey id={row.id} /> : undefined,
          }))}
        />
      </main>
    </div>
  );
}
