import Link from "next/link";
import type { ReactNode } from "react";
import { Wordmark } from "@/brand";

export default function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="rm-auth">
      <header className="rm-auth-brand">
        <span className="rm-auth-brand-slot" aria-hidden="true" />
        <Link href="/login" className="rm-app-brand">
          <Wordmark size={24} />
        </Link>
        <span className="rm-auth-brand-slot" aria-hidden="true" />
      </header>
      {children}
    </div>
  );
}
