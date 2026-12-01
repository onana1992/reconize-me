import { DataTable, LoadError } from "../../../components/data-table";
import { staffGet, text, when } from "../../../lib/staff";
import { RetryWebhook } from "./retry-webhook";

export const dynamic = "force-dynamic";

type Delivery = {
  id: string;
  organization_name: string | null;
  organization_status: string | null;
  event_type: string;
  attempt: number;
  status: string;
  last_error_code: string | null;
  created_at: string;
};

export default async function WebhooksPage({
  searchParams,
}: {
  searchParams: Promise<{ status?: string }>;
}) {
  const status = (await searchParams).status === "delivered" ? "delivered" : "failed";
  const result = await staffGet<{ webhooks: Delivery[] }>(`/v1/admin/webhooks?status=${status}&limit=50`);
  return (
    <div className="rm-page">
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>Webhooks</h1>
            <p className="rm-lead">Une livraison en échec d’une organisation active peut être relancée, avec un motif.</p>
          </div>
        </header>
        <p>
          <a href="/webhooks">Échecs</a> · <a href="/webhooks?status=delivered">Livrées</a>
        </p>
        {!result.ok ? (
          <LoadError message={result.message} />
        ) : (
          <DataTable
            columns={["Organisation", "Événement", "Tentatives", "Statut", "Erreur", "Date", "Action"]}
            rows={result.data.webhooks.map((row) => [
              text(row.organization_name),
              text(row.event_type),
              text(row.attempt),
              text(row.status),
              text(row.last_error_code),
              when(row.created_at),
              row.status === "failed" && row.organization_status === "active" ? <RetryWebhook id={row.id} /> : null,
            ])}
          />
        )}
      </main>
    </div>
  );
}
