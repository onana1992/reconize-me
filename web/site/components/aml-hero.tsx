import Image from "next/image";
import type { Locale } from "../lib/locales";
import { getMessages } from "../lib/messages";
import lobby from "../public/media/industry-banking.jpg";
import { ProductActions } from "./product-page";
import { SignalList, type SignalState } from "./proof";

/*
 * Ouverture de la page Criblage AML.
 *
 * Même trame que les autres produits : la photographie donne la situation,
 * l'interface posée dessus montre une fiche à qualifier. Aucun visage, aucune
 * pièce réelle (RG-BRAND-11, RG-BRAND-12).
 */
export function AmlHero({ locale }: { locale: Locale }) {
  const messages = getMessages(locale);
  const copy = messages.aml;
  const { capture, sample } = copy;

  return (
    <section className="rm-hero rm-product-hero rm-photo-hero">
      <div className="rm-shell">
        <div className="rm-hero-grid">
          <div className="rm-hero-copy">
            <p className="rm-eyebrow">{messages.products.aml.name}</p>
            <h1 className="rm-title" data-size="hero">
              {copy.title}
            </h1>
            <p className="rm-lead" data-size="hero">
              {copy.lead}
            </p>
            <ProductActions messages={messages} />
            <p className="rm-hero-note">{copy.heroNote}</p>
          </div>

          <figure className="rm-stage">
            <div className="rm-stage-photo" data-scene="aml">
              <Image src={lobby} alt="" fill priority sizes="(min-width: 64rem) 52rem, 100vw" />
            </div>

            <div className="rm-stage-panel">
              <div>
                <p className="rm-stage-step">{capture.step}</p>
                <p className="rm-stage-title">{capture.title}</p>
              </div>
              <div className="rm-stage-hit" role="img" aria-label={capture.recordLabel}>
                <p className="rm-stage-hit-mark">{capture.specimen}</p>
                <p className="rm-stage-hit-summary">{sample.summary}</p>
              </div>
              <SignalList
                label={sample.signalsLabel}
                stateLabels={messages.signalStates}
                items={sample.signals.map((signal) => ({
                  name: signal.name,
                  state: signal.state as SignalState,
                }))}
              />
            </div>

            <div className="rm-stage-decision">
              <p className="rm-stage-state">{sample.stateLabel}</p>
              <p className="rm-stage-reason">{capture.decision}</p>
            </div>
          </figure>
        </div>
      </div>
    </section>
  );
}
