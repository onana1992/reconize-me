import type { ReactNode } from "react";
import { Shell } from "../../components/shell";
import { getMe } from "../../lib/session";

export default async function AppLayout({ children }: { children: ReactNode }) {
  const me = await getMe();
  return (
    <Shell email={me.email} role={me.role}>
      {children}
    </Shell>
  );
}
