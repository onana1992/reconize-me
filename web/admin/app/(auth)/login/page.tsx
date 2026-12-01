import { redirectHomeIfSignedIn, safeNextPath } from "../../../lib/session";
import { LoginForm } from "./login-form";

export default async function LoginPage({
  searchParams,
}: {
  searchParams: Promise<{ next?: string }>;
}) {
  const params = await searchParams;
  const next = safeNextPath(params.next);
  await redirectHomeIfSignedIn(next);

  return (
    <main className="rm-card rm-auth-card">
      <h1>Connexion</h1>
      <p className="rm-lead">Accédez à l’administration de la plateforme.</p>
      <LoginForm next={next} />
    </main>
  );
}
