/*
 * Métadonnées et SEO (CDC §8.4).
 *
 * Chaque page déclare son titre et sa description ; le reste — canonique,
 * `hreflang`, Open Graph — est dérivé de la route et de la langue pour qu'aucune
 * page ne puisse l'oublier.
 */

import type { Metadata } from "next";
import ogImage from "@/brand/assets/logo/og-1200x630.png";
import { DEFAULT_LOCALE, LOCALES, type Locale } from "./locales";
import { getMessages } from "./messages";
import { href, type RouteKey } from "./routes";
import { SITE_URL } from "./site-config";

const OG_LOCALES: Record<Locale, string> = { fr: "fr_FR", en: "en_GB" };

export function pageMetadata(locale: Locale, route: RouteKey, title: string, description: string): Metadata {
  return localizedMetadata(locale, (other) => href(other, route), title, description);
}

/**
 * Même dérivation pour une adresse qui n'est pas une entrée de `ROUTES` — un
 * article de blog. `pathFor` rend le chemin de la page dans une langue donnée.
 * `article` fait passer Open Graph du type `website` au type `article`.
 */
export function localizedMetadata(
  locale: Locale,
  pathFor: (locale: Locale) => string,
  title: string,
  description: string,
  article?: { publishedTime: string },
): Metadata {
  const messages = getMessages(locale);
  const path = pathFor(locale);
  const shared = {
    siteName: messages.meta.siteName,
    locale: OG_LOCALES[locale],
    alternateLocale: LOCALES.filter((other) => other !== locale).map((other) => OG_LOCALES[other]),
    url: path,
    title,
    description,
    images: [{ url: ogImage.src, width: ogImage.width, height: ogImage.height, alt: messages.meta.siteName }],
  };

  return {
    title,
    description,
    alternates: {
      canonical: path,
      languages: {
        ...Object.fromEntries(LOCALES.map((other) => [other, pathFor(other)])),
        "x-default": pathFor(DEFAULT_LOCALE),
      },
    },
    openGraph: article
      ? { type: "article", publishedTime: article.publishedTime, ...shared }
      : { type: "website", ...shared },
    twitter: {
      card: "summary_large_image",
      title,
      description,
      images: [ogImage.src],
    },
  };
}

/** Racine des métadonnées : sans elle, les URL relatives ne sont pas absolues en OG. */
export const metadataBase = new URL(SITE_URL);
