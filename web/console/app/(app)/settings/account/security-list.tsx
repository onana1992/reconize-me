"use client";

import { useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { PasswordInput } from "../../../../components/password-input";
import { RequiredMark } from "../../../../components/required-mark";
import { useT } from "../../../../i18n/client";
import { NEW_PASSWORD_ATTRS } from "../../../../lib/password";
import {
  changePasswordAction,
  confirmTwoFactorAction,
  resendTwoFactorAction,
  startTwoFactorAction,
} from "../actions";

export function SecurityList({ twoFactorEnabled, owner }: { twoFactorEnabled: boolean; owner: boolean }) {
  const t = useT();
  const dialogRef = useRef<HTMLDialogElement>(null);
  const twoFactorRef = useRef<HTMLDialogElement>(null);
  const [formKey, setFormKey] = useState(0);
  const [twoFactorKey, setTwoFactorKey] = useState(0);

  function openPassword() {
    setFormKey((value) => value + 1);
    dialogRef.current?.showModal();
  }

  function closePassword() {
    dialogRef.current?.close();
  }

  function openTwoFactor() {
    setTwoFactorKey((value) => value + 1);
    twoFactorRef.current?.showModal();
  }

  function closeTwoFactor() {
    twoFactorRef.current?.close();
  }

  return (
    <>
      {owner && !twoFactorEnabled ? <p className="rm-lead">{t("console.account.twoFactorOwnerHint")}</p> : null}
      <div className="rm-details">
        <button type="button" onClick={openPassword}>
          <span>{t("console.account.password")}</span>
          <ChevronIcon />
        </button>
        <button type="button" onClick={openTwoFactor}>
          <span>
            {t("console.account.twoFactor")}
            {" · "}
            {twoFactorEnabled ? t("console.account.twoFactorOn") : t("console.account.twoFactorOff")}
          </span>
          <ChevronIcon />
        </button>
      </div>
      <dialog
        ref={dialogRef}
        className="rm-dialog"
        aria-labelledby="password-dialog-title"
        onClick={(event) => {
          if (event.target === event.currentTarget) {
            closePassword();
          }
        }}
      >
        <div className="rm-dialog-head">
          <h2 id="password-dialog-title">{t("console.account.password")}</h2>
          <button type="button" className="rm-dialog-close" aria-label={t("common.close")} onClick={closePassword}>
            <CloseIcon />
          </button>
        </div>
        <p className="rm-lead">{t("console.account.passwordLead")}</p>
        <PasswordForm key={formKey} onSuccess={closePassword} onCancel={closePassword} />
      </dialog>
      <dialog
        ref={twoFactorRef}
        className="rm-dialog"
        aria-labelledby="two-factor-dialog-title"
        onClick={(event) => {
          if (event.target === event.currentTarget) {
            closeTwoFactor();
          }
        }}
      >
        <div className="rm-dialog-head">
          <h2 id="two-factor-dialog-title">{t("console.account.twoFactor")}</h2>
          <button type="button" className="rm-dialog-close" aria-label={t("common.close")} onClick={closeTwoFactor}>
            <CloseIcon />
          </button>
        </div>
        <TwoFactorForm
          key={twoFactorKey}
          enabled={twoFactorEnabled}
          onSuccess={closeTwoFactor}
          onCancel={closeTwoFactor}
        />
      </dialog>
    </>
  );
}

function PasswordForm({ onSuccess, onCancel }: { onSuccess: () => void; onCancel: () => void }) {
  const t = useT();
  const [error, setError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function onSubmit(formData: FormData) {
    setPending(true);
    setError(null);
    const result = await changePasswordAction(formData);
    setPending(false);
    if (!result.ok) {
      setError(result.code === "invalid_credentials" ? t("console.account.passwordWrong") : result.message);
      return;
    }
    onSuccess();
  }

  return (
    <form action={onSubmit} className="rm-form">
      <label>
        <span>
          {t("console.account.currentPassword")}
          <RequiredMark />
        </span>
        <PasswordInput name="current_password" autoComplete="current-password" required />
      </label>
      <label>
        <span>
          {t("console.account.newPassword")}
          <RequiredMark />
        </span>
        <PasswordInput
          name="new_password"
          autoComplete="new-password"
          required
          title={t("setup.passwordHint")}
          {...NEW_PASSWORD_ATTRS}
        />
        <span className="rm-hint">{t("setup.passwordHint")}</span>
      </label>
      {error ? (
        <p role="alert" className="rm-alert">
          {error}
        </p>
      ) : null}
      <div className="rm-actions">
        <button type="submit" disabled={pending}>
          {pending ? t("console.account.passwordPending") : t("console.account.passwordSubmit")}
        </button>
        <button type="button" data-variant="secondary" onClick={onCancel}>
          {t("common.cancel")}
        </button>
      </div>
    </form>
  );
}

function TwoFactorForm({
  enabled,
  onSuccess,
  onCancel,
}: {
  enabled: boolean;
  onSuccess: () => void;
  onCancel: () => void;
}) {
  const t = useT();
  const router = useRouter();
  const [step, setStep] = useState<"password" | "code">("password");
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [pending, setPending] = useState(false);
  const purpose = enabled ? "disable" : "enable";

  async function onStart(formData: FormData) {
    setPending(true);
    setError(null);
    const result = await startTwoFactorAction(purpose, formData);
    setPending(false);
    if (!result.ok) {
      setError(mapTwoFactorError(t, result.code, result.message));
      return;
    }
    setStep("code");
    setNotice(t("console.account.twoFactorSent"));
  }

  async function onConfirm(formData: FormData) {
    setPending(true);
    setError(null);
    const result = await confirmTwoFactorAction(purpose, formData);
    setPending(false);
    if (!result.ok) {
      setError(mapTwoFactorError(t, result.code, result.message));
      return;
    }
    router.refresh();
    onSuccess();
  }

  async function onResend() {
    setPending(true);
    setError(null);
    const result = await resendTwoFactorAction(purpose);
    setPending(false);
    if (!result.ok) {
      setError(mapTwoFactorError(t, result.code, result.message));
      return;
    }
    setNotice(t("console.account.twoFactorResent"));
  }

  if (step === "password") {
    return (
      <form action={onStart} className="rm-form">
        <p className="rm-lead">
          {enabled ? t("console.account.twoFactorDisableLead") : t("console.account.twoFactorEnableLead")}
        </p>
        <label>
          <span>
            {t("console.account.currentPassword")}
            <RequiredMark />
          </span>
          <PasswordInput name="password" autoComplete="current-password" required />
        </label>
        {error ? (
          <p role="alert" className="rm-alert">
            {error}
          </p>
        ) : null}
        <div className="rm-actions">
          <button type="submit" disabled={pending}>
            {pending
              ? t("console.account.twoFactorPending")
              : enabled
                ? t("console.account.twoFactorDisable")
                : t("console.account.twoFactorEnable")}
          </button>
          <button type="button" data-variant="secondary" onClick={onCancel}>
            {t("common.cancel")}
          </button>
        </div>
      </form>
    );
  }

  return (
    <form action={onConfirm} className="rm-form">
      <p className="rm-lead">{t("console.account.twoFactorCodeLead")}</p>
      {notice ? <p className="rm-notice">{notice}</p> : null}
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
      <div className="rm-actions">
        <button type="submit" disabled={pending}>
          {pending ? t("console.account.twoFactorPending") : t("console.account.twoFactorConfirm")}
        </button>
        <button type="button" data-variant="secondary" disabled={pending} onClick={() => void onResend()}>
          {t("login.codeResend")}
        </button>
        <button type="button" data-variant="secondary" onClick={onCancel}>
          {t("common.cancel")}
        </button>
      </div>
    </form>
  );
}

function mapTwoFactorError(t: ReturnType<typeof useT>, code: string, message: string) {
  if (code === "invalid_credentials") {
    return t("console.account.passwordWrong");
  }
  if (code === "invalid_two_factor_code") {
    return t("login.codeInvalid");
  }
  if (code === "two_factor_locked") {
    return t("login.codeLocked");
  }
  if (code === "invalid_or_expired_token") {
    return t("login.codeExpired");
  }
  if (code === "rate_limited") {
    return t("login.codeWait");
  }
  if (code === "mail_unavailable") {
    return t("login.mailUnavailable");
  }
  return message;
}

function ChevronIcon() {
  return (
    <svg width="16" height="16" viewBox="0 0 16 16" aria-hidden="true">
      <path d="M6 3.5 11 8l-5 4.5" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
    </svg>
  );
}

function CloseIcon() {
  return (
    <svg width="14" height="14" viewBox="0 0 14 14" aria-hidden="true">
      <path
        d="M3 3l8 8M11 3l-8 8"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.5"
        strokeLinecap="round"
      />
    </svg>
  );
}
