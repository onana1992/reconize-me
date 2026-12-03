"use client";

import { useEffect, useRef, useState, type FormEvent, type ReactNode, type RefObject } from "react";
import { createPortal } from "react-dom";
import { useRouter } from "next/navigation";
import { deleteTemplate, publishTemplate } from "../../actions";

export function TemplateActions({
  templateId,
  definitionId,
}: {
  templateId: string;
  definitionId: string | null;
}) {
  const replace = useDrawer();
  const remove = useDrawer();

  return (
    <>
      <div className="rm-page-head-actions">
        {definitionId ? (
          <button type="button" onClick={replace.open}>
            Modifier
          </button>
        ) : null}
        <button type="button" data-variant="danger" onClick={remove.open}>
          Supprimer
        </button>
      </div>
      {replace.mounted && definitionId ? (
        <ActionDrawer dialogRef={replace.dialogRef} titleId="template-edit-title" title="Modifier" onClose={replace.close}>
          <ReplaceTemplate key={replace.generation} definitionId={definitionId} onDone={replace.close} />
        </ActionDrawer>
      ) : null}
      {remove.mounted ? (
        <ActionDrawer dialogRef={remove.dialogRef} titleId="template-delete-title" title="Supprimer" onClose={remove.close}>
          <DeleteTemplate key={remove.generation} templateId={templateId} onDone={remove.close} />
        </ActionDrawer>
      ) : null}
    </>
  );
}

function ReplaceTemplate({ definitionId, onDone }: { definitionId: string; onDone?: () => void }) {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const photo = form.get("photo");
    const coco = form.get("coco");
    if (!(photo instanceof File) || photo.size === 0 || !(coco instanceof File) || coco.size === 0) {
      setError("La photo et le fichier COCO sont requis.");
      return;
    }
    setPending(true);
    setError(null);
    const result = await publishTemplate(form);
    setPending(false);
    if (!result.ok) {
      setError(result.message);
      return;
    }
    if (result.status !== "active") {
      setError(`Brouillon conservé. La comparaison à lui-même donne « ${result.verdict ?? "a_verifier"} ».`);
      router.refresh();
      return;
    }
    router.refresh();
    onDone?.();
  }

  return (
    <form onSubmit={submit} className="rm-form rm-schema-form">
      {error ? (
        <p role="alert" className="rm-alert">
          {error}
        </p>
      ) : null}
      <input type="hidden" name="definition_id" value={definitionId} />
      <label>
        Photo du spécimen
        <input name="photo" type="file" accept="image/jpeg,image/png" />
      </label>
      <label>
        Annotations COCO
        <input name="coco" type="file" accept="application/json,.json" />
      </label>
      <label>
        Motif
        <textarea name="reason" required maxLength={500} rows={3} />
      </label>
      <div className="rm-set-actions">
        <button type="submit" disabled={pending}>
          {pending ? "Enregistrement…" : "Publier"}
        </button>
      </div>
    </form>
  );
}

function DeleteTemplate({ templateId, onDone }: { templateId: string; onDone?: () => void }) {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const reason = String(new FormData(event.currentTarget).get("reason") ?? "");
    setPending(true);
    setError(null);
    const result = await deleteTemplate(templateId, reason);
    setPending(false);
    if (!result.ok) {
      setError(result.message);
      return;
    }
    router.push("/referentiels?onglet=gabarits");
    router.refresh();
    onDone?.();
  }

  return (
    <form onSubmit={submit} className="rm-form rm-schema-form">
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
          {pending ? "Retrait…" : "Retirer le gabarit"}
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
          <p className="rm-drawer-kicker">Gabarits</p>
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
