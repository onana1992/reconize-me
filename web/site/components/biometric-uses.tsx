import type { Locale } from "../lib/locales";
import { getMessages } from "../lib/messages";
import { Band, BandHead } from "./band";
import { Glyph, type GlyphName } from "./illustration";
import { Reveal } from "./reveal";

/*
 * Les cas d'usage de l'authentification biométrique.
 *
 * Quatre déclencheurs dans un même panneau : le filet et l'index portent la
 * structure, comme le dossier du parcours juste au-dessus.
 */
export function BiometricUses({ locale }: { locale: Locale }) {
  const { uses } = getMessages(locale).biometric;

  return (
    <Band labelledBy="product-uses">
      <Reveal>
        <BandHead id="product-uses" title={uses.title} lead={uses.lead} />
      </Reveal>
      <Reveal>
        <ol className="rm-occasions">
          {uses.items.map((item, index) => (
            <li key={item.title} className="rm-occasion">
              <div className="rm-occasion-meta">
                <span className="rm-occasion-badge">
                  <Glyph name={item.glyph as GlyphName} />
                </span>
                <p className="rm-occasion-index" aria-hidden="true">
                  {String(index + 1).padStart(2, "0")}
                </p>
              </div>
              <h3>{item.title}</h3>
              <p>{item.body}</p>
            </li>
          ))}
        </ol>
      </Reveal>
    </Band>
  );
}
