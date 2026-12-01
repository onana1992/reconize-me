"use client";

import { useState, useTransition } from "react";
import { revokeKey } from "./actions";

export function RevokeKey({ id }: { id: string }) {
  const [pending, start] = useTransition();
  const [error, setError] = useState<string | null>(null);

  function submit(formData: FormData) {
    const reason = String(formData.get("reason") ?? "");
    start(async () => {
      const result = await revokeKey(id, reason);
      setError(result.ok ? null : result.message);
    });
  }

  return (
    <form action={submit} className="rm-form">
      <input name="reason" required maxLength={500} placeholder="Motif" aria-label="Motif de révocation" />
      <button type="submit" disabled={pending}>
        {pending ? "Révocation…" : "Révoquer"}
      </button>
      {error ? <p role="alert">{error}</p> : null}
    </form>
  );
}
