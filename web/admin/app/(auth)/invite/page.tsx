import { staffApi, type StaffInvitePreview } from "../../../lib/api";
import { roleLabel } from "../../../lib/role";
import { InviteForm } from "./invite-form";

export const dynamic = "force-dynamic";

export default async function InvitePage({
  searchParams,
}: {
  searchParams: Promise<{ token?: string }>;
}) {
  const token = (await searchParams).token ?? "";
  const preview = token
    ? await staffApi<StaffInvitePreview>(`/v1/admin/invites?token=${encodeURIComponent(token)}`)
    : null;

  return (
    <main className="rm-card rm-auth-card">
      <h1>Invitation</h1>
      {!preview?.ok ? (
        <p className="rm-lead" role="alert">
          Ce lien n’est plus valable.
        </p>
      ) : (
        <>
          <p className="rm-lead">
            {preview.data.email} · {roleLabel(preview.data.role)}. Choisissez un mot de passe pour entrer.
          </p>
          <InviteForm token={token} />
        </>
      )}
    </main>
  );
}
