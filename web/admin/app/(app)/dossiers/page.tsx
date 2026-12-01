import Link from "next/link";
import { DataTable, LoadError } from "../../../components/data-table";
import { staffGet, text, when } from "../../../lib/staff";

export const dynamic = "force-dynamic";

type Row = {
  id: string;
  organization_name: string | null;
  status: string;
  external_id: string | null;
  created_at: string;
  decision?: string | null;
  outcome?: string | null;
};

export default async function DossiersPage({
  searchParams,
}: {
  searchParams: Promise<{ organization_id?: string; status?: string }>;
}) {
  const filters = await searchParams;
  const query = new URLSearchParams({ limit: "30" });
  if (filters.organization_id) query.set("organization_id", filters.organization_id);
  if (filters.status) query.set("status", filters.status);
  const suffix = `?${query}`;
  const enrollmentQuery = new URLSearchParams({ limit: "30" });
  if (filters.organization_id) enrollmentQuery.set("organization_id", filters.organization_id);
  const [identity, auth, aml, enrollment] = await Promise.all([
    staffGet<{ verifications: Row[] }>(`/v1/admin/verifications${suffix}`),
    staffGet<{ authentications: Row[] }>(`/v1/admin/authentications${suffix}`),
    staffGet<{ screenings: Row[] }>(`/v1/admin/screenings${suffix}`),
    staffGet<{ enrollments: Row[] }>(`/v1/admin/enrollments?${enrollmentQuery}`),
  ]);

  return (
    <div className="rm-page">
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>Dossiers</h1>
            <p className="rm-lead">Statut seulement. Les extraits s’ouvrent sur la fiche, avec un motif.</p>
          </div>
        </header>
        <form className="rm-form" action="/dossiers" method="get">
          <label>
            <span>Organisation</span>
            <input name="organization_id" defaultValue={filters.organization_id ?? ""} />
          </label>
          <label>
            <span>Statut</span>
            <input name="status" defaultValue={filters.status ?? ""} />
          </label>
          <button type="submit">Filtrer</button>
        </form>
        <h2>Identité</h2>
        {identity.ok ? (
          <DataTable
            columns={["Organisation", "Statut", "Décision", "Référence", "Date"]}
            rows={identity.data.verifications.map((row) => [
              <Link key={row.id} href={`/dossiers/identite/${row.id}`}>
                {text(row.organization_name)}
              </Link>,
              text(row.status),
              text(row.decision),
              text(row.external_id),
              when(row.created_at),
            ])}
          />
        ) : (
          <LoadError message={identity.message} />
        )}
        <h2>Authentification</h2>
        {auth.ok ? (
          <DataTable
            columns={["Organisation", "Statut", "Référence", "Date"]}
            rows={auth.data.authentications.map((row) => [
              <Link key={row.id} href={`/dossiers/authentification/${row.id}`}>
                {text(row.organization_name)}
              </Link>,
              text(row.status),
              text(row.external_id),
              when(row.created_at),
            ])}
          />
        ) : (
          <LoadError message={auth.message} />
        )}
        <h2>AML</h2>
        {aml.ok ? (
          <DataTable
            columns={["Organisation", "Statut", "Issue", "Date"]}
            rows={aml.data.screenings.map((row) => [
              <Link key={row.id} href={`/dossiers/aml/${row.id}`}>
                {text(row.organization_name)}
              </Link>,
              text(row.status),
              text(row.outcome),
              when(row.created_at),
            ])}
          />
        ) : (
          <LoadError message={aml.message} />
        )}
        <h2>Enrôlements</h2>
        {enrollment.ok ? (
          <DataTable
            columns={["Organisation", "Statut", "Référence", "Date"]}
            rows={enrollment.data.enrollments.map((row) => [
              <Link key={row.id} href={`/dossiers/enrolement/${row.id}`}>
                {text(row.organization_name)}
              </Link>,
              text(row.status),
              text(row.external_id),
              when(row.created_at),
            ])}
          />
        ) : (
          <LoadError message={enrollment.message} />
        )}
      </main>
    </div>
  );
}
