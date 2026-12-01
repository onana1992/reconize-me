import Link from "next/link";
import { DataTable, LoadError } from "../../../../components/data-table";
import { canOpenExtracts } from "../../../../lib/role";
import { getMe } from "../../../../lib/session";
import { money, staffGet, text, when } from "../../../../lib/staff";
import { OrganizationActions } from "./organization-actions";

export const dynamic = "force-dynamic";

type Detail = {
  name: string;
  slug: string;
  status: string;
  created_at: string;
  balance_minor: number;
  currency: string;
  members: { email: string; role: string; status: string }[];
  integrations: { product: string; mode: string; name: string; prefix: string | null; revoked: boolean }[];
  counts: { verifications: number; authentications: number; screenings: number };
  ledger: { entry_type: string; amount_minor: number; balance_after_minor: number; product: string | null; reason: string | null; created_at: string }[];
};

export default async function OrganizationPage({ params }: { params: Promise<{ id: string }> }) {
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
  return (
    <div className="rm-page">
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>{org.name}</h1>
            <p className="rm-lead">
              {org.slug} · {org.status} · solde {money(org.balance_minor)}
            </p>
          </div>
        </header>
        <p>
          Dossiers : {org.counts.verifications} identité, {org.counts.authentications} authentification,{" "}
          {org.counts.screenings} AML.
        </p>
        {me.role === "administrateur" ? <OrganizationActions id={id} status={org.status} /> : null}
        {canOpenExtracts(me.role) ? (
          <p>
            <Link href={`/organisations/${id}/journal`}>Journal client</Link>
          </p>
        ) : null}
        <h2>Membres</h2>
        <DataTable
          columns={["E-mail", "Rôle", "État"]}
          rows={org.members.map((member) => [text(member.email), text(member.role), text(member.status)])}
        />
        <h2>Intégrations</h2>
        <DataTable
          columns={["Produit", "Mode", "Nom", "Préfixe", "Révoquée"]}
          rows={org.integrations.map((item) => [
            text(item.product),
            text(item.mode),
            text(item.name),
            text(item.prefix),
            item.revoked ? "oui" : "non",
          ])}
        />
        <h2>Dix dernières écritures</h2>
        <DataTable
          columns={["Date", "Type", "Montant", "Solde après", "Motif"]}
          rows={org.ledger.map((entry) => [
            when(entry.created_at),
            text(entry.entry_type),
            money(entry.amount_minor),
            money(entry.balance_after_minor),
            text(entry.reason),
          ])}
        />
      </main>
    </div>
  );
}
