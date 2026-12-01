import { LoadError } from "../../components/data-table";
import { roleLabel } from "../../lib/role";
import { getMe } from "../../lib/session";
import { money, staffGet, text } from "../../lib/staff";

export const dynamic = "force-dynamic";

type Home = {
  organizations_active: number;
  organizations_suspended: number;
  live_today: { identity: number; authentication: number; aml: number };
  webhooks_failed: number;
  balance_minor: number;
};

export default async function HomePage() {
  const me = await getMe();
  const home = await staffGet<Home>("/v1/admin/home");

  return (
    <div className="rm-page">
      <main className="rm-dash">
        <header className="rm-page-head">
          <div>
            <h1>Accueil</h1>
            <p className="rm-lead">Compteurs de la plateforme. Aucune identité de personne vérifiée.</p>
          </div>
        </header>
        <section className="rm-card rm-stats" aria-label="Compte">
          <article className="rm-stat">
            <p className="rm-eyebrow">E-mail</p>
            <p className="rm-stat-value rm-admin-identity">{me.email}</p>
          </article>
          <article className="rm-stat">
            <p className="rm-eyebrow">Rôle</p>
            <p className="rm-stat-value">{roleLabel(me.role)}</p>
          </article>
        </section>
        {!home.ok ? (
          <LoadError message={home.message} />
        ) : (
          <section className="rm-card rm-stats" aria-label="Plateforme">
            <article className="rm-stat">
              <p className="rm-eyebrow">Organisations actives</p>
              <p className="rm-stat-value">{text(home.data.organizations_active)}</p>
            </article>
            <article className="rm-stat">
              <p className="rm-eyebrow">Organisations suspendues</p>
              <p className="rm-stat-value">{text(home.data.organizations_suspended)}</p>
            </article>
            <article className="rm-stat">
              <p className="rm-eyebrow">Live du jour — identité</p>
              <p className="rm-stat-value">{text(home.data.live_today.identity)}</p>
            </article>
            <article className="rm-stat">
              <p className="rm-eyebrow">Live du jour — authentification</p>
              <p className="rm-stat-value">{text(home.data.live_today.authentication)}</p>
            </article>
            <article className="rm-stat">
              <p className="rm-eyebrow">Live du jour — AML</p>
              <p className="rm-stat-value">{text(home.data.live_today.aml)}</p>
            </article>
            <article className="rm-stat">
              <p className="rm-eyebrow">Webhooks en échec</p>
              <p className="rm-stat-value">{text(home.data.webhooks_failed)}</p>
            </article>
            <article className="rm-stat">
              <p className="rm-eyebrow">Solde agrégé</p>
              <p className="rm-stat-value">{money(home.data.balance_minor)}</p>
            </article>
          </section>
        )}
      </main>
    </div>
  );
}
