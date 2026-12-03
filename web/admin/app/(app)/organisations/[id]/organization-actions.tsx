"use client";

import { useEffect, useRef, useState, type FormEvent, type ReactNode, type RefObject } from "react";
import { createPortal } from "react-dom";
import { useRouter } from "next/navigation";
import { adjustOrganization, reactivateOrganization, suspendOrganization } from "./actions";

export function OrganizationActions({ id, status }: { id: string; status: string }) {
  const suspended = status === "suspended";
  const statusDrawer = useDrawer();
  const creditDrawer = useDrawer();

  return (
    <>
      <button type="button" data-variant="secondary" onClick={creditDrawer.open}>
        Avoir
      </button>
      <button type="button" data-variant={suspended ? undefined : "danger"} onClick={statusDrawer.open}>
        {suspended ? "Réactiver" : "Suspendre"}
      </button>
      {statusDrawer.mounted ? (
        <ActionDrawer
          dialogRef={statusDrawer.dialogRef}
          titleId="org-status-title"
          title={suspended ? "Réactiver" : "Suspendre"}
          onClose={statusDrawer.close}
        >
          <ReasonFields
            key={statusDrawer.generation}
            submitLabel={suspended ? "Réactiver" : "Suspendre"}
            danger={!suspended}
            submit={(reason) => (suspended ? reactivateOrganization(id, reason) : suspendOrganization(id, reason))}
            onDone={statusDrawer.close}
          />
        </ActionDrawer>
      ) : null}
      {creditDrawer.mounted ? (
        <ActionDrawer dialogRef={creditDrawer.dialogRef} titleId="org-credit-title" title="Avoir" onClose={creditDrawer.close}>
          <CreditFields key={creditDrawer.generation} id={id} onDone={creditDrawer.close} />
        </ActionDrawer>
      ) : null}
    </>
  );
}

function ReasonFields({
  submitLabel,
  danger,
  submit,
  onDone,
}: {
  submitLabel: string;
  danger: boolean;
  submit: (reason: string) => Promise<{ ok: true } | { ok: false; message: string }>;
  onDone: () => void;
}) {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function send(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const reason = String(new FormData(event.currentTarget).get("reason") ?? "");
    setPending(true);
    setError(null);
    const result = await submit(reason);
    setPending(false);
    if (!result.ok) {
      setError(result.message);
      return;
    }
    router.refresh();
    onDone();
  }

  return (
    <form onSubmit={send} className="rm-form rm-schema-form">
      {error ? (
        <p role="alert" className="rm-alert">
          {error}
        </p>
      ) : null}
      <label>
        Motif
        <textarea name="reason" required maxLength={500} rows={3} />
      </label>
      <div className="rm-set-actions">
        <button type="submit" data-variant={danger ? "danger" : undefined} disabled={pending}>
          {pending ? "Enregistrement…" : submitLabel}
        </button>
      </div>
    </form>
  );
}

function CreditFields({ id, onDone }: { id: string; onDone: () => void }) {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function send(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const direction = String(form.get("direction") ?? "credit");
    const amount = Number(form.get("amount_minor"));
    const reason = String(form.get("reason") ?? "");
    setPending(true);
    setError(null);
    const result = await adjustOrganization(id, direction, amount, reason);
    setPending(false);
    if (!result.ok) {
      setError(result.message);
      return;
    }
    router.refresh();
    onDone();
  }

  return (
    <form onSubmit={send} className="rm-form rm-schema-form">
      {error ? (
        <p role="alert" className="rm-alert">
          {error}
        </p>
      ) : null}
      <label>
        Sens
        <select name="direction" defaultValue="credit">
          <option value="credit">Crédit</option>
          <option value="debit">Débit</option>
        </select>
      </label>
      <label>
        Montant (cents)
        <input name="amount_minor" type="number" min={1} required />
      </label>
      <label>
        Motif
        <textarea name="reason" required maxLength={500} rows={3} />
      </label>
      <div className="rm-set-actions">
        <button type="submit" disabled={pending}>
          {pending ? "Enregistrement…" : "Passer l’écriture"}
        </button>
      </div>
    </form>
  );
}

function useDrawer() {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const [mounted, setMounted] = useState(false);
  const [generation, setGeneration] = useState(0);

  useEffect(() => {
    setMounted(true);
  }, []);

  function open() {
    setGeneration((value) => value + 1);
    window.requestAnimationFrame(() => {
      const dialog = dialogRef.current;
      if (dialog && !dialog.open) {
        dialog.showModal();
      }
    });
  }

  function close() {
    dialogRef.current?.close();
  }

  return { dialogRef, mounted, generation, open, close };
}

function ActionDrawer({
  dialogRef,
  titleId,
  title,
  onClose,
  children,
}: {
  dialogRef: RefObject<HTMLDialogElement | null>;
  titleId: string;
  title: string;
  onClose: () => void;
  children: ReactNode;
}) {
  return createPortal(
    <dialog
      ref={dialogRef}
      className="rm-drawer"
      aria-labelledby={titleId}
      onPointerDown={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
    >
      <div className="rm-drawer-head">
        <div>
          <p className="rm-drawer-kicker">Organisation</p>
          <h2 id={titleId}>{title}</h2>
        </div>
        <button type="button" className="rm-dialog-close" aria-label="Fermer" onClick={onClose}>
          <svg width="14" height="14" viewBox="0 0 14 14" aria-hidden="true">
            <path d="M3 3l8 8M11 3l-8 8" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
          </svg>
        </button>
      </div>
      <div className="rm-drawer-body">{children}</div>
    </dialog>,
    document.body,
  );
}
