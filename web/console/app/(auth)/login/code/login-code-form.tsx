"use client";

import { useEffect, useState, type FormEvent } from "react";
import { RequiredMark } from "../../../../components/required-mark";
import { useT } from "../../../../i18n/client";
import { cancelLoginTwoFactorAction, loginTwoFactorAction, resendLoginTwoFactorAction } from "../../actions";

export function LoginCodeForm({ next }: { next: string }) {
  const t = useT();
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [pending, setPending] = useState(false);
  const [resendWait, setResendWait] = useState(60);

  useEffect(() => {
    if (resendWait <= 0) {
      return;
    }
    const timer = window.setTimeout(() => setResendWait((value) => value - 1), 1000);
    return () => window.clearTimeout(timer);
  }, [resendWait]);

  async function onSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPending(true);
    setError(null);
    setNotice(null);
    try {
      const result = await loginTwoFactorAction(new FormData(event.currentTarget));
      if (!result.ok) {
        if (result.code === "invalid_two_factor_code") {
          setError(t("login.codeInvalid"));
          return;
        }
        if (result.code === "two_factor_locked") {
          setError(t("login.codeLocked"));
          return;
        }
        if (result.code === "invalid_or_expired_token") {
          setError(t("login.codeExpired"));
          return;
        }
        if (result.code === "rate_limited") {
          setError(t("login.rateLimited"));
          return;
        }
        setError(result.message);
      }
    } finally {
      setPending(false);
    }
  }

  async function onResend() {
    setPending(true);
    setError(null);
    setNotice(null);
    try {
      const result = await resendLoginTwoFactorAction();
      if (!result.ok) {
        if (result.code === "rate_limited") {
          setError(t("login.codeWait"));
          return;
        }
        if (result.code === "invalid_or_expired_token") {
          setError(t("login.codeExpired"));
          return;
        }
        setError(result.message);
        return;
      }
      setNotice(t("login.codeResent"));
      setResendWait(60);
    } finally {
      setPending(false);
    }
  }

  return (
    <>
      <form onSubmit={onSubmit} className="rm-form">
        <input type="hidden" name="next" value={next} />
        <label>
          <span>
            {t("login.code")}
            <RequiredMark />
          </span>
          <input
            name="code"
            inputMode="numeric"
            autoComplete="one-time-code"
            pattern="[0-9]{6}"
            required
            maxLength={6}
            minLength={6}
          />
        </label>
        {error ? (
          <p role="alert" className="rm-alert">
            {error}
          </p>
        ) : null}
        {notice ? <p className="rm-notice">{notice}</p> : null}
        <button type="submit" disabled={pending}>
          {pending ? t("login.pending") : t("login.codeSubmit")}
        </button>
      </form>
      <p className="rm-auth-links">
        <button type="button" data-variant="secondary" disabled={pending || resendWait > 0} onClick={() => void onResend()}>
          {resendWait > 0 ? t("login.codeResendWait").replace("{seconds}", String(resendWait)) : t("login.codeResend")}
        </button>
        {" · "}
        <button type="button" data-variant="secondary" onClick={() => void cancelLoginTwoFactorAction()}>
          {t("login.codeBack")}
        </button>
      </p>
    </>
  );
}
