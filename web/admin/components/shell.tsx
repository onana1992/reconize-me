import Link from "next/link";
import type { ReactNode } from "react";
import { Wordmark } from "@/brand";
import { roleLabel } from "../lib/role";
import { AdminCrumb, AdminNav } from "./admin-nav";
import { LogoutButton } from "./logout-button";

export function Shell({
  email,
  role,
  children,
}: {
  email: string;
  role: string;
  children: ReactNode;
}) {
  const label = roleLabel(role);
  const initial = email.trim().charAt(0).toUpperCase() || "A";

  return (
    <div className="rm-shell">
      <aside className="rm-shell-sidebar">
        <Link href="/" className="rm-app-brand rm-shell-brand">
          <Wordmark size={24} />
        </Link>
        <AdminNav />
        <div className="rm-shell-foot">
          <div className="rm-shell-org" title={email}>
            <span className="rm-shell-initial" aria-hidden="true">
              {initial}
            </span>
            <div className="rm-shell-org-meta">
              <span className="rm-shell-org-name">Administration</span>
            </div>
          </div>
          <div className="rm-shell-foot-actions">
            <LogoutButton />
          </div>
        </div>
      </aside>
      <div className="rm-shell-main">
        <header className="rm-shell-topbar">
          <AdminCrumb />
          <div className="rm-shell-profile">
            <span className="rm-shell-initial" aria-hidden="true">
              {initial}
            </span>
            <span className="rm-shell-profile-meta">
              <span className="rm-shell-profile-name">{email}</span>
              <span className="rm-shell-profile-role">{label}</span>
            </span>
          </div>
        </header>
        <div className="rm-shell-body">{children}</div>
      </div>
    </div>
  );
}
