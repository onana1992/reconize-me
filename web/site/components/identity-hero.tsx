import Image from "next/image";
import type { Locale } from "../lib/locales";
import { getMessages } from "../lib/messages";
import presence from "../public/media/close-presence.jpg";
import { ProductActions } from "./product-page";
import { CaptureFrame, SignalList, type SignalState } from "./proof";

/*
 * Ouverture de la page Vérification d'identité.
 *
 * La photographie donne la situation, l'interface posée dessus montre le
 * produit : l'écran de capture (textes repris du parcours réel), les contrôles,
 * puis la décision. La mire cadre la pièce, jamais la personne : le visage
 * reste décoratif et n'est pas présenté comme un client vérifié (RG-BRAND-11).
 */
export function IdentityHero({ locale }: { locale: Locale }) {
  const messages = getMessages(locale);
  const copy = messages.idv;
  const { capture, sample } = copy;

  return (
    <section className="rm-hero rm-product-hero rm-photo-hero">
      <div className="rm-shell">
        <div className="rm-hero-grid">
          <div className="rm-hero-copy">
            <p className="rm-eyebrow">{messages.products.idv.name}</p>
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
            <div className="rm-stage-photo">
              <Image src={presence} alt="" fill priority sizes="(min-width: 64rem) 52rem, 100vw" />
            </div>

            <div className="rm-stage-panel">
              <div>
                <p className="rm-stage-step">{capture.step}</p>
                <p className="rm-stage-title">{capture.title}</p>
              </div>
              <CaptureFrame>
                <div className="rm-stage-doc" role="img" aria-label={capture.documentLabel}>
                  <div className="rm-doc-portrait" />
                  <div className="rm-doc-fields">
                    <span className="rm-doc-line" data-width="wide" />
                    <span className="rm-doc-line" data-width="mid" />
                    <span className="rm-doc-line" data-width="short" />
                  </div>
                  <span className="rm-doc-scan" />
                </div>
              </CaptureFrame>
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
