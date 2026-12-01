"use client";

import { useState, useTransition } from "react";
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

const MEDIA: Record<string, string> = {
  document: "Pièce",
  document_back: "Verso",
  selfie: "Visage",
  capture: "Capture",
  reference: "Référence",
};

export function ExtractPanel({ kind, id }: { kind: string; id: string }) {
  const [pending, start] = useTransition();
  const [error, setError] = useState<string | null>(null);
  const [data, setData] = useState<Record<string, unknown> | null>(null);

  function submit(formData: FormData) {
    const reason = String(formData.get("reason") ?? "");
    start(async () => {
      const opened = await openExtract(kind, id, reason);
      if (!opened.ok) {
        setError(opened.message);
        setData(null);
        return;
      }
      setError(null);
      setData(opened.data);
    });
  }

  return (
    <section>
      <h2>Extraits</h2>
      <form action={submit} className="rm-form">
        <label>
          <span>Motif</span>
          <textarea name="reason" required maxLength={500} rows={3} />
        </label>
        <button type="submit" disabled={pending}>
          {pending ? "Ouverture…" : "Ouvrir les extraits"}
        </button>
      </form>
      {error ? (
        <p role="alert" className="rm-alert">
          {error}
        </p>
      ) : null}
      {data ? <ExtractView data={data} /> : null}
    </section>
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
      <p>Ouverture enregistrée.</p>
      {empty ? <p>Aucun extrait stocké sur ce dossier.</p> : null}
      {people.map((person, index) => (
        <table className="rm-table" key={index}>
          <tbody>
            {Object.entries(person).map(([key, value]) => (
              <tr key={key}>
                <th>{FIELDS[key] ?? key}</th>
                <td>{value}</td>
              </tr>
            ))}
          </tbody>
        </table>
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
                  <td>{text(hit.disposition)}</td>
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
