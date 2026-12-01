"use client";

import { useState, useTransition } from "react";
import { adjustOrganization, reactivateOrganization, suspendOrganization } from "./actions";

export function OrganizationActions({ id, status }: { id: string; status: string }) {
  const suspended = status === "suspended";
  return (
    <>
      <StatusForm
        id={id}
        title={suspended ? "Réactiver" : "Suspendre"}
        submit={(reason) => (suspended ? reactivateOrganization(id, reason) : suspendOrganization(id, reason))}
      />
      <AdjustForm id={id} />
    </>
  );
}

function StatusForm({
  id,
  title,
  submit,
}: {
  id: string;
  title: string;
  submit: (reason: string) => Promise<{ ok: true } | { ok: false; message: string }>;
}) {
  return <ReasonForm title={title} idle={title} pending="Enregistrement…" submit={submit} key={id + title} />;
}

function AdjustForm({ id }: { id: string }) {
  const [pending, start] = useTransition();
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState(false);

  function submit(formData: FormData) {
    const direction = String(formData.get("direction") ?? "credit");
    const amount = Number(formData.get("amount_minor"));
    const reason = String(formData.get("reason") ?? "");
    start(async () => {
      const result = await adjustOrganization(id, direction, amount, reason);
      setDone(result.ok);
      setError(result.ok ? null : result.message);
    });
  }

  return (
    <form action={submit} className="rm-form">
      <h2>Avoir</h2>
      <label>
        <span>Sens</span>
        <select name="direction" defaultValue="credit">
          <option value="credit">Crédit</option>
          <option value="debit">Débit</option>
        </select>
      </label>
      <label>
        <span>Montant (cents)</span>
        <input name="amount_minor" type="number" min={1} required />
      </label>
      <label>
        <span>Motif</span>
        <textarea name="reason" required maxLength={500} rows={3} />
      </label>
      <button type="submit" disabled={pending}>
        {pending ? "Enregistrement…" : "Passer l’écriture"}
      </button>
      {error ? <p role="alert" className="rm-alert">{error}</p> : null}
      {done ? <p>Écriture enregistrée.</p> : null}
    </form>
  );
}

function ReasonForm({
  title,
  idle,
  pending,
  submit,
}: {
  title: string;
  idle: string;
  pending: string;
  submit: (reason: string) => Promise<{ ok: true } | { ok: false; message: string }>;
}) {
  const [busy, start] = useTransition();
  const [error, setError] = useState<string | null>(null);

  function send(formData: FormData) {
    const reason = String(formData.get("reason") ?? "");
    start(async () => {
      const result = await submit(reason);
      setError(result.ok ? null : result.message);
    });
  }

  return (
    <form action={send} className="rm-form">
      <h2>{title}</h2>
      <label>
        <span>Motif</span>
        <textarea name="reason" required maxLength={500} rows={3} />
      </label>
      <button type="submit" disabled={busy}>
        {busy ? pending : idle}
      </button>
      {error ? <p role="alert" className="rm-alert">{error}</p> : null}
    </form>
  );
}
