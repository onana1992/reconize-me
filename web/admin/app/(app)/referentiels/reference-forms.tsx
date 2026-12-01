"use client";

import { useEffect, useRef, useState, type FormEvent, type PointerEvent, type ReactNode, type RefObject } from "react";
import { createPortal } from "react-dom";
import Link from "next/link";
import { useRouter } from "next/navigation";
import {
  createDocument,
  createTemplate,
  deleteDocument,
  deleteTemplate,
  updateDocument,
  updateFloors,
  updateTemplate,
} from "./actions";
import { FloorCards, type FloorProduct, type Floors } from "./floor-cards";
import { PagedTable } from "../../../components/paged-table";

type Result = { ok: true } | { ok: false; message: string };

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
};

export function CataloguePanel({ rows, canWrite }: { rows: DocumentRow[]; canWrite: boolean }) {
  const drawer = useDrawer();
  const [current, setCurrent] = useState<DocumentRow | null>(null);

  function open(row: DocumentRow | null) {
    setCurrent(row);
    drawer.open();
  }

  return (
    <>
      {canWrite ? (
        <div className="rm-ref-toolbar">
          <button type="button" onClick={() => open(null)}>
            Nouvelle définition
          </button>
        </div>
      ) : null}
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
          action: <Link href={`/referentiels/documents/${row.id}`}>Ouvrir</Link>,
        }))}
      />
      {drawer.mounted ? (
        <SideDrawer
          dialogRef={drawer.dialogRef}
          titleId="document-drawer-title"
          kicker="Catalogue"
          title={current ? current.code : "Nouvelle définition"}
          onClose={drawer.close}
        >
          <DocumentFields key={drawer.generation} current={current} onDone={drawer.close} />
        </SideDrawer>
      ) : null}
    </>
  );
}

export function TemplatePanel({ rows, canWrite }: { rows: TemplateRow[]; canWrite: boolean }) {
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
        columns={["Identifiant", "Version", "Somme"]}
        rows={rows.map((row) => ({
          key: row.id ?? row.document_id,
          cells: [row.document_id, row.version, row.checksum_present ? "présente" : "absente"],
          action: canWrite ? (
            row.shipped || !row.id ? (
              <span>Livré</span>
            ) : (
              <button type="button" data-variant="secondary" onClick={() => open(row)}>
                Modifier
              </button>
            )
          ) : undefined,
        }))}
      />
      {drawer.mounted ? (
        <SideDrawer
          dialogRef={drawer.dialogRef}
          titleId="template-drawer-title"
          kicker="Gabarits"
          title={current ? "Fiche" : "Nouveau gabarit"}
          lead="CODE:VERSION:FACE. Le spécimen reste hors de cet écran."
          onClose={drawer.close}
        >
          <TemplateFields key={drawer.generation} current={current} onDone={drawer.close} />
        </SideDrawer>
      ) : null}
    </>
  );
}

const FLOOR_TITLES: Record<FloorProduct, string> = {
  identity: "Identité",
  authentication: "Authentification",
  aml: "AML",
};

export function FloorEditor({ floors }: { floors: Floors }) {
  const drawer = useDrawer();
  const [product, setProduct] = useState<FloorProduct>("identity");

  function open(next: FloorProduct) {
    setProduct(next);
    drawer.open();
  }

  return (
    <>
      <FloorCards floors={floors} onEdit={open} />
      {drawer.mounted ? (
        <SideDrawer
          dialogRef={drawer.dialogRef}
          titleId="floor-drawer-title"
          kicker="Plancher"
          title={FLOOR_TITLES[product]}
          lead="Les valeurs restent dans les bornes du contrat."
          onClose={drawer.close}
        >
          <FloorFields key={drawer.generation} floors={floors} product={product} onDone={drawer.close} />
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

function DocumentFields({ current, onDone }: { current: DocumentRow | null; onDone: () => void }) {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);
  const editing = current != null;

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const payload = {
      code: String(form.get("code") ?? current?.code ?? ""),
      country: String(form.get("country") ?? ""),
      document_type: String(form.get("document_type") ?? ""),
      side: String(form.get("side") ?? current?.side ?? ""),
      version: String(form.get("version") ?? ""),
      mrz_format: String(form.get("mrz_format") ?? "NONE"),
      enabled: form.get("enabled") === "on",
      reason: String(form.get("reason") ?? ""),
    };
    setPending(true);
    setError(null);
    const result: Result = editing
      ? await updateDocument(current.id, payload)
      : await createDocument({ ...payload, enabled: true });
    setPending(false);
    if (!result.ok) {
      setError(result.message);
      return;
    }
    onDone();
    router.refresh();
  }

  async function remove(event: FormEvent<HTMLFormElement>) {
    if (!current) return;
    const reason = String(new FormData(event.currentTarget).get("reason") ?? "");
    setPending(true);
    setError(null);
    const result = await deleteDocument(current.id, reason);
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
      submitLabel={editing ? "Enregistrer" : "Ajouter"}
      onSubmit={submit}
      onDelete={editing ? remove : undefined}
    >
      {editing ? null : (
        <label>
          Code
          <input name="code" required pattern="[A-Za-z][A-Za-z0-9_]{1,63}" />
        </label>
      )}
      <label>
        Pays
        <input name="country" required defaultValue={current?.country} maxLength={2} />
      </label>
      <label>
        Type
        <input name="document_type" required defaultValue={current?.document_type} />
      </label>
      {editing ? null : (
        <label>
          Côté
          <select name="side" defaultValue="FRONT">
            <option value="FRONT">FRONT</option>
            <option value="BACK">BACK</option>
          </select>
        </label>
      )}
      <label>
        Version
        <input name="version" required defaultValue={current?.version ?? ""} />
      </label>
      <label>
        MRZ
        <select name="mrz_format" defaultValue={current?.mrz_format ?? "NONE"}>
          <option>NONE</option>
          <option>TD1</option>
          <option>TD2</option>
          <option>TD3</option>
        </select>
      </label>
      {editing ? (
        <label className="rm-check">
          <input name="enabled" type="checkbox" defaultChecked={current.enabled} />
          <span>Active</span>
        </label>
      ) : null}
      <label>
        Motif
        <textarea name="reason" required maxLength={500} rows={3} />
      </label>
    </DrawerForm>
  );
}

function TemplateFields({ current, onDone }: { current: TemplateRow | null; onDone: () => void }) {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);
  const editing = current != null;

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const payload = {
      document_id: String(form.get("document_id") ?? ""),
      version: String(form.get("version") ?? ""),
      reason: String(form.get("reason") ?? ""),
    };
    setPending(true);
    setError(null);
    const result: Result = editing && current?.id ? await updateTemplate(current.id, payload) : await createTemplate(payload);
    setPending(false);
    if (!result.ok) {
      setError(result.message);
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
      submitLabel={editing ? "Enregistrer" : "Ajouter"}
      onSubmit={submit}
      onDelete={editing ? remove : undefined}
    >
      <label>
        Identifiant
        <input name="document_id" required defaultValue={current?.document_id} placeholder="CODE:VERSION:FACE" />
      </label>
      <label>
        Version
        <input name="version" required defaultValue={current?.version} />
      </label>
      <label>
        Motif
        <textarea name="reason" required maxLength={500} rows={3} />
      </label>
    </DrawerForm>
  );
}

function FloorFields({
  floors,
  product,
  onDone,
}: {
  floors: Floors;
  product: FloorProduct;
  onDone: () => void;
}) {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const number = (name: string) => Number(form.get(name));
    setPending(true);
    setError(null);
    const result = await updateFloors({
      reason: String(form.get("reason") ?? ""),
      identity:
        product === "identity"
          ? {
              ocr_review_at: number("ocr_review_at"),
              liveness_pass_at: number("liveness_pass_at"),
              face_match_fail_at: number("face_match_fail_at"),
              face_match_pass_at: number("face_match_pass_at"),
              link_ttl_seconds: number("link_ttl_seconds"),
              max_capture_attempts: number("max_capture_attempts"),
              max_liveness_attempts: number("max_liveness_attempts"),
            }
          : {
              ocr_review_at: floors.identity.ocr_review_at.default,
              liveness_pass_at: floors.identity.liveness_pass_at.default,
              face_match_fail_at: floors.identity.face_match_fail_at.default,
              face_match_pass_at: floors.identity.face_match_pass_at.default,
              link_ttl_seconds: floors.identity.link_ttl_seconds.default,
              max_capture_attempts: floors.identity.max_capture_attempts.default,
              max_liveness_attempts: floors.identity.max_liveness_attempts.default,
            },
      authentication:
        product === "authentication"
          ? {
              approval_floor: number("approval_floor"),
              review_floor: number("review_floor"),
              liveness_pass: number("liveness_pass"),
              liveness_disableable: form.get("liveness_disableable") === "on",
            }
          : {
              approval_floor: floors.authentication.approval_floor,
              review_floor: floors.authentication.review_floor,
              liveness_pass: floors.authentication.liveness_pass,
              liveness_disableable: floors.authentication.liveness_disableable,
            },
      aml:
        product === "aml"
          ? {
              review_default: number("review_default"),
              confirm_default: number("confirm_default"),
              confirm_floor: number("confirm_floor"),
              sanction_required: form.get("sanction_required") === "on",
            }
          : {
              review_default: floors.aml.review_default,
              confirm_default: floors.aml.confirm_default,
              confirm_floor: floors.aml.confirm_floor,
              sanction_required: floors.aml.sanction_required,
            },
    });
    setPending(false);
    if (!result.ok) {
      setError(result.message);
      return;
    }
    onDone();
    router.refresh();
  }

  return (
    <DrawerForm pending={pending} error={error} submitLabel="Enregistrer" onSubmit={submit}>
      {product === "identity" ? (
        <>
          <NumberField name="ocr_review_at" label="OCR — revue" defaultValue={floors.identity.ocr_review_at.default} step="0.01" />
          <NumberField name="liveness_pass_at" label="Présence" defaultValue={floors.identity.liveness_pass_at.default} step="0.01" />
          <NumberField name="face_match_fail_at" label="Visage — refus" defaultValue={floors.identity.face_match_fail_at.default} step="0.01" />
          <NumberField name="face_match_pass_at" label="Visage — approbation" defaultValue={floors.identity.face_match_pass_at.default} step="0.01" />
          <NumberField name="link_ttl_seconds" label="Durée du lien (s)" defaultValue={floors.identity.link_ttl_seconds.default} step="1" />
          <NumberField name="max_capture_attempts" label="Tentatives de capture" defaultValue={floors.identity.max_capture_attempts.default} step="1" />
          <NumberField name="max_liveness_attempts" label="Tentatives de présence" defaultValue={floors.identity.max_liveness_attempts.default} step="1" />
        </>
      ) : null}
      {product === "authentication" ? (
        <>
          <NumberField name="approval_floor" label="Approbation" defaultValue={floors.authentication.approval_floor} step="0.01" />
          <NumberField name="review_floor" label="Revue" defaultValue={floors.authentication.review_floor} step="0.01" />
          <NumberField name="liveness_pass" label="Présence" defaultValue={floors.authentication.liveness_pass} step="0.01" />
          <label className="rm-check">
            <input name="liveness_disableable" type="checkbox" defaultChecked={floors.authentication.liveness_disableable} />
            <span>Présence désactivable</span>
          </label>
        </>
      ) : null}
      {product === "aml" ? (
        <>
          <NumberField name="review_default" label="Revue" defaultValue={floors.aml.review_default} step="0.01" />
          <NumberField name="confirm_default" label="Confirmation" defaultValue={floors.aml.confirm_default} step="0.01" />
          <NumberField name="confirm_floor" label="Plancher de confirmation" defaultValue={floors.aml.confirm_floor} step="0.01" />
          <label className="rm-check">
            <input name="sanction_required" type="checkbox" defaultChecked={floors.aml.sanction_required} />
            <span>Sanction obligatoire</span>
          </label>
        </>
      ) : null}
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

function NumberField({
  name,
  label,
  defaultValue,
  step,
}: {
  name: string;
  label: string;
  defaultValue: number;
  step: string;
}) {
  return (
    <label>
      {label}
      <input name={name} type="number" required step={step} defaultValue={defaultValue} />
    </label>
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
