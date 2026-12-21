"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { CopyButton } from "../../../../../components/copy-button";
import { useT } from "../../../../../i18n/client";
import type { ApiResult, Verification } from "../../../../../lib/api";
import { downloadDossierArchive } from "../../../../../lib/download-dossiers";
import { DeleteDossierButton } from "../../delete-dossier-button";
import { cancelVerificationAction, reviewVerificationAction } from "../actions";

export function VerificationActions({
  id,
  hostedUrl,
  canWrite,
  canCancel,
  canReview,
}: {
  id: string;
  hostedUrl?: string | null;
  canWrite: boolean;
  canCancel: boolean;
  canReview: boolean;
}) {
  const t = useT();
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function run(action: () => Promise<ApiResult<Verification>>) {
    setPending(true);
    setError(null);
    try {
      const result = await action();
      if (!result.ok) {
        setError(result.message);
        return;
      }
      router.refresh();
    } finally {
      setPending(false);
    }
  }

  async function exportOne() {
    setPending(true);
    setError(null);
    try {
      const result = await downloadDossierArchive({ ids: [id] });
      if (!result.ok) {
        setError(result.message || t("console.verifications.exportError"));
        return;
      }
      if (result.absent > 0) {
        setError(t("console.verifications.exportAbsent"));
      }
    } finally {
      setPending(false);
    }
  }

  return (
    <div className="rm-idv-toolbar">
      <div className="rm-actions">
        <button type="button" data-variant="secondary" disabled={pending} onClick={() => void exportOne()}>
          {pending ? t("console.verifications.exportPending") : t("console.verifications.exportOne")}
        </button>
        {hostedUrl ? (
          <>
            <a className="rm-button" data-variant="secondary" href={hostedUrl}>
              {t("console.verifications.openLink")}
            </a>
            <CopyButton value={hostedUrl} label={t("console.verifications.copyLink")} />
          </>
        ) : null}
        {canWrite && canCancel ? (
          <button type="button" data-variant="secondary" disabled={pending} onClick={() => run(() => cancelVerificationAction(id))}>
            {t("console.verifications.cancel")}
          </button>
        ) : null}
        {canWrite ? <DeleteDossierButton id={id} kind="verification" redirectTo="/identity" /> : null}
        {canWrite && canReview ? (
          <>
            <button type="button" disabled={pending} onClick={() => run(() => reviewVerificationAction(id, "approved"))}>
              {t("console.verifications.reviewApprove")}
            </button>
            <button
              type="button"
              data-variant="secondary"
              disabled={pending}
              onClick={() => run(() => reviewVerificationAction(id, "declined"))}
            >
              {t("console.verifications.reviewDecline")}
            </button>
          </>
        ) : null}
      </div>
      {error ? (
        <p role="alert" className="rm-alert">
          {error}
        </p>
      ) : null}
    </div>
  );
}
