import type { Metadata } from "next";
import type { ReactNode } from "react";
import "@/brand/tokens.css";
import "@/brand/base.css";
import "@/brand/density.css";
import "@/brand/console.css";
import "./globals.css";

export const metadata: Metadata = {
  title: "Recogniz-Me Administration",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="fr">
      <body suppressHydrationWarning>{children}</body>
    </html>
  );
}
