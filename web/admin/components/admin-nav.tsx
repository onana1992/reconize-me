"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { NavIcon } from "./nav-icon";

const ITEMS = [
  { href: "/", label: "Accueil", icon: "home" as const, match: (path: string) => path === "/" },
  { href: "/organisations", label: "Organisations", icon: "building" as const, match: (path: string) => path.startsWith("/organisations") },
  { href: "/dossiers", label: "Dossiers", icon: "folder" as const, match: (path: string) => path.startsWith("/dossiers") },
  { href: "/integrations", label: "Intégrations", icon: "key" as const, match: (path: string) => path.startsWith("/integrations") },
  { href: "/webhooks", label: "Webhooks", icon: "webhook" as const, match: (path: string) => path.startsWith("/webhooks") },
  { href: "/facturation", label: "Facturation", icon: "billing" as const, match: (path: string) => path.startsWith("/facturation") },
  { href: "/referentiels", label: "Référentiels", icon: "book" as const, match: (path: string) => path.startsWith("/referentiels") },
  { href: "/journal", label: "Journal", icon: "journal" as const, match: (path: string) => path.startsWith("/journal") },
  { href: "/equipe", label: "Équipe", icon: "team" as const, match: (path: string) => path.startsWith("/equipe") },
];

export function AdminNav() {
  const path = usePathname();

  return (
    <nav className="rm-shell-nav" aria-label="Navigation">
      <div className="rm-shell-group">
        {ITEMS.map((item) => (
          <Link
            key={item.href}
            href={item.href}
            className="rm-shell-item"
            aria-current={item.match(path) ? "page" : undefined}
          >
            <span className="rm-shell-ico">
              <NavIcon name={item.icon} />
            </span>
            <span className="rm-shell-label">{item.label}</span>
          </Link>
        ))}
      </div>
    </nav>
  );
}

export function AdminCrumb() {
  const path = usePathname();
  const current = ITEMS.find((item) => item.match(path));
  return <p className="rm-shell-crumb">{current?.label ?? "Accueil"}</p>;
}
