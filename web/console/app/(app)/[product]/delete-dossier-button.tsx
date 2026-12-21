"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { useT } from "../../../i18n/client";
import { deleteDossierAction } from "./delete-dossier";

export function DeleteDossierButton({
  id,
  kind,
  redirectTo,
}: {
  id: string;
  kind: "verification" | "authentication" | "screening";
  redirectTo: string;
}) {
  const t = useT();
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function remove() {
    if (!window.confirm(t("console.verifications.deleteConfirm"))) {
      return;
    }
    setPending(true);
    setError(null);
    try {
      const result = await deleteDossierAction(kind, id);
      if (!result.ok) {
        setError(result.message || t("console.verifications.deleteError"));
        return;
      }
      router.push(redirectTo);
      router.refresh();
    } finally {
      setPending(false);
    }
  }

  return (
    <>
      <button type="button" data-variant="danger" disabled={pending} onClick={() => void remove()}>
        {pending ? t("console.verifications.deletePending") : t("console.verifications.delete")}
      </button>
      {error ? (
        <p role="alert" className="rm-alert">
          {error}
        </p>
      ) : null}
    </>
  );
}
