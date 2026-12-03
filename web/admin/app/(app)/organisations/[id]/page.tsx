import Link from "next/link";
import { StatusBadge, type BadgeTone } from "@/brand";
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

const ROLES: Record<string, string> = {
  owner: "Propriétaire",
  admin: "Administrateur",
  member: "Membre",
  readonly: "Lecture seule",
  developer: "Développeur",
};

const MEMBER_STATUS: Record<string, string> = {
  active: "Actif",
  disabled: "Inactif",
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

const LEDGER: Record<string, string> = {
  topup: "Approvisionnement",
  debit: "Débit",
  adjustment: "Ajustement",
};

function named(map: Record<string, string>, value: string | null | undefined): string {
  if (!value) {
    return "—";
  }
  return map[value] ?? value;
}

function statusLabel(status: string): string {
  return status === "suspended" ? "Suspendu" : "Actif";
}

function statusTone(status: string): BadgeTone {
  return status === "suspended" ? "danger" : "success";
}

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
  const canWrite = me.role === "administrateur";
  const canJournal = canOpenExtracts(me.role);

  return (
    <div className="rm-page">
      <main className="rm-dash">
        <p className="rm-back">
          <Link href="/organisations">
            <span className="rm-back-chevron" aria-hidden="true" />
            Organisations
          </Link>
        </p>
        <header className="rm-page-head">
          <div>
            <div className="rm-int-title-row">
              <h1>{org.name}</h1>
              <StatusBadge label={statusLabel(org.status)} tone={statusTone(org.status)} />
            </div>
            <p className="rm-lead">
              {org.slug} · solde {money(org.balance_minor)}
            </p>
          </div>
          {canJournal || canWrite ? (
            <div className="rm-page-head-actions">
              {canJournal ? (
                <Link href={`/organisations/${id}/journal`} className="rm-button" data-variant="secondary">
                  Journal client
                </Link>
              ) : null}
              {canWrite ? <OrganizationActions id={id} status={org.status} /> : null}
            </div>
          ) : null}
        </header>
        <div className="rm-int-settings">
          <section className="rm-int-panel rm-id-card">
            <h2>Fiche</h2>
            <dl className="rm-id-grid">
              <div>
                <dt>Identifiant</dt>
                <dd>
                  <code>{org.slug}</code>
                </dd>
              </div>
              <div>
                <dt>Statut</dt>
                <dd>{statusLabel(org.status)}</dd>
              </div>
              <div>
                <dt>Solde</dt>
                <dd>{money(org.balance_minor)}</dd>
              </div>
              <div>
                <dt>Devise</dt>
                <dd>{text(org.currency)}</dd>
              </div>
              <div>
                <dt>Créée</dt>
                <dd>{when(org.created_at)}</dd>
              </div>
              <div>
                <dt>Identité</dt>
                <dd>{text(org.counts.verifications)}</dd>
              </div>
              <div>
                <dt>Authentification</dt>
                <dd>{text(org.counts.authentications)}</dd>
              </div>
              <div>
                <dt>AML</dt>
                <dd>{text(org.counts.screenings)}</dd>
              </div>
            </dl>
          </section>
          <section className="rm-int-panel rm-set-card">
            <header className="rm-set-head">
              <h2>Membres</h2>
            </header>
            {org.members.length === 0 ? (
              <p className="rm-set-empty">Aucun membre.</p>
            ) : (
              <DataTable
                columns={["E-mail", "Rôle", "État"]}
                rows={org.members.map((member) => [
                  text(member.email),
                  named(ROLES, member.role),
                  named(MEMBER_STATUS, member.status),
                ])}
              />
            )}
          </section>
          <section className="rm-int-panel rm-set-card">
            <header className="rm-set-head">
              <h2>Intégrations</h2>
            </header>
            {org.integrations.length === 0 ? (
              <p className="rm-set-empty">Aucune intégration.</p>
            ) : (
              <DataTable
                columns={["Produit", "Mode", "Nom", "Préfixe", "Révoquée"]}
                rows={org.integrations.map((item) => [
                  named(PRODUCTS, item.product),
                  named(MODES, item.mode),
                  text(item.name),
                  text(item.prefix),
                  item.revoked ? "oui" : "non",
                ])}
              />
            )}
          </section>
          <section className="rm-int-panel rm-set-card">
            <header className="rm-set-head">
              <div>
                <h2>Écritures</h2>
                <p className="rm-lead">Dix dernières.</p>
              </div>
            </header>
            {org.ledger.length === 0 ? (
              <p className="rm-set-empty">Aucune écriture.</p>
            ) : (
              <DataTable
                columns={["Date", "Type", "Montant", "Solde après", "Motif"]}
                rows={org.ledger.map((entry) => [
                  when(entry.created_at),
                  named(LEDGER, entry.entry_type),
                  money(entry.amount_minor),
                  money(entry.balance_after_minor),
                  text(entry.reason),
                ])}
              />
            )}
          </section>
        </div>
      </main>
    </div>
  );
}
