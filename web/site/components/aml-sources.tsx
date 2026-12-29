import type { Locale } from "../lib/locales";
import { getMessages } from "../lib/messages";
import { Band, BandHead } from "./band";
import { Glyph, type GlyphName } from "./illustration";
import { Reveal } from "./reveal";

/*
 * Les sources du criblage : quatre familles dans un même panneau clair.
 * Les noms de listes sont groupés, pour qu'on les lise comme un catalogue.
 */
export function AmlSources({ locale }: { locale: Locale }) {
  const { sources } = getMessages(locale).aml;

  return (
    <Band tone="stone" labelledBy="product-sources">
      <Reveal>
        <BandHead id="product-sources" title={sources.title} lead={sources.lead} />
      </Reveal>
      <Reveal>
        <div className="rm-atlas">
          <ol className="rm-atlas-families">
            {sources.families.map((family) => (
              <li key={family.title} className="rm-atlas-family">
                <div className="rm-atlas-title">
                  <Glyph name={family.glyph as GlyphName} />
                  <h3>{family.title}</h3>
                </div>
                <p>{family.body}</p>
                <ul className="rm-atlas-lists" aria-label={family.title}>
                  {family.lists.map((list) => (
                    <li key={list}>{list}</li>
                  ))}
                </ul>
              </li>
            ))}
          </ol>
        </div>
      </Reveal>
    </Band>
  );
}
