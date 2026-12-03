"use client";

import { createContext, useContext, useEffect, useRef, useState, type FormEvent, type ReactNode, type RefObject } from "react";
import { createPortal } from "react-dom";
import { openExtract } from "./actions";

const FIELDS: Record<string, string> = {
  first_name: "Prénom",
  last_name: "Nom",
  middle_name: "Deuxième prénom",
  email: "E-mail",
  birth_date: "Date de naissance",
  date_of_birth: "Date de naissance",
  document_type: "Type",
  document_country: "Pays",
  issuing_jurisdiction: "Autorité",
  document_number: "Numéro",
  expiration_date: "Expiration",
  nationality: "Nationalité",
  country_of_residence: "Pays de résidence",
  id_number: "Numéro",
  id_type: "Type de pièce",
};

const DISPOSITION: Record<string, string> = {
  unreviewed: "Non revue",
  false_positive: "Faux positif",
  true_positive: "Vrai positif",
};

const MEDIA: Record<string, string> = {
  document: "Pièce",
  document_back: "Verso",
  selfie: "Visage",
  capture: "Capture",
  reference: "Référence",
};

const ExtractState = createContext<{
  data: Record<string, unknown> | null;
  setData: (data: Record<string, unknown> | null) => void;
} | null>(null);

export function ExtractProvider({ children }: { children: ReactNode }) {
  const [data, setData] = useState<Record<string, unknown> | null>(null);
  return <ExtractState.Provider value={{ data, setData }}>{children}</ExtractState.Provider>;
}

export function ExtractButton({ kind, id }: { kind: string; id: string }) {
  const state = useContext(ExtractState);
  const drawer = useDrawer();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const reason = String(new FormData(event.currentTarget).get("reason") ?? "");
    setPending(true);
    setError(null);
    const opened = await openExtract(kind, id, reason);
    setPending(false);
    if (!opened.ok) {
      setError(opened.message);
      return;
    }
    state?.setData(opened.data);
    drawer.close();
  }

  return (
    <>
      <button type="button" onClick={drawer.open}>
        Ouvrir les extraits
      </button>
      {drawer.mounted ? (
        <ActionDrawer dialogRef={drawer.dialogRef} titleId="extract-title" title="Ouvrir les extraits" onClose={drawer.close}>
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
              <button type="submit" disabled={pending}>
                {pending ? "Ouverture…" : "Ouvrir"}
              </button>
            </div>
          </form>
        </ActionDrawer>
      ) : null}
    </>
  );
}

export function ExtractResults() {
  const state = useContext(ExtractState);
  if (!state?.data) {
    return null;
  }
  return (
    <section className="rm-int-panel rm-set-card">
      <header className="rm-set-head">
        <div>
          <h2>Extraits</h2>
          <p className="rm-lead">Ouverture enregistrée.</p>
        </div>
      </header>
      <ExtractView data={state.data} />
    </section>
  );
}

export function ExtractPanel({ kind, id }: { kind: string; id: string }) {
  return (
    <ExtractProvider>
      <section className="rm-int-panel rm-set-card">
        <header className="rm-set-head">
          <h2>Extraits</h2>
          <ExtractButton kind={kind} id={id} />
        </header>
        <OpenedExtract />
      </section>
    </ExtractProvider>
  );
}

function OpenedExtract() {
  const state = useContext(ExtractState);
  if (!state?.data) {
    return null;
  }
  return (
    <>
      <p className="rm-lead">Ouverture enregistrée.</p>
      <ExtractView data={state.data} />
    </>
  );
}

function ExtractView({ data }: { data: Record<string, unknown> }) {
  const people = [record(data.applicant), record(data.identity), record(data.subject)].filter(
    (item) => Object.keys(item).length > 0,
  );
  const hits = Array.isArray(data.hits) ? data.hits.filter(isRecord) : [];
  const media = mediaLinks(data);
  const empty = people.length === 0 && hits.length === 0 && media.length === 0;

  return (
    <div>
      {empty ? <p className="rm-set-empty">Aucun extrait stocké sur ce dossier.</p> : null}
      {people.map((person, index) => (
        <dl className="rm-id-grid" key={index}>
          {Object.entries(person).map(([key, value]) => (
            <div key={key}>
              <dt>{FIELDS[key] ?? key}</dt>
              <dd>{value}</dd>
            </div>
          ))}
        </dl>
      ))}
      {hits.length > 0 ? (
        <div className="rm-table-wrap">
          <table className="rm-table">
            <thead>
              <tr>
                <th>Nom listé</th>
                <th>Nom rapproché</th>
                <th>Alias</th>
                <th>Catégorie</th>
                <th>Score</th>
                <th>Dates</th>
                <th>Qualification</th>
              </tr>
            </thead>
            <tbody>
              {hits.map((hit, index) => (
                <tr key={index}>
                  <td>{text(hit.listed_name)}</td>
                  <td>{text(hit.matched_name)}</td>
                  <td>{list(hit.aliases)}</td>
                  <td>{text(hit.category)}</td>
                  <td>{text(hit.score)}</td>
                  <td>{list(hit.birth_dates)}</td>
                  <td>{DISPOSITION[text(hit.disposition)] ?? text(hit.disposition)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : null}
      {media.length > 0 ? (
        <div className="rm-extract-media">
          {media.map((item) => (
            <figure key={item.src}>
              <img src={item.src} alt={item.label} />
              <figcaption>{item.label}</figcaption>
            </figure>
          ))}
        </div>
      ) : null}
    </div>
  );
}

function mediaLinks(data: Record<string, unknown>): { src: string; label: string }[] {
  const links: { src: string; label: string }[] = [];
  const listed = Array.isArray(data.media) ? data.media : [];
  for (const item of [...listed, data.capture, data.reference]) {
    if (!isRecord(item)) {
      continue;
    }
    const src = mediaSrc(item.url);
    if (!src) {
      continue;
    }
    const kind = typeof item.kind === "string" ? item.kind : "média";
    links.push({ src, label: MEDIA[kind] ?? kind });
  }
  return links;
}

function mediaSrc(url: unknown): string | null {
  if (typeof url !== "string") {
    return null;
  }
  const match = url.match(/^\/v1\/admin\/media\/([A-Za-z0-9_-]+)$/);
  return match ? `/media/${match[1]}` : null;
}

function record(value: unknown): Record<string, string> {
  if (!isRecord(value)) {
    return {};
  }
  const out: Record<string, string> = {};
  for (const [key, item] of Object.entries(value)) {
    if (item === null || item === undefined || item === "") {
      continue;
    }
    if (typeof item === "string" || typeof item === "number" || typeof item === "boolean") {
      out[key] = String(item);
    }
  }
  return out;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function text(value: unknown): string {
  if (value === null || value === undefined || value === "") {
    return "—";
  }
  return String(value);
}

function list(value: unknown): string {
  if (!Array.isArray(value) || value.length === 0) {
    return "—";
  }
  return value.map((item) => String(item)).join(", ");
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
          <p className="rm-drawer-kicker">Dossier</p>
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
