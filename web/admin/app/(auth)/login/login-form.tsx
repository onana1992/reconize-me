"use client";

import { useState, type FormEvent } from "react";
import { PasswordInput } from "../../../components/password-input";
import { RequiredMark } from "../../../components/required-mark";
import { loginAction } from "../actions";

const COPY: Record<string, string> = {
  invalid_credentials: "Identifiants invalides.",
  rate_limited: "Trop de tentatives. Réessayez dans un moment.",
  validation_error: "Vérifiez l’e-mail et le mot de passe.",
};

export function LoginForm({ next }: { next: string }) {
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function onSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPending(true);
    setError(null);
    try {
      const result = await loginAction(new FormData(event.currentTarget));
      setError(COPY[result.code] ?? "Service indisponible.");
    } finally {
      setPending(false);
    }
  }

  return (
    <form onSubmit={onSubmit} className="rm-form">
      <input type="hidden" name="next" value={next} />
      <label>
        <span>
          E-mail
          <RequiredMark />
        </span>
        <input name="email" type="email" autoComplete="email" required maxLength={255} />
      </label>
      <label>
        <span>
          Mot de passe
          <RequiredMark />
        </span>
        <PasswordInput name="password" autoComplete="current-password" required maxLength={128} />
      </label>
      {error ? (
        <p role="alert" className="rm-alert">
          {error}
        </p>
      ) : null}
      <button type="submit" disabled={pending}>
        {pending ? "Connexion…" : "Se connecter"}
      </button>
    </form>
  );
}
