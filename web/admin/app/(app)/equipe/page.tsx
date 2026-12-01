import { staffApi, type StaffTeam } from "../../../lib/api";
import { getMe, sessionCookieHeader } from "../../../lib/session";
import { TeamPanel } from "./team-panel";

export const dynamic = "force-dynamic";

export default async function TeamPage() {
  const me = await getMe();
  const header = await sessionCookieHeader();
  const team = await staffApi<StaffTeam>("/v1/admin/staff", { headers: { Cookie: header } });
  const canManage = me.role === "administrateur";

  return (
    <div className="rm-page">
      <main>
        <header className="rm-page-head">
          <div>
            <p className="rm-eyebrow">Administration</p>
            <h1>Équipe</h1>
            <p className="rm-lead">
              {canManage
                ? "Invitez un compte, changez son rôle ou retirez-le. Le dernier administrateur reste."
                : "Lecture de l’équipe. Seul un administrateur invite et retire."}
            </p>
          </div>
        </header>
        {!team.ok ? (
          <p role="alert" className="rm-alert">
            {team.message || "L’équipe n’a pas pu être chargée."}
          </p>
        ) : (
          <TeamPanel team={team.data} canManage={canManage} currentEmail={me.email} />
        )}
      </main>
    </div>
  );
}
