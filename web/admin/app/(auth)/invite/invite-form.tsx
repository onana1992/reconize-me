"use client";

import { useState, type FormEvent } from "react";
import { PasswordInput } from "../../../components/password-input";
import { RequiredMark } from "../../../components/required-mark";
import { acceptInviteAction } from "../actions";

const COPY: Record<string, string> = {
  invalid_or_expired_token: "Ce lien n’est plus valable.",
  already_member: "Un compte existe déjà pour cet e-mail.",
  validation_error: "Le mot de passe doit contenir 12 caractères, une majuscule, une minuscule, un chiffre et un caractère spécial.",
};

export function InviteForm({ token }: { token: string }) {
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function onSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPending(true);
    setError(null);
    try {
      const result = await acceptInviteAction(new FormData(event.currentTarget));
      setError(COPY[result.code] ?? "Service indisponible.");
    } finally {
      setPending(false);
    }
  }

  return (
    <form onSubmit={onSubmit} className="rm-form">
      <input type="hidden" name="token" value={token} />
      <label>
        <span>
          Mot de passe
          <RequiredMark />
        </span>
        <PasswordInput name="password" autoComplete="new-password" required minLength={12} maxLength={128} />
      </label>
      <p className="rm-lead">12 caractères, avec majuscule, minuscule, chiffre et caractère spécial.</p>
      {error ? (
        <p role="alert" className="rm-alert">
          {error}
        </p>
      ) : null}
      <button type="submit" disabled={pending}>
        {pending ? "Ouverture…" : "Entrer"}
      </button>
    </form>
  );
}
