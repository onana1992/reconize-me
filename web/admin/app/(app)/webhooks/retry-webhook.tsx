"use client";

import { useState, useTransition } from "react";
import { retryWebhook } from "./actions";

export function RetryWebhook({ id }: { id: string }) {
  const [pending, start] = useTransition();
  const [error, setError] = useState<string | null>(null);

  function submit(formData: FormData) {
    const reason = String(formData.get("reason") ?? "");
    start(async () => {
      const result = await retryWebhook(id, reason);
      setError(result.ok ? null : result.message);
    });
  }

  return (
    <form action={submit} className="rm-form">
      <input name="reason" required maxLength={500} placeholder="Motif" aria-label="Motif de relance" />
      <button type="submit" disabled={pending}>
        {pending ? "Relance…" : "Relancer"}
      </button>
      {error ? <p role="alert">{error}</p> : null}
    </form>
  );
}
