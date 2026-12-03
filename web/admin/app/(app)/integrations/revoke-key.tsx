"use client";

import { useEffect, useRef, useState, type FormEvent, type ReactNode, type RefObject } from "react";
import { createPortal } from "react-dom";
import { useRouter } from "next/navigation";
import { revokeKey } from "./actions";

export function RevokeKey({ id }: { id: string }) {
  const router = useRouter();
  const drawer = useDrawer();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const reason = String(new FormData(event.currentTarget).get("reason") ?? "");
    setPending(true);
    setError(null);
    const result = await revokeKey(id, reason);
    setPending(false);
    if (!result.ok) {
      setError(result.message);
      return;
    }
    router.refresh();
    drawer.close();
  }

  return (
    <>
      <button type="button" data-variant="danger" onClick={drawer.open}>
        Révoquer
      </button>
      {drawer.mounted ? (
        <ActionDrawer dialogRef={drawer.dialogRef} titleId={`revoke-${id}`} title="Révoquer" onClose={drawer.close}>
          <form onSubmit={submit} className="rm-form rm-schema-form" key={drawer.generation}>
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
              <button type="submit" data-variant="danger" disabled={pending}>
                {pending ? "Révocation…" : "Révoquer"}
              </button>
            </div>
          </form>
        </ActionDrawer>
      ) : null}
    </>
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
          <p className="rm-drawer-kicker">Intégrations</p>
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
