"use client";

import { useEffect, useRef, useState, type FormEvent, type PointerEvent, type ReactNode, type RefObject } from "react";
import { createPortal } from "react-dom";
import { useRouter } from "next/navigation";
import { deleteTemplate, publishTemplate } from "./actions";
import { PagedTable } from "../../../components/paged-table";

export type DocumentRow = {
  id: string;
  code: string;
  country: string;
  document_type: string;
  side: string;
  mrz_format: string;
  version: string | null;
  enabled: boolean;
};

export type TemplateRow = {
  id: string | null;
  document_id: string;
  version: string;
  checksum_present: boolean;
  shipped: boolean;
  status: string;
  verdict: string | null;
};

export function CataloguePanel({ rows }: { rows: DocumentRow[] }) {
  const router = useRouter();
  return (
    <PagedTable
      columns={["Code", "Pays", "Type", "Côté", "MRZ", "Version", "Actif"]}
      rows={rows.map((row) => ({
        key: row.id,
        cells: [
          row.code,
          row.country,
          row.document_type,
          row.side,
          row.mrz_format,
          row.version ?? "—",
          row.enabled ? "oui" : "non",
        ],
        action: (
          <button type="button" data-variant="secondary" onClick={() => router.push(`/referentiels/documents/${row.id}`)}>
            Ouvrir
          </button>
        ),
      }))}
    />
  );
}

export function TemplatePanel({
  rows,
  documents,
  canWrite,
}: {
  rows: TemplateRow[];
  documents: DocumentRow[];
  canWrite: boolean;
}) {
  const router = useRouter();
  const drawer = useDrawer();
  const [current, setCurrent] = useState<TemplateRow | null>(null);

  function open(row: TemplateRow | null) {
    setCurrent(row);
    drawer.open();
  }

  return (
    <>
      {canWrite ? (
        <div className="rm-ref-toolbar">
          <button type="button" onClick={() => open(null)}>
            Nouveau gabarit
          </button>
        </div>
      ) : null}
      <PagedTable
        columns={["Identifiant", "Version", "État", "Somme"]}
        rows={rows.map((row) => ({
          key: row.id ?? row.document_id,
          cells: [
            row.document_id,
            row.version,
            row.status === "active" ? "actif" : "brouillon",
            row.checksum_present ? "présente" : "absente",
          ],
          action: row.id ? (
            <button type="button" data-variant="secondary" onClick={() => router.push(`/referentiels/gabarits/${row.id}`)}>
              Ouvrir
            </button>
          ) : undefined,
        }))}
      />
      {drawer.mounted ? (
        <SideDrawer
          dialogRef={drawer.dialogRef}
          titleId="template-drawer-title"
          kicker="Gabarits"
          title={current ? "Remplacer le gabarit" : "Nouveau gabarit"}
          lead="Une définition du catalogue, sa photo et son COCO. Le gabarit devient actif seulement s'il se compare à lui-même."
          onClose={drawer.close}
        >
          <TemplateFields
            key={drawer.generation}
            current={current}
            documents={documents}
            onDone={drawer.close}
          />
        </SideDrawer>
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

function SideDrawer({
  dialogRef,
  titleId,
  kicker,
  title,
  lead,
  wide,
  onClose,
  children,
}: {
  dialogRef: RefObject<HTMLDialogElement | null>;
  titleId: string;
  kicker: string;
  title: string;
  lead?: string;
  wide?: boolean;
  onClose: () => void;
  children: ReactNode;
}) {
  return createPortal(
    <dialog
      ref={dialogRef}
      className={wide ? "rm-drawer rm-drawer-wide" : "rm-drawer"}
      aria-labelledby={titleId}
      onPointerDown={(event) => onBackdrop(event, onClose)}
    >
      <div className="rm-drawer-head">
        <div>
          <p className="rm-drawer-kicker">{kicker}</p>
          <h2 id={titleId}>{title}</h2>
          {lead ? <p className="rm-lead">{lead}</p> : null}
        </div>
        <button type="button" className="rm-dialog-close" aria-label="Fermer" onClick={onClose}>
          <CloseIcon />
        </button>
      </div>
      {children}
    </dialog>,
    document.body,
  );
}

function TemplateFields({
  current,
  documents,
  onDone,
}: {
  current: TemplateRow | null;
  documents: DocumentRow[];
  onDone: () => void;
}) {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);
  const editing = current != null;
  const choices = documents.filter((row) => row.version);
  const selected = choices.find(
    (row) => `${row.code}:${row.version}:${row.side}` === current?.document_id,
  )?.id;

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
      setError(
        `Brouillon conservé. La comparaison à lui-même donne « ${result.verdict ?? "a_verifier"} ».`,
      );
      router.refresh();
      return;
    }
    onDone();
    router.refresh();
  }

  async function remove(event: FormEvent<HTMLFormElement>) {
    if (!current?.id) return;
    const reason = String(new FormData(event.currentTarget).get("reason") ?? "");
    setPending(true);
    setError(null);
    const result = await deleteTemplate(current.id, reason);
    setPending(false);
    if (!result.ok) {
      setError(result.message);
      return;
    }
    onDone();
    router.refresh();
  }

  return (
    <DrawerForm
      pending={pending}
      error={error}
      submitLabel="Publier"
      onSubmit={submit}
      onDelete={editing ? remove : undefined}
    >
      <label>
        Définition
        <select name="definition_id" required defaultValue={selected ?? ""}>
          <option value="" disabled>
            Choisir dans le catalogue
          </option>
          {choices.map((row) => (
            <option key={row.id} value={row.id}>
              {row.code} · {row.version} · {row.side}
            </option>
          ))}
        </select>
      </label>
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
    </DrawerForm>
  );
}

function DrawerForm({
  pending,
  error,
  submitLabel,
  onSubmit,
  onDelete,
  children,
}: {
  pending: boolean;
  error: string | null;
  submitLabel: string;
  onSubmit: (event: FormEvent<HTMLFormElement>) => void;
  onDelete?: (event: FormEvent<HTMLFormElement>) => void;
  children: ReactNode;
}) {
  return (
    <form onSubmit={onSubmit} className="rm-form rm-drawer-form">
      <div className="rm-drawer-body">
        {error ? (
          <p role="alert" className="rm-alert">
            {error}
          </p>
        ) : null}
        {children}
      </div>
      <div className="rm-drawer-foot">
        {onDelete ? (
          <button
            type="button"
            data-variant="secondary"
            disabled={pending}
            onClick={(event) => {
              const form = event.currentTarget.form;
              if (!form?.reportValidity()) return;
              onDelete({ preventDefault() {}, currentTarget: form } as FormEvent<HTMLFormElement>);
            }}
          >
            Retirer
          </button>
        ) : null}
        <button type="submit" disabled={pending}>
          {pending ? "Enregistrement…" : submitLabel}
        </button>
      </div>
    </form>
  );
}

function onBackdrop(event: PointerEvent<HTMLDialogElement>, close: () => void) {
  if (event.target !== event.currentTarget) return;
  if (event.clientX === 0 && event.clientY === 0) return;
  const rect = event.currentTarget.getBoundingClientRect();
  const inside =
    event.clientX >= rect.left &&
    event.clientX <= rect.right &&
    event.clientY >= rect.top &&
    event.clientY <= rect.bottom;
  if (!inside) close();
}

function CloseIcon() {
  return (
    <svg width="14" height="14" viewBox="0 0 14 14" aria-hidden="true">
      <path d="M3 3l8 8M11 3l-8 8" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
    </svg>
  );
}
