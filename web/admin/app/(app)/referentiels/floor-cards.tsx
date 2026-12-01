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

const decimal = new Intl.NumberFormat("fr-CA", { minimumFractionDigits: 2, maximumFractionDigits: 3 });

export type FloorProduct = "identity" | "authentication" | "aml";

export function FloorCards({ floors, onEdit }: { floors: Floors; onEdit?: (product: FloorProduct) => void }) {
  return (
    <div className="rm-floor-grid">
      <article className="rm-card rm-floor-card">
        <header className="rm-floor-card-head">
          <h2>Identité</h2>
          {onEdit ? (
            <button type="button" data-variant="secondary" onClick={() => onEdit("identity")}>
              Modifier
            </button>
          ) : null}
        </header>
        <dl className="rm-floor-list">
          <Metric label="OCR — revue" bound={floors.identity.ocr_review_at} />
          <Metric label="Présence" bound={floors.identity.liveness_pass_at} />
          <Metric label="Visage — refus" bound={floors.identity.face_match_fail_at} />
          <Metric label="Visage — approbation" bound={floors.identity.face_match_pass_at} />
          <Metric label="Durée du lien (s)" bound={floors.identity.link_ttl_seconds} fractional={false} />
          <Metric label="Tentatives de capture" bound={floors.identity.max_capture_attempts} fractional={false} />
          <Metric label="Tentatives de présence" bound={floors.identity.max_liveness_attempts} fractional={false} />
        </dl>
      </article>
      <article className="rm-card rm-floor-card">
        <header className="rm-floor-card-head">
          <h2>Authentification</h2>
          {onEdit ? (
            <button type="button" data-variant="secondary" onClick={() => onEdit("authentication")}>
              Modifier
            </button>
          ) : null}
        </header>
        <dl className="rm-floor-list">
          <Metric label="Approbation" value={decimal.format(floors.authentication.approval_floor)} />
          <Metric label="Revue" value={decimal.format(floors.authentication.review_floor)} />
          <Metric label="Présence" value={decimal.format(floors.authentication.liveness_pass)} />
          <Metric label="Désactivation" value={floors.authentication.liveness_disableable ? "Désactivable" : "Non désactivable"} />
        </dl>
      </article>
      <article className="rm-card rm-floor-card">
        <header className="rm-floor-card-head">
          <h2>AML</h2>
          {onEdit ? (
            <button type="button" data-variant="secondary" onClick={() => onEdit("aml")}>
              Modifier
            </button>
          ) : null}
        </header>
        <dl className="rm-floor-list">
          <Metric
            label="Revue"
            bound={{
              default: floors.aml.review_default,
              min: floors.aml.review_min,
              max: floors.aml.review_max,
            }}
          />
          <Metric label="Confirmation" value={decimal.format(floors.aml.confirm_default)} />
          <Metric label="Plancher de confirmation" value={decimal.format(floors.aml.confirm_floor)} />
          <Metric label="Sanction" value={floors.aml.sanction_required ? "Obligatoire" : "Retirable"} />
        </dl>
      </article>
    </div>
  );
}

function Metric({
  label,
  value,
  bound,
  fractional = true,
}: {
  label: string;
  value?: string;
  bound?: Bound;
  fractional?: boolean;
}) {
  const format = fractional ? (item: number) => decimal.format(item) : (item: number) => String(item);
  return (
    <div>
      <dt>{label}</dt>
      <dd>
        {bound ? format(bound.default) : value}
        {bound ? <span>{`${format(bound.min)} – ${format(bound.max)}`}</span> : null}
      </dd>
    </div>
  );
}
