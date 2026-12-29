import type { Locale } from "../lib/locales";
import { getMessages } from "../lib/messages";
import { Band, BandHead } from "./band";
import { Glyph, type GlyphName } from "./illustration";
import { CaptureFrame } from "./proof";
import { Reveal } from "./reveal";

/*
 * Les catégories du criblage : une fiche fictive au centre, les recherches
 * autour, et la liste détaillée à côté.
 */
export function AmlChecks({ locale }: { locale: Locale }) {
  const { checks, specimen } = getMessages(locale).aml;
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
              <div className="rm-probe-hit" role="img" aria-label={specimen.label}>
                <p className="rm-probe-hit-mark">{specimen.mark}</p>
                <p className="rm-probe-hit-state">{specimen.state}</p>
                <ul>
                  {specimen.traits.map((trait) => (
                    <li key={trait}>{trait}</li>
                  ))}
                </ul>
              </div>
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
