"use client";

import { useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import { deleteDocument, publishDocumentVersion } from "../../actions";

export type FieldRow = {
  name: string;
  type: string;
  required: boolean;
  normalizer: string | null;
  formats: string[];
  hint: string | null;
};

export type RuleRow = {
  level: string;
  code: string;
  expression: string;
  severity: string;
};

export type VersionDetail = {
  id: string;
  version: string;
  issuing_jurisdiction: string | null;
  reading: string | null;
  marks: string[];
  fields: FieldRow[];
  rules: RuleRow[];
};

type FieldDraft = {
  name: string;
  type: string;
  required: boolean;
  normalizer: string;
  formats: string;
  hint: string;
};

type RuleDraft = {
  level: string;
  code: string;
  expression: string;
  severity: string;
};

const FIELD_TYPES = [
  "STRING",
  "NAME",
  "DATE",
  "SEX",
  "COUNTRY",
  "NATIONALITY",
  "DOCUMENT_NUMBER",
  "ADDRESS",
  "POSTAL_CODE",
  "MRZ",
] as const;

const emptyField = (): FieldDraft => ({
  name: "",
  type: "STRING",
  required: false,
  normalizer: "",
  formats: "",
  hint: "",
});

function draftField(field: FieldRow): FieldDraft {
  return {
    name: field.name,
    type: field.type,
    required: field.required,
    normalizer: field.normalizer ?? "",
    formats: field.formats.join(", "),
    hint: field.hint ?? "",
  };
}

function draftRule(rule: RuleRow): RuleDraft {
  return {
    level: rule.level,
    code: rule.code,
    expression: rule.expression,
    severity: rule.severity,
  };
}

export function DocumentEditor({
  documentId,
  country,
  documentType,
  mrzFormat,
  enabled,
  version,
  onDone,
}: {
  documentId: string;
  country: string;
  documentType: string;
  mrzFormat: string;
  enabled: boolean;
  version: VersionDetail;
  onDone?: () => void;
}) {
  const router = useRouter();
  const [fields, setFields] = useState<FieldDraft[]>(() =>
    version.fields.length > 0 ? version.fields.map(draftField) : [emptyField()],
  );
  const [rules, setRules] = useState<RuleDraft[]>(() => version.rules.map(draftRule));
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  function updateField(index: number, patch: Partial<FieldDraft>) {
    setFields((current) => current.map((field, fieldIndex) => (fieldIndex === index ? { ...field, ...patch } : field)));
  }

  function updateRule(index: number, patch: Partial<RuleDraft>) {
    setRules((current) => current.map((rule, ruleIndex) => (ruleIndex === index ? { ...rule, ...patch } : rule)));
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const split = (value: string) =>
      value
        .split(",")
        .map((item) => item.trim())
        .filter((item) => item.length > 0);
    setPending(true);
    setError(null);
    const result = await publishDocumentVersion(documentId, {
      version: String(form.get("version") ?? ""),
      country: String(form.get("country") ?? ""),
      document_type: String(form.get("document_type") ?? ""),
      mrz_format: String(form.get("mrz_format") ?? ""),
      enabled: form.get("enabled") === "on",
      issuing_jurisdiction: String(form.get("issuing_jurisdiction") ?? ""),
      reading: String(form.get("reading") ?? ""),
      marks: String(form.get("marks") ?? "")
        .split("\n")
        .map((item) => item.trim())
        .filter((item) => item.length > 0),
      reason: String(form.get("reason") ?? ""),
      fields: fields.map((field) => ({
        name: field.name,
        type: field.type,
        required: field.required,
        normalizer: field.normalizer,
        formats: split(field.formats),
        hint: field.hint,
      })),
      rules: rules.map((rule) => ({
        level: rule.level,
        code: rule.code,
        expression: rule.expression,
        severity: rule.severity,
      })),
    });
    setPending(false);
    if (!result.ok) {
      setError(result.message);
      return;
    }
    router.push(`/referentiels/documents/${documentId}`);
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
      <div className="rm-schema-pair">
        <label>
          Nouvelle version
          <input name="version" required pattern="[A-Za-z0-9][A-Za-z0-9._-]{0,31}" placeholder={version.version} />
        </label>
        <label>
          Pays
          <input name="country" required defaultValue={country} maxLength={2} />
        </label>
      </div>
      <div className="rm-schema-pair">
        <label>
          Type
          <input name="document_type" required defaultValue={documentType} />
        </label>
        <label>
          MRZ
          <select name="mrz_format" defaultValue={mrzFormat}>
            <option>NONE</option>
            <option>TD1</option>
            <option>TD2</option>
            <option>TD3</option>
          </select>
        </label>
      </div>
      <div className="rm-schema-pair">
        <label>
          Juridiction
          <input name="issuing_jurisdiction" defaultValue={version.issuing_jurisdiction ?? ""} maxLength={16} />
        </label>
        <label className="rm-check">
          <input name="enabled" type="checkbox" defaultChecked={enabled} />
          <span>Définition active</span>
        </label>
      </div>
      <input type="hidden" name="reading" value={version.reading ?? ""} />
      <label>
        Signes
        <textarea name="marks" rows={4} defaultValue={(version.marks ?? []).join("\n")} maxLength={1200} />
      </label>

      <div className="rm-set-handler">
        <div className="rm-section-head">
          <h3>Champs</h3>
          <button type="button" data-variant="secondary" onClick={() => setFields((current) => [...current, emptyField()])}>
            Ajouter un champ
          </button>
        </div>
        <div className="rm-schema-list">
        {fields.map((field, index) => (
          <div className="rm-schema-card" key={index}>
            <div className="rm-schema-card-head">
              <strong>{field.name || `Champ ${index + 1}`}</strong>
              <div className="rm-schema-card-actions">
                <label className="rm-check">
                  <input
                    type="checkbox"
                    checked={field.required}
                    onChange={(event) => updateField(index, { required: event.target.checked })}
                  />
                  <span>Requis</span>
                </label>
                <button
                  type="button"
                  data-variant="secondary"
                  disabled={fields.length === 1}
                  onClick={() => setFields((current) => current.filter((_, fieldIndex) => fieldIndex !== index))}
                >
                  Retirer
                </button>
              </div>
            </div>
            <div className="rm-schema-edit">
              <label>
                Nom
                <input
                  required
                  value={field.name}
                  pattern="[A-Za-z][A-Za-z0-9]{0,63}"
                  onChange={(event) => updateField(index, { name: event.target.value })}
                />
              </label>
              <label>
                Type
                <select value={field.type} onChange={(event) => updateField(index, { type: event.target.value })}>
                  {FIELD_TYPES.map((type) => (
                    <option key={type}>{type}</option>
                  ))}
                </select>
              </label>
              <label>
                Normaliseur
                <input
                  value={field.normalizer}
                  maxLength={32}
                  onChange={(event) => updateField(index, { normalizer: event.target.value })}
                />
              </label>
              <label>
                Formats
                <input
                  value={field.formats}
                  required={field.type === "DATE"}
                  placeholder="yyyy-MM-dd, dd/MM/yyyy"
                  onChange={(event) => updateField(index, { formats: event.target.value })}
                />
              </label>
            </div>
            <label>
              Indication
              <input
                maxLength={500}
                value={field.hint}
                onChange={(event) => updateField(index, { hint: event.target.value })}
              />
            </label>
          </div>
        ))}
        </div>
      </div>

      <div className="rm-set-handler">
        <div className="rm-section-head">
          <h3>Règles</h3>
          <button
            type="button"
            data-variant="secondary"
            onClick={() =>
              setRules((current) => [...current, { level: "L3", code: "", expression: "", severity: "ERROR" }])
            }
          >
            Ajouter une règle
          </button>
        </div>
        <p className="rm-lead">Expression fermée : deux champs de type DATE, opérateur &lt;, &lt;=, &gt; ou &gt;=.</p>
        <div className="rm-schema-list">
        {rules.length === 0 ? <p className="rm-set-empty">Aucune règle sur cette version.</p> : null}
        {rules.map((rule, index) => (
          <div className="rm-schema-card" key={index}>
            <div className="rm-schema-card-head">
              <strong>{rule.code || `Règle ${index + 1}`}</strong>
              <button
                type="button"
                data-variant="secondary"
                onClick={() => setRules((current) => current.filter((_, ruleIndex) => ruleIndex !== index))}
              >
                Retirer
              </button>
            </div>
            <div className="rm-schema-edit">
              <label>
                Niveau
                <select value={rule.level} onChange={(event) => updateRule(index, { level: event.target.value })}>
                  <option>L3</option>
                  <option>L5</option>
                </select>
              </label>
              <label>
                Sévérité
                <select value={rule.severity} onChange={(event) => updateRule(index, { severity: event.target.value })}>
                  <option>ERROR</option>
                  <option>WARNING</option>
                </select>
              </label>
              <label>
                Code
                <input
                  required
                  value={rule.code}
                  pattern="[A-Za-z][A-Za-z0-9_]{1,63}"
                  onChange={(event) => updateRule(index, { code: event.target.value })}
                />
              </label>
              <label>
                Expression
                <input
                  required
                  value={rule.expression}
                  placeholder="dateOfBirth > dateOfIssue"
                  onChange={(event) => updateRule(index, { expression: event.target.value })}
                />
              </label>
            </div>
          </div>
        ))}
        </div>
      </div>

      <label>
        Motif
        <textarea name="reason" required maxLength={500} rows={3} />
      </label>
      <div className="rm-set-actions">
        <button type="submit" disabled={pending}>
          {pending ? "Publication…" : "Publier la version"}
        </button>
      </div>
    </form>
  );
}

export function DeleteDocument({ documentId, onDone }: { documentId: string; onDone?: () => void }) {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const reason = String(new FormData(event.currentTarget).get("reason") ?? "");
    setPending(true);
    setError(null);
    const result = await deleteDocument(documentId, reason);
    setPending(false);
    if (!result.ok) {
      setError(result.message);
      return;
    }
    router.push("/referentiels");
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
          {pending ? "Retrait…" : "Retirer la définition"}
        </button>
      </div>
    </form>
  );
}
