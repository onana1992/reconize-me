import type { ReactElement } from "react";
import type { BlogCoverName } from "../lib/blog";

/*
 * Couverture d'article.
 *
 * Un panneau d'encre et un dessin au trait, dans le vocabulaire du site : la
 * pièce abstraite, le cadre de capture, la fiche. Aucune photographie, donc
 * aucun visage et aucune personne présentée comme un client (RG-BRAND-11,
 * RG-BRAND-12), et aucune requête d'image (RG-BRAND-13).
 *
 * Le dessin tient dans un `viewBox` de 400 × 240 et reste centré : le panneau
 * peut s'élargir sans le rogner.
 *
 * `aria-hidden` : le titre de l'article porte le sens.
 */

const ART: Record<BlogCoverName, ReactElement> = {
  /* La fiche de décision : une issue, puis ses motifs un par un. */
  reasons: (
    <>
      <rect className="rm-art-panel" x="100" y="36" width="200" height="168" rx="14" />
      <rect className="rm-art-tint" x="120" y="56" width="84" height="24" rx="12" />
      <path className="rm-art-accent" d="M132 68l4 4 7-8" />
      <path className="rm-art-accent" d="M152 68h38" />
      <path d="M120 98h160" />
      <circle className="rm-art-strong" cx="129" cy="122" r="7" />
      <path className="rm-art-strong" d="M125.5 122l2.5 2.5 4.5-5" />
      <path className="rm-art-strong" d="M148 122h104" />
      <circle className="rm-art-strong" cx="129" cy="149" r="7" />
      <path className="rm-art-strong" d="M125.5 149l2.5 2.5 4.5-5" />
      <path className="rm-art-strong" d="M148 149h128" />
      <circle cx="129" cy="176" r="7" />
      <path d="M148 176h76" />
    </>
  ),

  /* La pièce et sa bande de lecture optique, un chiffre de contrôle encadré. */
  mrz: (
    <>
      <rect className="rm-art-panel" x="70" y="36" width="260" height="168" rx="14" />
      <rect x="90" y="56" width="56" height="70" rx="6" />
      <path className="rm-art-strong" d="M164 64h104" />
      <path d="M164 84h72" />
      <path d="M164 104h124" />
      <path d="M164 124h52" />
      <path d="M70 146h260" />
      {/* 28 caractères sur 220 unités : le dixième commence à 160,7. */}
      <rect className="rm-art-tint" x="159" y="173" width="11" height="17" rx="2.5" />
      <text x="90" y="166" textLength="220" lengthAdjust="spacingAndGlyphs">
        {"P<XXXSPECIMEN<<SPECIMEN<<<<<"}
      </text>
      <text x="90" y="186" textLength="220" lengthAdjust="spacingAndGlyphs">
        {"0000000000XXX0000000X0000000"}
      </text>
    </>
  ),

  /* Le cadre de capture et l'ovale de visée : une présence, pas un portrait. */
  presence: (
    <>
      <path d="M104 52V36a12 12 0 0 1 12-12h16" />
      <path d="M268 24h16a12 12 0 0 1 12 12v16" />
      <path d="M296 188v16a12 12 0 0 1-12 12h-16" />
      <path d="M132 216h-16a12 12 0 0 1-12-12v-16" />
      <ellipse className="rm-art-panel rm-art-strong" cx="200" cy="120" rx="46" ry="60" />
      <ellipse
        className="rm-art-accent"
        cx="200"
        cy="120"
        rx="62"
        ry="78"
        pathLength={100}
        strokeDasharray="64 36"
      />
      <path d="M40 104h28" />
      <path d="M40 120h44" />
      <path d="M40 136h20" />
      <path d="M332 104h28" />
      <path d="M316 120h44" />
      <path d="M340 136h20" />
    </>
  ),

  /* Le téléphone, la pièce cadrée, et la reprise de photo. */
  capture: (
    <>
      <rect className="rm-art-panel" x="150" y="28" width="100" height="184" rx="16" />
      <path d="M188 42h24" />
      <rect className="rm-art-strong" x="168" y="88" width="64" height="42" rx="5" />
      <path className="rm-art-strong" d="M176 100h18" />
      <path className="rm-art-strong" d="M176 110h30" />
      <path className="rm-art-accent" d="M160 90v-6a4 4 0 0 1 4-4h6" />
      <path className="rm-art-accent" d="M230 80h6a4 4 0 0 1 4 4v6" />
      <path className="rm-art-accent" d="M240 128v6a4 4 0 0 1-4 4h-6" />
      <path className="rm-art-accent" d="M170 138h-6a4 4 0 0 1-4-4v-6" />
      <circle cx="200" cy="184" r="11" />
      <circle className="rm-art-strong" cx="200" cy="184" r="6" />
      <path className="rm-art-accent" d="M322 120a22 22 0 1 1-6.4-15.6" />
      <path className="rm-art-accent" d="M316.5 91v14h-14" />
      <path d="M58 104h44" />
      <path d="M58 120h28" />
      <path d="M58 136h36" />
    </>
  ),

  /* La pièce redressée, et les zones fixes comparées au gabarit. */
  authenticity: (
    <>
      <rect className="rm-art-panel" x="78" y="42" width="244" height="156" rx="12" />
      <rect className="rm-art-strong" x="98" y="62" width="52" height="64" rx="5" />
      <rect className="rm-art-tint" x="166" y="64" width="72" height="18" rx="3" />
      <path className="rm-art-accent" d="M166 64h72v18h-72z" />
      <path d="M166 98h112" />
      <path d="M166 116h88" />
      <path d="M98 148h184" />
      <rect x="98" y="160" width="40" height="18" rx="3" />
      <rect className="rm-art-accent" x="148" y="160" width="54" height="18" rx="3" />
      <path className="rm-art-accent" d="M292 86l18 18 34-36" />
    </>
  ),

  /* Le téléphone, et les trois relevés qui ne se voient pas sur la photo. */
  device: (
    <>
      <rect className="rm-art-panel" x="148" y="28" width="104" height="184" rx="16" />
      <path d="M186 44h28" />
      <rect x="168" y="68" width="64" height="88" rx="6" />
      <path d="M180 92h40" />
      <path d="M180 108h28" />
      <circle cx="200" cy="184" r="10" />
      <path className="rm-art-accent" d="M72 78h44" />
      <path className="rm-art-accent" d="M72 96h32" />
      <circle className="rm-art-strong" cx="84" cy="132" r="8" />
      <path className="rm-art-strong" d="M80.5 132l2.5 2.5 5-5" />
      <path d="M100 132h28" />
      <circle cx="84" cy="160" r="8" />
      <path d="M100 160h36" />
      <path className="rm-art-accent" d="M284 88h44" />
      <path d="M284 108h32" />
      <path d="M284 128h40" />
      <path className="rm-art-strong" d="M284 156h24" />
    </>
  ),

  /* La référence déjà enrôlée, et la session qui la compare sans pièce. */
  returning: (
    <>
      <rect className="rm-art-panel" x="56" y="52" width="120" height="136" rx="12" />
      <ellipse className="rm-art-strong" cx="116" cy="108" rx="22" ry="28" />
      <path d="M84 158h64" />
      <path className="rm-art-accent" d="M188 120h28" />
      <path className="rm-art-accent" d="M206 110l12 10-12 10" />
      <rect className="rm-art-panel" x="228" y="40" width="116" height="160" rx="16" />
      <ellipse cx="286" cy="108" rx="24" ry="32" />
      <path className="rm-art-accent" d="M262 156l8 8 16-18" />
      <path d="M258 176h56" />
    </>
  ),

  /* Le portrait imprimé sur la pièce, et le visage retenu après le contrôle de présence. */
  portrait: (
    <>
      <rect className="rm-art-panel" x="48" y="48" width="132" height="144" rx="12" />
      <rect className="rm-art-strong" x="68" y="68" width="52" height="64" rx="5" />
      <ellipse cx="94" cy="92" rx="12" ry="15" />
      <path d="M78 118c4-10 28-10 32 0" />
      <path d="M68 148h92" />
      <path d="M68 166h64" />
      <path className="rm-art-accent" d="M196 120h28" />
      <path className="rm-art-accent" d="M214 110l12 10-12 10" />
      <ellipse className="rm-art-panel rm-art-strong" cx="300" cy="120" rx="40" ry="52" />
      <path className="rm-art-accent" d="M276 168l8 8 16-18" />
    </>
  ),

  /* La liste, et la fiche que la loupe isole. */
  screening: (
    <>
      <rect className="rm-art-panel" x="64" y="40" width="204" height="160" rx="14" />
      <rect x="84" y="62" width="10" height="10" rx="2" />
      <path d="M108 67h96" />
      <rect x="84" y="90" width="10" height="10" rx="2" />
      <path d="M108 95h128" />
      <rect className="rm-art-strong" x="84" y="118" width="10" height="10" rx="2" />
      <path className="rm-art-strong" d="M108 123h112" />
      <rect x="84" y="146" width="10" height="10" rx="2" />
      <path d="M108 151h84" />
      <rect x="84" y="174" width="10" height="10" rx="2" />
      <path d="M108 179h120" />
      <circle className="rm-art-tint" cx="262" cy="123" r="34" />
      <path className="rm-art-accent" d="M286 147l30 30" />
    </>
  ),
};

export function BlogCover({ name, wide = false }: { name: BlogCoverName; wide?: boolean }) {
  return (
    <div className="rm-blog-cover" data-wide={wide ? "true" : undefined} aria-hidden="true">
      <svg className="rm-blog-art" viewBox="0 0 400 240" focusable="false">
        {ART[name]}
      </svg>
    </div>
  );
}
