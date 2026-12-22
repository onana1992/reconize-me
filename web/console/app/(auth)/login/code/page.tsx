import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { getT } from "../../../../i18n";
import { TWO_FACTOR_COOKIE, redirectHomeIfSignedIn, safeNextPath } from "../../../../lib/session";
import { LoginCodeForm } from "./login-code-form";

export default async function LoginCodePage({
  searchParams,
}: {
  searchParams: Promise<{ next?: string }>;
}) {
  const params = await searchParams;
  const next = safeNextPath(params.next);
  await redirectHomeIfSignedIn(next);
  const jar = await cookies();
  if (!jar.get(TWO_FACTOR_COOKIE)?.value) {
    redirect("/login");
  }
  const t = await getT();

  return (
    <main className="rm-card rm-auth-card">
      <h1>{t("login.codeTitle")}</h1>
      <p className="rm-lead">{t("login.codeLead")}</p>
      <LoginCodeForm next={next} />
    </main>
  );
}
