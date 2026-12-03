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
      <main className="rm-idv">
        <p className="rm-back">
          <Link href="/integrations">
            <span className="rm-back-chevron" aria-hidden="true" />
            Intégrations
          </Link>
        </p>
        <header className="rm-page-head">
          <div>
            <h1>{org.name}</h1>
            <p className="rm-lead">Liste des intégrations.</p>
          </div>
        </header>
        <PagedTable
          columns={["Produit", "Mode", "Nom", "Préfixe", "État", "Date"]}
          rows={org.integrations.map((row) => {
            const product = label(PRODUCTS, row.product);
            const mode = label(MODES, row.mode);
            const name = text(row.name);
            const prefix = text(row.prefix);
            const state = row.revoked ? "Révoquée" : "Active";
            const created = when(row.created_at);
            return {
              key: row.id,
              text: [product, mode, name, prefix, state, created],
              cells: [product, mode, name, row.prefix ? <code>{row.prefix}</code> : "—", state, created],
              action: canRevoke && row.prefix && !row.revoked ? <RevokeKey id={row.id} /> : undefined,
            };
          })}
        />
      </main>
    </div>
  );
}
