import { PagedTable } from "../../../components/paged-table";
import { LoadError } from "../../../components/data-table";
import { money, staffGet, text } from "../../../lib/staff";

export const dynamic = "force-dynamic";

type Billing = {
  currency: string;
  identity_amount_minor: number;
  packs: number[];
  organizations: { id: string; name: string; balance_minor: number }[];
  consumption: { product: string | null; count: number; amount_minor: number }[];
};

const TABS = [
  { id: "soldes", label: "Soldes" },
  { id: "consommation", label: "Consommation" },
] as const;

type TabId = (typeof TABS)[number]["id"];

const PRODUCTS: Record<string, string> = {
  identity: "Identité",
  authentication: "Authentification",
  aml: "AML",
};

function productLabel(product: string | null): string {
  if (!product) {
    return "—";
  }
  return PRODUCTS[product] ?? product;
}

export default async function BillingPage({
  searchParams,
}: {
  searchParams: Promise<{ onglet?: string }>;
}) {
  const requested = (await searchParams).onglet;
  const tab: TabId = requested === "consommation" ? "consommation" : "soldes";
  const result = await staffGet<Billing>("/v1/admin/billing");
  if (!result.ok) {
    return (
      <div className="rm-page">
        <LoadError message={result.message} />
      </div>
    );
  }
  const billing = result.data;
  return (
    <div className="rm-page">
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>Facturation</h1>
            <p className="rm-lead">
              Prix identité {money(billing.identity_amount_minor)}. Packs {billing.packs.map((pack) => money(pack)).join(", ")}.
              Lecture seule.
            </p>
          </div>
        </header>
        <div className="rm-ref-tabs" role="tablist" aria-label="Facturation">
          {TABS.map((item) => (
            <a
              key={item.id}
              href={item.id === "soldes" ? "/facturation" : `/facturation?onglet=${item.id}`}
              role="tab"
              aria-selected={tab === item.id}
              aria-controls={`billing-${item.id}`}
            >
              {item.label}
            </a>
          ))}
        </div>
        <div role="tabpanel" id={`billing-${tab}`}>
          {tab === "soldes" ? (
            <PagedTable
              columns={["Organisation", "Solde"]}
              rows={billing.organizations.map((org) => ({
                key: org.id,
                cells: [text(org.name), money(org.balance_minor)],
              }))}
            />
          ) : (
            <PagedTable
              columns={["Produit", "Débits", "Montant"]}
              rows={billing.consumption.map((row) => ({
                key: row.product ?? "none",
                cells: [productLabel(row.product), text(row.count), money(row.amount_minor)],
              }))}
            />
          )}
        </div>
      </main>
    </div>
  );
}
