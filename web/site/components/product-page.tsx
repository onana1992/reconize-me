import Image, { type StaticImageData } from "next/image";
import Link from "next/link";
import type { ReactNode } from "react";
import type { Locale } from "../lib/locales";
import { getMessages, type Messages } from "../lib/messages";
import { href, type RouteKey } from "../lib/routes";
import { CONTACT_EMAIL, SIGNUP_URL } from "../lib/site-config";
import presence from "../public/media/close-presence.jpg";
import { Band, BandHead } from "./band";
import { Glyph, type GlyphName } from "./illustration";
import { SignalList, Verdict, type SignalState, type VerdictState } from "./proof";
import { Reveal } from "./reveal";

/*
 * Page d'un produit.
 *
 * Les trois produits partagent la même trame, et le contenu vient entièrement
 * des dictionnaires. Chaque affirmation y décrit un comportement de l'API :
 * une promesse qui n'a pas de code derrière elle n'a pas sa place ici.
 *
 * Le second bouton ouvre un courriel, et non `/contact` ou `/docs` : ces pages
 * ne sont pas servies.
 */

/** `capture` ne sert qu'à l'ouverture propre à la vérification d'identité. */
export type ProductCopy = Omit<Messages["idv"], "capture" | "steps" | "heroNote" | "checks"> & {
  sample: { caption?: string };
  heroNote?: string;
  /** Contrôles, facultatifs. */
  checks?: Messages["idv"]["checks"];
  /** Section d'enjeux, facultative. */
  stakes?: {
    title: string;
    lead: string;
    items: { title: string; body: string }[];
  };
  /** Absent quand la page fournit son propre `journey`. */
  steps?: {
    title: string;
    lead: string;
    proofLabel: string;
    items: { title: string; body: string; proof: string }[];
  };
  /** Absent quand la page fournit son propre `close`. */
  closing?: { title: string; body: string };
  /** Réglages, facultatifs. */
  settings?: {
    title: string;
    lead: string;
    columns: { setting: string; effect: string };
    rows: { setting: string; effect: string }[];
  };
  /** Cas d'usage, facultatifs. */
  uses?: {
    title: string;
    lead: string;
    items: { title: string; body: string }[];
  };
  /** Confiance et données, facultatifs. */
  trust?: {
    title: string;
    lead: string;
    items: { title: string; body: string }[];
  };
  /** Intégration, facultative. */
  integration?: {
    title: string;
    lead: string;
    items: { glyph: string; title: string; body: string }[];
    columns: { call: string; role: string };
    rows: { call: string; role: string }[];
  };
  /** Issues de la décision, facultatives. */
  outcomes?: {
    title: string;
    lead: string;
    items: { state: string; label: string; title: string; body: string }[];
    note: string;
  };
};

export function ProductPage({
  locale,
  name,
  copy,
  photo,
  hero,
  journey,
  inspection,
  usesSection,
  close,
}: {
  locale: Locale;
  name: string;
  copy: ProductCopy;
  /** Photographie des cas d'usage. Décorative, sans visage (RG-BRAND-12). */
  photo?: StaticImageData;
  /** Ouverture propre au produit. Sans elle, le hero sur encre. */
  hero?: ReactNode;
  /** Parcours propre au produit. Sans lui, l'échelle d'étapes de `copy.steps`. */
  journey?: ReactNode;
  /** Contrôles propres au produit. Sans eux, la grille de `copy.checks`. */
  inspection?: ReactNode;
  /** Cas d'usage propres au produit. Sans eux, la liste de `copy.uses`. */
  usesSection?: ReactNode;
  /** Fermeture propre au produit. Sans elle, la carte de `copy.closing`. */
  close?: ReactNode;
}) {
  const messages = getMessages(locale);
  const { sample, stakes, steps, checks, outcomes, settings, uses, trust, integration, faq, closing } = copy;

  return (
    <>
      {hero ?? (
        <section className="rm-hero rm-product-hero" data-tone="ink">
          <div className="rm-shell">
            <div className="rm-hero-grid">
              <div className="rm-hero-copy">
                <p className="rm-eyebrow">{name}</p>
                <h1 className="rm-title" data-size="hero">
                  {copy.title}
                </h1>
                <p className="rm-lead" data-size="hero">
                  {copy.lead}
                </p>
                <ProductActions messages={messages} />
                {copy.heroNote ? <p className="rm-hero-note">{copy.heroNote}</p> : null}
              </div>

              <figure className="rm-product-sample">
                <Verdict
                  state={sample.state as VerdictState}
                  stateLabel={sample.stateLabel}
                  title={sample.title}
                  titleAs="p"
                  summary={sample.summary}
                >
                  <SignalList
                    label={sample.signalsLabel}
                    stateLabels={messages.signalStates}
                    items={sample.signals.map((signal) => ({
                      name: signal.name,
                      state: signal.state as SignalState,
                    }))}
                  />
                </Verdict>
                {sample.caption ? <figcaption>{sample.caption}</figcaption> : null}
              </figure>
            </div>
          </div>
        </section>
      )}

      {stakes ? (
        <Band labelledBy="product-stakes">
          <Reveal>
            <BandHead id="product-stakes" title={stakes.title} lead={stakes.lead} />
          </Reveal>
          <ul className="rm-product-points">
            {stakes.items.map((item) => (
              <li key={item.title}>
                <h3>{item.title}</h3>
                <p>{item.body}</p>
              </li>
            ))}
          </ul>
        </Band>
      ) : null}

      {journey ??
        (steps ? (
          <Band tone="stone" labelledBy="product-steps">
            <Reveal>
              <BandHead id="product-steps" title={steps.title} lead={steps.lead} />
            </Reveal>
            <ol className="rm-ladder">
              {steps.items.map((step) => (
                <li key={step.title} className="rm-rung">
                  <h3>{step.title}</h3>
                  <div className="rm-rung-body">
                    <p>{step.body}</p>
                    <p className="rm-product-proof">
                      <strong>{steps.proofLabel}</strong>
                      {locale === "fr" ? " : " : ": "}
                      {step.proof}
                    </p>
                  </div>
                </li>
              ))}
            </ol>
          </Band>
        ) : null)}

      {inspection ??
        (checks ? (
          <Band labelledBy="product-checks">
            <Reveal>
              <BandHead id="product-checks" title={checks.title} lead={checks.lead} />
            </Reveal>
            <LayerGrid items={checks.items} columns={3} />
          </Band>
        ) : null)}

      {outcomes ? (
        <Band tone="stone" labelledBy="product-outcomes">
          <Reveal>
            <BandHead id="product-outcomes" title={outcomes.title} lead={outcomes.lead} />
          </Reveal>
          <div className="rm-verdicts">
            {outcomes.items.map((outcome) => (
              <Verdict
                key={outcome.label}
                state={outcome.state as VerdictState}
                stateLabel={outcome.label}
                title={outcome.title}
                summary={outcome.body}
              />
            ))}
          </div>
          <p className="rm-product-note">{outcomes.note}</p>
        </Band>
      ) : null}

      {settings ? (
        <Band labelledBy="product-settings">
          <div className="rm-split" data-ratio="5-7">
            <BandHead id="product-settings" title={settings.title} lead={settings.lead} />
            <div className="rm-table-wrap">
              <table className="rm-table" aria-labelledby="product-settings">
                <thead>
                  <tr>
                    <th scope="col">{settings.columns.setting}</th>
                    <th scope="col">{settings.columns.effect}</th>
                  </tr>
                </thead>
                <tbody>
                  {settings.rows.map((row) => (
                    <tr key={row.setting}>
                      <th scope="row">{row.setting}</th>
                      <td>{row.effect}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </Band>
      ) : null}

      {trust ? (
        <Band tone="ink" labelledBy="product-trust">
          <Reveal>
            <BandHead id="product-trust" title={trust.title} lead={trust.lead} />
          </Reveal>
          <ul className="rm-facts">
            {trust.items.map((item) => (
              <li key={item.title} className="rm-fact">
                <h3>{item.title}</h3>
                <p>{item.body}</p>
              </li>
            ))}
          </ul>
        </Band>
      ) : null}

      {usesSection ??
        (uses ? (
          <Band labelledBy="product-uses">
            <Reveal>
              <BandHead id="product-uses" title={uses.title} lead={uses.lead} />
            </Reveal>
            {photo ? (
              <div className="rm-split rm-product-uses" data-ratio="6-6">
                <div className="rm-media" data-ratio="wide">
                  <Image src={photo} alt="" fill sizes="(min-width: 62rem) 36rem, 100vw" className="rm-media-image" />
                </div>
                <ul className="rm-product-list">
                  {uses.items.map((item) => (
                    <li key={item.title}>
                      <h3>{item.title}</h3>
                      <p>{item.body}</p>
                    </li>
                  ))}
                </ul>
              </div>
            ) : (
              <ul className="rm-product-list" data-columns="2">
                {uses.items.map((item) => (
                  <li key={item.title}>
                    <h3>{item.title}</h3>
                    <p>{item.body}</p>
                  </li>
                ))}
              </ul>
            )}
          </Band>
        ) : null)}

      {integration ? (
        <Band tone="stone" labelledBy="product-integration">
          <Reveal>
            <BandHead id="product-integration" title={integration.title} lead={integration.lead} />
          </Reveal>
          <LayerGrid items={integration.items} columns={4} />
          <div className="rm-table-wrap rm-product-calls">
            <table className="rm-table" aria-labelledby="product-integration">
              <thead>
                <tr>
                  <th scope="col">{integration.columns.call}</th>
                  <th scope="col">{integration.columns.role}</th>
                </tr>
              </thead>
              <tbody>
                {integration.rows.map((row) => (
                  <tr key={row.call}>
                    <th scope="row">
                      <code>{row.call}</code>
                    </th>
                    <td>{row.role}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Band>
      ) : null}

      <Band labelledBy="product-faq">
        <div className="rm-split" data-ratio="4-8" data-sticky="true">
          <BandHead id="product-faq" title={faq.title} />
          <dl className="rm-qa">
            {faq.items.map((item) => (
              <div key={item.term}>
                <dt>{item.term}</dt>
                <dd>
                  {item.detail}
                  {"linkLabel" in item && "linkRoute" in item && item.linkLabel && item.linkRoute ? (
                    <>
                      {" "}
                      <Link href={href(locale, item.linkRoute as RouteKey)}>{item.linkLabel}</Link>
                    </>
                  ) : null}
                </dd>
              </div>
            ))}
          </dl>
        </div>
      </Band>

      {close ??
        (closing ? (
          <Band labelledBy="product-close" className="rm-close-band rm-product-close">
            <Reveal>
              <div className="rm-close">
                <div className="rm-close-copy">
                  <h2 id="product-close" className="rm-title" data-size="sub">
                    {closing.title}
                  </h2>
                  <p className="rm-product-close-body">{closing.body}</p>
                  <ProductActions messages={messages} />
                </div>
                <div className="rm-close-media">
                  <Image src={presence} alt="" fill sizes="(min-width: 62rem) 34rem, 100vw" />
                </div>
              </div>
            </Reveal>
          </Band>
        ) : null)}
    </>
  );
}

export function ProductActions({ messages }: { messages: Messages }) {
  return (
    <div className="rm-actions">
      <a className="rm-button" href={SIGNUP_URL}>
        {messages.actions.signup}
      </a>
      <a className="rm-button" data-variant="secondary" href={`mailto:${CONTACT_EMAIL}`}>
        {messages.actions.contact}
      </a>
    </div>
  );
}

function LayerGrid({
  items,
  columns,
}: {
  items: { glyph: string; title: string; body: string }[];
  columns: 3 | 4;
}) {
  return (
    <ul className="rm-layers rm-product-layers" data-columns={columns}>
      {items.map((item) => (
        <li key={item.title} className="rm-layer">
          <h3>
            <Glyph name={item.glyph as GlyphName} />
            {item.title}
          </h3>
          <p>{item.body}</p>
        </li>
      ))}
    </ul>
  );
}
