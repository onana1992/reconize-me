"use client";

import { useRouter } from "next/navigation";
import { useEffect, useMemo, useRef, useState, type FormEvent } from "react";
import { updateFloors } from "./actions";

type Bound = { min: number; max: number; default: number };

export type Floors = {
  identity: {
    ocr_review_at: Bound;
    liveness_pass_at: Bound;
    face_match_fail_at: Bound;
    face_match_pass_at: Bound;
    link_ttl_seconds: Bound;
    max_capture_attempts: Bound;
    max_liveness_attempts: Bound;
  };
  authentication: {
    approval_floor: number;
    review_floor: number;
    liveness_pass: number;
    liveness_disableable: boolean;
  };
  aml: {
    review_min: number;
    review_max: number;
    review_default: number;
    confirm_floor: number;
    confirm_default: number;
    sanction_required: boolean;
  };
};

type Draft = {
  ocr: string;
  liveness: string;
  faceFail: string;
  facePass: string;
  ttl: string;
  captures: string;
  livenessAttempts: string;
  approval: string;
  review: string;
  authLiveness: string;
  livenessDisableable: boolean;
  amlReview: string;
  amlConfirm: string;
  confirmFloor: string;
  sanctionRequired: boolean;
};

type Card =
  | "identity-profile"
  | "identity-flow"
  | "auth-profile"
  | "auth-presence"
  | "aml-profile"
  | "aml-sanction";

const CARD_FIELDS: Record<Card, (keyof Draft)[]> = {
  "identity-profile": ["ocr", "liveness", "faceFail", "facePass"],
  "identity-flow": ["ttl", "captures", "livenessAttempts"],
  "auth-profile": ["approval", "review"],
  "auth-presence": ["authLiveness", "livenessDisableable"],
  "aml-profile": ["amlReview", "amlConfirm", "confirmFloor"],
  "aml-sanction": ["sanctionRequired"],
};

const CARD_REASONS: Record<Card, string> = {
  "identity-profile": "Plancher identité, profil de décision",
  "identity-flow": "Plancher identité, parcours hébergé",
  "auth-profile": "Plancher authentification, profil de décision",
  "auth-presence": "Plancher authentification, présence",
  "aml-profile": "Plancher AML, profil de décision",
  "aml-sanction": "Plancher AML, sanction",
};

const decimal = new Intl.NumberFormat("fr-CA", { minimumFractionDigits: 2, maximumFractionDigits: 3 });

export function FloorForm({ floors, canWrite }: { floors: Floors; canWrite: boolean }) {
  const router = useRouter();
  const initial = useMemo(() => draftOf(floors), [floors]);
  const baseline = useRef(initial);
  const [draft, setDraft] = useState<Draft>(initial);
  const [pending, setPending] = useState<Card | null>(null);
  const [feedback, setFeedback] = useState<{ card: Card; text: string } | null>(null);
  const [saved, setSaved] = useState<Card | null>(null);

  useEffect(() => {
    const previous = baseline.current;
    setDraft((current) => {
      const next = { ...initial };
      for (const key of Object.keys(initial) as (keyof Draft)[]) {
        if (current[key] !== previous[key]) {
          next[key] = current[key];
        }
      }
      return next;
    });
    baseline.current = initial;
  }, [initial]);

  function setField<K extends keyof Draft>(key: K, value: Draft[K]) {
    setSaved(null);
    setFeedback(null);
    setDraft((current) => ({ ...current, [key]: value }));
  }

  function changed(card: Card) {
    return CARD_FIELDS[card].some((key) => draft[key] !== initial[key]);
  }

  async function save(card: Card) {
    if (!canWrite || pending || !changed(card)) {
      return;
    }
    const source: Draft = { ...initial };
    for (const key of CARD_FIELDS[card]) {
      Object.assign(source, { [key]: draft[key] });
    }
    setPending(card);
    setFeedback(null);
    setSaved(null);
    const result = await updateFloors({
      reason: CARD_REASONS[card],
      identity: {
        ocr_review_at: Number(source.ocr),
        liveness_pass_at: Number(source.liveness),
        face_match_fail_at: Number(source.faceFail),
        face_match_pass_at: Number(source.facePass),
        link_ttl_seconds: Number(source.ttl),
        max_capture_attempts: Number(source.captures),
        max_liveness_attempts: Number(source.livenessAttempts),
      },
      authentication: {
        approval_floor: Number(source.approval),
        review_floor: Number(source.review),
        liveness_pass: Number(source.authLiveness),
        liveness_disableable: source.livenessDisableable,
      },
      aml: {
        review_default: Number(source.amlReview),
        confirm_default: Number(source.amlConfirm),
        confirm_floor: Number(source.confirmFloor),
        sanction_required: source.sanctionRequired,
      },
    });
    setPending(null);
    if (!result.ok) {
      setFeedback({ card, text: result.message });
      return;
    }
    setSaved(card);
    router.refresh();
  }

  function onSubmit(event: FormEvent) {
    event.preventDefault();
  }

  return (
    <form className="rm-rules" onSubmit={onSubmit}>
      <div className="rm-floor-products">
        <section className="rm-floor-product">
          <h2>Identité</h2>
          <div className="rm-rules-grid">
            <section className="rm-rules-panel">
              <PanelBar
                title="Profil de décision"
                lead="L’ordre de décision est fixé. Un indicateur suspect reste une revue. Un document inconnu reste une revue."
                canWrite={canWrite}
                pending={pending === "identity-profile"}
                disabled={pending !== null || !changed("identity-profile")}
                onSave={() => void save("identity-profile")}
              />
              <CardStatus card="identity-profile" feedback={feedback} saved={saved} />
              <div className="rm-rules-metrics">
                <Metric
                  label="Seuil de confiance OCR"
                  hint={rangeHint(floors.identity.ocr_review_at)}
                  value={draft.ocr}
                  min={floors.identity.ocr_review_at.min}
                  max={floors.identity.ocr_review_at.max}
                  step="0.01"
                  disabled={!canWrite}
                  onChange={(value) => setField("ocr", value)}
                />
                <Metric
                  label="Seuil de présence réelle"
                  hint={rangeHint(floors.identity.liveness_pass_at)}
                  value={draft.liveness}
                  min={floors.identity.liveness_pass_at.min}
                  max={floors.identity.liveness_pass_at.max}
                  step="0.01"
                  disabled={!canWrite}
                  onChange={(value) => setField("liveness", value)}
                />
                <Metric
                  label="Seuil de refus du visage"
                  hint={rangeHint(floors.identity.face_match_fail_at)}
                  value={draft.faceFail}
                  min={floors.identity.face_match_fail_at.min}
                  max={floors.identity.face_match_fail_at.max}
                  step="0.01"
                  disabled={!canWrite}
                  onChange={(value) => setField("faceFail", value)}
                />
                <Metric
                  label="Seuil d’approbation du visage"
                  hint={rangeHint(floors.identity.face_match_pass_at)}
                  value={draft.facePass}
                  min={floors.identity.face_match_pass_at.min}
                  max={floors.identity.face_match_pass_at.max}
                  step="0.01"
                  disabled={!canWrite}
                  onChange={(value) => setField("facePass", value)}
                />
              </div>
            </section>
            <div className="rm-rules-side">
              <section className="rm-rules-panel">
                <PanelBar
                  title="Parcours hébergé"
                  canWrite={canWrite}
                  pending={pending === "identity-flow"}
                  disabled={pending !== null || !changed("identity-flow")}
                  onSave={() => void save("identity-flow")}
                />
                <CardStatus card="identity-flow" feedback={feedback} saved={saved} />
                <div className="rm-rules-metrics rm-rules-metrics-flow">
                  <Metric
                    label="Durée de vie du lien"
                    hint={rangeHint(floors.identity.link_ttl_seconds, false)}
                    value={draft.ttl}
                    min={floors.identity.link_ttl_seconds.min}
                    max={floors.identity.link_ttl_seconds.max}
                    step="1"
                    disabled={!canWrite}
                    onChange={(value) => setField("ttl", value)}
                  />
                  <Metric
                    label="Essais photo par face"
                    hint={rangeHint(floors.identity.max_capture_attempts, false)}
                    value={draft.captures}
                    min={floors.identity.max_capture_attempts.min}
                    max={floors.identity.max_capture_attempts.max}
                    step="1"
                    disabled={!canWrite}
                    onChange={(value) => setField("captures", value)}
                  />
                  <Metric
                    label="Essais de présence facturés"
                    hint={rangeHint(floors.identity.max_liveness_attempts, false)}
                    value={draft.livenessAttempts}
                    min={floors.identity.max_liveness_attempts.min}
                    max={floors.identity.max_liveness_attempts.max}
                    step="1"
                    disabled={!canWrite}
                    onChange={(value) => setField("livenessAttempts", value)}
                  />
                </div>
              </section>
            </div>
          </div>
        </section>

        <section className="rm-floor-product">
          <h2>Authentification</h2>
          <div className="rm-rules-grid">
            <section className="rm-rules-panel">
              <PanelBar
                title="Profil de décision"
                lead="Au-dessus du seuil d’approbation, la session est approuvée. En dessous, elle est refusée."
                canWrite={canWrite}
                pending={pending === "auth-profile"}
                disabled={pending !== null || !changed("auth-profile")}
                onSave={() => void save("auth-profile")}
              />
              <CardStatus card="auth-profile" feedback={feedback} saved={saved} />
              <div className="rm-rules-metrics">
                <Metric
                  label="Seuil d’approbation"
                  value={draft.approval}
                  step="0.01"
                  disabled={!canWrite}
                  onChange={(value) => setField("approval", value)}
                />
                <Metric
                  label="Seuil de revue"
                  value={draft.review}
                  step="0.01"
                  disabled={!canWrite}
                  onChange={(value) => setField("review", value)}
                />
              </div>
            </section>
            <div className="rm-rules-side">
              <section className="rm-rules-panel">
                <PanelBar
                  title="Présence"
                  canWrite={canWrite}
                  pending={pending === "auth-presence"}
                  disabled={pending !== null || !changed("auth-presence")}
                  onSave={() => void save("auth-presence")}
                />
                <CardStatus card="auth-presence" feedback={feedback} saved={saved} />
                <div className="rm-rules-metrics">
                  <Metric
                    label="Seuil de présence"
                    value={draft.authLiveness}
                    step="0.01"
                    disabled={!canWrite}
                    onChange={(value) => setField("authLiveness", value)}
                  />
                </div>
                <Toggle
                  label="Présence désactivable"
                  checked={draft.livenessDisableable}
                  disabled={!canWrite}
                  onChange={(value) => setField("livenessDisableable", value)}
                />
              </section>
            </div>
          </div>
        </section>

        <section className="rm-floor-product">
          <h2>AML</h2>
          <div className="rm-rules-grid">
            <section className="rm-rules-panel">
              <PanelBar
                title="Profil de décision"
                lead={`Revue de ${decimal.format(floors.aml.review_min)} à ${decimal.format(floors.aml.review_max)}. La confirmation reste au-dessus de son plancher.`}
                canWrite={canWrite}
                pending={pending === "aml-profile"}
                disabled={pending !== null || !changed("aml-profile")}
                onSave={() => void save("aml-profile")}
              />
              <CardStatus card="aml-profile" feedback={feedback} saved={saved} />
              <div className="rm-rules-metrics">
                <Metric
                  label="Seuil de revue"
                  hint={`${decimal.format(floors.aml.review_min)} à ${decimal.format(floors.aml.review_max)}`}
                  value={draft.amlReview}
                  min={floors.aml.review_min}
                  max={floors.aml.review_max}
                  step="0.01"
                  disabled={!canWrite}
                  onChange={(value) => setField("amlReview", value)}
                />
                <Metric
                  label="Seuil de confirmation"
                  value={draft.amlConfirm}
                  step="0.01"
                  disabled={!canWrite}
                  onChange={(value) => setField("amlConfirm", value)}
                />
                <Metric
                  label="Plancher de confirmation"
                  value={draft.confirmFloor}
                  step="0.01"
                  disabled={!canWrite}
                  onChange={(value) => setField("confirmFloor", value)}
                />
              </div>
            </section>
            <div className="rm-rules-side">
              <section className="rm-rules-panel">
                <PanelBar
                  title="Sanction"
                  canWrite={canWrite}
                  pending={pending === "aml-sanction"}
                  disabled={pending !== null || !changed("aml-sanction")}
                  onSave={() => void save("aml-sanction")}
                />
                <CardStatus card="aml-sanction" feedback={feedback} saved={saved} />
                <Toggle
                  label="Sanction obligatoire"
                  checked={draft.sanctionRequired}
                  disabled={!canWrite}
                  onChange={(value) => setField("sanctionRequired", value)}
                />
              </section>
            </div>
          </div>
        </section>
      </div>
    </form>
  );
}

function PanelBar({
  title,
  lead,
  canWrite,
  pending,
  disabled,
  onSave,
}: {
  title: string;
  lead?: string;
  canWrite: boolean;
  pending: boolean;
  disabled: boolean;
  onSave: () => void;
}) {
  return (
    <div className="rm-rules-panel-bar">
      <div className="rm-rules-panel-head">
        <h2>{title}</h2>
        {lead ? <p>{lead}</p> : null}
      </div>
      {canWrite ? (
        <button type="button" disabled={disabled} onClick={onSave}>
          {pending ? "Enregistrement…" : "Enregistrer"}
        </button>
      ) : null}
    </div>
  );
}

function CardStatus({
  card,
  feedback,
  saved,
}: {
  card: Card;
  feedback: { card: Card; text: string } | null;
  saved: Card | null;
}) {
  if (feedback?.card === card) {
    return (
      <p role="alert" className="rm-alert">
        {feedback.text}
      </p>
    );
  }
  if (saved === card) {
    return <p className="rm-rules-notice">Enregistré.</p>;
  }
  return null;
}

function Metric({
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
  hint?: string;
  value: string;
  min?: number;
  max?: number;
  step: string;
  disabled: boolean;
  onChange: (value: string) => void;
}) {
  return (
    <label className="rm-rules-metric">
      <span>
        {label}
        {hint ? <small>{hint}</small> : null}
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

function Toggle({
  label,
  checked,
  disabled,
  onChange,
}: {
  label: string;
  checked: boolean;
  disabled: boolean;
  onChange: (value: boolean) => void;
}) {
  return (
    <label className="rm-rules-doc" data-on={checked ? "true" : "false"}>
      <input type="checkbox" checked={checked} disabled={disabled} onChange={(event) => onChange(event.target.checked)} />
      <span className="rm-rules-doc-mark" aria-hidden="true" />
      <span>{label}</span>
    </label>
  );
}

function draftOf(floors: Floors): Draft {
  return {
    ocr: String(floors.identity.ocr_review_at.default),
    liveness: String(floors.identity.liveness_pass_at.default),
    faceFail: String(floors.identity.face_match_fail_at.default),
    facePass: String(floors.identity.face_match_pass_at.default),
    ttl: String(floors.identity.link_ttl_seconds.default),
    captures: String(floors.identity.max_capture_attempts.default),
    livenessAttempts: String(floors.identity.max_liveness_attempts.default),
    approval: String(floors.authentication.approval_floor),
    review: String(floors.authentication.review_floor),
    authLiveness: String(floors.authentication.liveness_pass),
    livenessDisableable: floors.authentication.liveness_disableable,
    amlReview: String(floors.aml.review_default),
    amlConfirm: String(floors.aml.confirm_default),
    confirmFloor: String(floors.aml.confirm_floor),
    sanctionRequired: floors.aml.sanction_required,
  };
}

function rangeHint(bound: Bound, fractional = true) {
  const format = fractional ? (value: number) => decimal.format(value) : (value: number) => String(Math.trunc(value));
  return `${format(bound.min)} à ${format(bound.max)}`;
}
