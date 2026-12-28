import type { Locale } from "../lib/locales";
import { getMessages } from "../lib/messages";
import { Band, BandHead } from "./band";
import { Glyph, type GlyphName } from "./illustration";
import { AbstractDocument, CaptureFrame } from "./proof";
import { Reveal } from "./reveal";

/*
 * Les contrôles du moteur : un spécimen au centre, les six contrôles autour,
 * et la liste détaillée à côté. Le dessin est masqué aux lecteurs d'écran,
 * la liste dit tout.
 */
export function IdentityChecks({ locale }: { locale: Locale }) {
  const messages = getMessages(locale);
  const { checks, capture } = messages.idv;
  const { journeyDocKind, journeyFieldsLabel } = messages.home;
  const marks = checks.items;

  return (
    <Band labelledBy="product-checks">
      <Reveal>
        <BandHead id="product-checks" title={checks.title} lead={checks.lead} />
      </Reveal>
      <div className="rm-probe">
        <div className="rm-probe-art" aria-hidden="true">
          <div className="rm-probe-scene">
            <ul className="rm-probe-marks">
              {marks.slice(0, 3).map((item) => (
                <li key={item.title} className="rm-probe-mark">
                  <Glyph name={item.glyph as GlyphName} />
                  <span>{item.title}</span>
                </li>
              ))}
            </ul>
            <CaptureFrame>
              <AbstractDocument
                kind={journeyDocKind}
                label={capture.documentLabel}
                fieldsLabel={journeyFieldsLabel}
              />
            </CaptureFrame>
            <ul className="rm-probe-marks">
              {marks.slice(3).map((item) => (
                <li key={item.title} className="rm-probe-mark">
                  <Glyph name={item.glyph as GlyphName} />
                  <span>{item.title}</span>
                </li>
              ))}
            </ul>
          </div>
        </div>
        <ul className="rm-probe-list">
          {checks.items.map((item) => (
            <li key={item.title}>
              <Glyph name={item.glyph as GlyphName} />
              <div>
                <h3>{item.title}</h3>
                <p>{item.body}</p>
              </div>
            </li>
          ))}
        </ul>
      </div>
    </Band>
  );
}
