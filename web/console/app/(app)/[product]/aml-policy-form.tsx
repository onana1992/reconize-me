"use client";

import { StatusBadge } from "@/brand";
import { useRouter } from "next/navigation";
import { useMemo, useState, type FormEvent } from "react";
import { useT } from "../../../i18n/client";
import type { AmlPolicy } from "../../../lib/api";
import { publishAmlPolicyAction } from "./aml-actions";
import { categoryLabel } from "./aml-labels";

const CATEGORIES = ["sanction", "debarment", "crime", "pep", "rca"] as const;

type Draft = {
  review: string;
  confirm: string;
  categories: string[];
  retention: string;
};

export function AmlPolicyForm({
  integrationId,
  policy,
  versions,
  canWrite,
  locale,
}: {
  integrationId: string;
  policy: AmlPolicy;
  versions: AmlPolicy[];
  canWrite: boolean;
  locale: string;
}) {
  const t = useT();
  const router = useRouter();
  const initial = useMemo(() => draftOf(policy), [policy]);
  const [draft, setDraft] = useState<Draft>(initial);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [pending, setPending] = useState(false);
  const dirty = JSON.stringify(draft) !== JSON.stringify(initial);
  const canPublish = canWrite && (!policy.published || dirty);
  const badge = policy.published
    ? t("console.rules.badgeVersion").replace("{version}", policy.version.replace("aml-policy-", ""))
    : t("console.rules.badgePlatform");
  const published = policy.published
    ? t("console.rules.sourceOrganization")
        .replace("{version}", policy.version.replace("aml-policy-", ""))
        .replace("{date}", policy.published_at ? formatWhen(policy.published_at, locale) : "—")
        .replace("{name}", policy.published_by_name ?? "—")
    : t("console.rules.sourcePlatform");

  function toggleCategory(category: string) {
    setDraft((current) => {
      const has = current.categories.includes(category);
      const categories = has
        ? current.categories.filter((item) => item !== category)
        : [...current.categories, category];
      if (!categories.includes("sanction")) {
        categories.unshift("sanction");
      }
      return { ...current, categories };
    });
  }

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    if (!canPublish) {
      setError(t("console.rules.unchanged"));
      return;
    }
    if (!window.confirm(t("console.product.amlConfirm"))) {
      return;
    }
    setPending(true);
    setError(null);
    setNotice(null);
    const body = new FormData();
    body.set("integration_id", integrationId);
    body.set("review_threshold", draft.review);
    body.set("confirm_threshold", draft.confirm);
    body.set("on_match", policy.on_match);
    if (policy.test_integration_id) {
      body.set("test_integration_id", policy.test_integration_id);
    }
    if (policy.live_integration_id) {
      body.set("live_integration_id", policy.live_integration_id);
    }
    if (policy.attach_to_identity) {
      body.set("attach_to_identity", "on");
    }
    body.set("retention_months", draft.retention);
    for (const category of draft.categories) {
      body.append("categories", category);
    }
    const result = await publishAmlPolicyAction(body);
    setPending(false);
    if (!result.ok) {
      setError(result.message || t("console.integrations.createError"));
      return;
    }
    setNotice(t("console.rules.published"));
    router.refresh();
  }

  return (
    <form className="rm-rules" onSubmit={onSubmit}>
      <header className="rm-rules-status">
        <div className="rm-rules-status-copy">
          <StatusBadge label={badge} tone={policy.published ? "success" : "info"} />
          <p>{published}</p>
          <p className="rm-rules-applies">{t("console.rules.applies")}</p>
        </div>
        {canWrite ? (
          <button type="submit" className="rm-rules-publish" disabled={pending || !canPublish}>
            {pending ? t("console.rules.publishing") : t("console.rules.publish")}
          </button>
        ) : (
          <p className="rm-rules-readonly">{t("console.rules.readonly")}</p>
        )}
      </header>
      {error ? (
        <p role="alert" className="rm-alert">
          {error}
        </p>
      ) : null}
      {notice ? <p className="rm-rules-notice">{notice}</p> : null}
      <div className="rm-rules-grid">
        <section className="rm-rules-panel">
          <div className="rm-rules-panel-head">
            <h2>{t("console.rules.profile")}</h2>
            <p>{t("console.product.amlThresholdHint")}</p>
          </div>
          <div className="rm-rules-metrics">
            <NumberField
              label={t("console.product.amlPolicyReview")}
              hint={rangeHint(t, [0.5, 0.85])}
              value={draft.review}
              min={0.5}
              max={0.85}
              step="0.001"
              disabled={!canWrite}
              onChange={(value) => setDraft((current) => ({ ...current, review: value }))}
            />
            <NumberField
              label={t("console.product.amlPolicyConfirm")}
              hint={rangeHint(t, [0.9, 1])}
              value={draft.confirm}
              min={0.9}
              max={1}
              step="0.001"
              disabled={!canWrite}
              onChange={(value) => setDraft((current) => ({ ...current, confirm: value }))}
            />
            <NumberField
              label={t("console.rules.retention")}
              hint={t("console.rules.retentionHint").replace("{min}", "1").replace("{max}", "60")}
              value={draft.retention}
              min={1}
              max={60}
              step="1"
              disabled={!canWrite}
              onChange={(value) => setDraft((current) => ({ ...current, retention: value }))}
            />
          </div>
        </section>
        <div className="rm-rules-side">
          <section className="rm-rules-panel">
            <div className="rm-rules-panel-head">
              <h2>{t("console.product.amlPolicyCategories")}</h2>
              <p>{t("console.product.amlCategorySanction")}</p>
            </div>
            <div className="rm-rules-docs">
              {CATEGORIES.map((category) => {
                const on = draft.categories.includes(category);
                return (
                  <label key={category} className="rm-rules-doc" data-on={on ? "true" : "false"}>
                    <input
                      type="checkbox"
                      checked={on}
                      disabled={!canWrite || category === "sanction"}
                      onChange={() => toggleCategory(category)}
                    />
                    <span className="rm-rules-doc-mark" aria-hidden="true" />
                    <span>{categoryLabel(t, category)}</span>
                  </label>
                );
              })}
            </div>
          </section>
          <section className="rm-rules-panel">
            <div className="rm-rules-panel-head">
              <h2>{t("console.rules.history")}</h2>
            </div>
            {versions.length === 0 ? (
              <p className="rm-rules-empty">{t("console.rules.historyEmpty")}</p>
            ) : (
              <ol className="rm-rules-history">
                {versions.map((item) => (
                  <li key={item.version} data-active={item.active ? "true" : "false"}>
                    <span className="rm-rules-history-version">{item.version.replace(/^aml-policy-/, "")}</span>
                    <span>{item.published_at ? formatWhen(item.published_at, locale) : ""}</span>
                    {item.active ? <StatusBadge label={t("console.rules.historyActive")} tone="success" /> : <span />}
                  </li>
                ))}
              </ol>
            )}
          </section>
        </div>
      </div>
    </form>
  );
}

function formatWhen(value: string, locale: string) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return new Intl.DateTimeFormat(locale, { dateStyle: "medium", timeStyle: "short" }).format(date);
}

function NumberField({
  label,
  hint,
  value,
  min,
  max,
  step,
  disabled,
  onChange,
}: {
  label: string;
  hint: string;
  value: string;
  min: number;
  max: number;
  step: string;
  disabled: boolean;
  onChange: (value: string) => void;
}) {
  return (
    <label className="rm-rules-metric">
      <span>
        {label}
        <small>{hint}</small>
      </span>
      <input
        type="number"
        inputMode="decimal"
        min={min}
        max={max}
        step={step}
        value={value}
        disabled={disabled}
        onChange={(event) => onChange(event.target.value)}
      />
    </label>
  );
}

function rangeHint(t: ReturnType<typeof useT>, bounds: number[]) {
  return t("console.rules.range").replace("{min}", String(bounds[0])).replace("{max}", String(bounds[1]));
}

function draftOf(policy: AmlPolicy): Draft {
  return {
    review: String(policy.review_threshold),
    confirm: String(policy.confirm_threshold),
    categories: policy.published
      ? policy.categories.includes("sanction")
        ? policy.categories
        : ["sanction", ...policy.categories]
      : [...CATEGORIES],
    retention: String(policy.retention_months ?? 36),
  };
}

