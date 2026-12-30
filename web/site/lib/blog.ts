/*
 * Blog.
 *
 * Les articles ne vivent pas dans les dictionnaires : un texte long, structuré
 * en blocs, se relit mal dans un JSON, et `check-messages.mjs` n'a rien à y
 * vérifier. Ils sont dans `content/blog/`, un module par langue.
 *
 * Ce fichier porte ce qui est commun aux deux langues (adresse, couverture,
 * date, produit lié) et le type du contenu. `BlogContent` est indexé par
 * `BlogSlug` : un article oublié dans une langue casse le typecheck.
 *
 * Les adresses sont les mêmes dans les deux langues, comme le reste du site
 * (voir `lib/routes.ts`) : la bascule de langue garde le lecteur sur l'article.
 */

import { posts as en } from "../content/blog/en";
import { posts as fr } from "../content/blog/fr";
import type { Locale } from "./locales";
import { href, type RouteKey } from "./routes";

export type BlogCoverName =
  | "reasons"
  | "mrz"
  | "presence"
  | "capture"
  | "screening"
  | "authenticity"
  | "device"
  | "returning"
  | "portrait";

type BlogPostMeta = {
  slug: string;
  cover: BlogCoverName;
  /** Date de publication, ISO (AAAA-MM-JJ). */
  published: string;
  /** Page produit vers laquelle l'article renvoie en fin de lecture. */
  product: RouteKey;
};

/** L'ordre de la liste est l'ordre d'affichage ; le premier est mis à la une. */
export const BLOG_POSTS = [
  {
    slug: "decisions-with-reasons",
    cover: "reasons",
    published: "2026-12-29",
    product: "identityVerification",
  },
  {
    slug: "reading-the-mrz",
    cover: "mrz",
    published: "2026-12-29",
    product: "identityVerification",
  },
  {
    slug: "liveness-beyond-the-selfie",
    cover: "presence",
    published: "2026-12-29",
    product: "biometricAuthentication",
  },
  {
    slug: "capture-quality-and-drop-off",
    cover: "capture",
    published: "2026-12-29",
    product: "identityVerification",
  },
  {
    slug: "aml-screening-false-positives",
    cover: "screening",
    published: "2026-12-29",
    product: "amlScreening",
  },
  {
    slug: "readable-is-not-authentic",
    cover: "authenticity",
    published: "2026-12-29",
    product: "identityVerification",
  },
  {
    slug: "the-device-behind-the-photo",
    cover: "device",
    published: "2026-12-29",
    product: "identityVerification",
  },
  {
    slug: "recognise-without-asking-again",
    cover: "returning",
    published: "2026-12-29",
    product: "biometricAuthentication",
  },
  {
    slug: "the-portrait-on-the-document",
    cover: "portrait",
    published: "2026-12-29",
    product: "identityVerification",
  },
] as const satisfies readonly BlogPostMeta[];

export type BlogSlug = (typeof BLOG_POSTS)[number]["slug"];

/*
 * Blocs d'un article. Le texte accepte deux marques en ligne, et seulement
 * deux : `code` entre accents graves, **gras** entre doubles astérisques.
 */
export type BlogBlock =
  | { type: "p"; text: string }
  | { type: "list"; ordered?: boolean; items: string[] }
  /** Liste numérotée dont chaque entrée a un titre. */
  | { type: "steps"; items: { title: string; text: string }[] }
  /** Idée à retenir, mise en exergue. Ce n'est pas la citation d'un tiers. */
  | { type: "highlight"; text: string }
  | { type: "note"; title: string; text: string }
  | { type: "table"; caption: string; columns: string[]; rows: string[][]; dense?: boolean }
  /** Extrait à chasse fixe : un spécimen, jamais une pièce réelle. */
  | { type: "specimen"; label: string; lines: string[]; caption: string };

export type BlogSection = {
  /** Ancre de la section, identique dans les deux langues. */
  id: string;
  title: string;
  blocks: BlogBlock[];
};

export type BlogPostCopy = {
  category: string;
  title: string;
  /** Sert de chapeau, d'extrait dans la liste et de description SEO. */
  description: string;
  takeaways: string[];
  sections: BlogSection[];
};

export type BlogContent = Record<BlogSlug, BlogPostCopy>;

export type BlogPost = BlogPostMeta & BlogPostCopy & { slug: BlogSlug; minutes: number };

const CONTENT: Record<Locale, BlogContent> = { fr, en };

/** Vitesse de lecture retenue pour un texte technique, en mots par minute. */
const WORDS_PER_MINUTE = 220;

function blockText(block: BlogBlock): string[] {
  switch (block.type) {
    case "p":
    case "highlight":
      return [block.text];
    case "list":
      return block.items;
    case "steps":
      return block.items.flatMap((item) => [item.title, item.text]);
    case "note":
      return [block.title, block.text];
    case "table":
      return [...block.columns, ...block.rows.flat()];
    case "specimen":
      return [block.caption];
  }
}

/** Le temps de lecture est compté sur le texte, pas déclaré à la main. */
function readingMinutes(copy: BlogPostCopy): number {
  const text = [
    copy.title,
    copy.description,
    ...copy.takeaways,
    ...copy.sections.flatMap((section) => [section.title, ...section.blocks.flatMap(blockText)]),
  ].join(" ");
  const words = text.split(/\s+/).filter(Boolean).length;
  return Math.max(1, Math.round(words / WORDS_PER_MINUTE));
}

export function getPosts(locale: Locale): BlogPost[] {
  return BLOG_POSTS.map((meta) => {
    const copy = CONTENT[locale][meta.slug];
    return { ...meta, ...copy, minutes: readingMinutes(copy) };
  });
}

export function getPost(locale: Locale, slug: string): BlogPost | undefined {
  return getPosts(locale).find((post) => post.slug === slug);
}

export function postHref(locale: Locale, slug: BlogSlug): string {
  return `${href(locale, "blog")}/${slug}`;
}

const DATE_LOCALES: Record<Locale, string> = { fr: "fr-FR", en: "en-GB" };

/** La date est lue en UTC : elle ne doit pas changer de jour selon le serveur. */
export function formatPostDate(locale: Locale, published: string): string {
  return new Intl.DateTimeFormat(DATE_LOCALES[locale], { dateStyle: "long", timeZone: "UTC" }).format(
    new Date(`${published}T00:00:00Z`),
  );
}
