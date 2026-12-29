import type { Locale } from "../lib/locales";
import { getMessages } from "../lib/messages";
import { Band, BandHead } from "./band";
import { Glyph, type GlyphName } from "./illustration";
import { Reveal } from "./reveal";

/*
 * Le parcours de vérification d'identité, en deux colonnes tenues ensemble :
 * à gauche les étapes, à droite ce qui s'inscrit au dossier. La
 * colonne d'encre est continue, on y voit le dossier se remplir étape après
 * étape.
 */
export function IdentityJourney({ locale }: { locale: Locale }) {
  const { steps } = getMessages(locale).idv;

  return (
    <Band tone="stone" labelledBy="product-steps">
      <Reveal>
        <BandHead id="product-steps" title={steps.title} lead={steps.lead} />
      </Reveal>
      <Reveal>
        <div className="rm-dossier">
          {/* Au bureau seulement ; sur téléphone, chaque étape porte son libellé. */}
          <div className="rm-dossier-head" aria-hidden="true">
            <p>{steps.stepLabel}</p>
            <p>{steps.recordLabel}</p>
          </div>
          <ol className="rm-dossier-steps">
            {steps.items.map((step, index) => (
              <li key={step.title} className="rm-dossier-step">
                <div className="rm-dossier-client">
                  <span className="rm-dossier-badge">
                    <Glyph name={step.glyph as GlyphName} />
                  </span>
                  <div>
                    <p className="rm-dossier-index" aria-hidden="true">
                      {String(index + 1).padStart(2, "0")}
                    </p>
                    <h3>{step.title}</h3>
                    <p className="rm-dossier-body">{step.body}</p>
                  </div>
                </div>
                <div className="rm-dossier-record">
                  <p className="rm-dossier-label" aria-hidden="true">
                    {steps.recordLabel}
                  </p>
                  <ul aria-label={steps.recordLabel}>
                    {step.records.map((record) => (
                      <li key={record}>{record}</li>
                    ))}
                  </ul>
                </div>
              </li>
            ))}
          </ol>
        </div>
      </Reveal>
    </Band>
  );
}
