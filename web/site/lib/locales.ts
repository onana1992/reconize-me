/*
 * Langues de la vitrine.
 *
 * Ce module ne dépend d'aucun dictionnaire : il est importé par le middleware,
 * qui tourne sur l'edge runtime. Y ajouter les traductions embarquerait tout le
 * contenu du site dans le bundle du middleware.
 */

export const LOCALES = ["fr", "en"] as const;

export type Locale = (typeof LOCALES)[number];

/** Langue servie pour toute URL sans préfixe (`/` → `/en`). */
export const DEFAULT_LOCALE: Locale = "en";

export const LOCALE_LABELS: Record<Locale, string> = {
  fr: "Français",
  en: "English",
};

export function isLocale(value: string | undefined): value is Locale {
  return value !== undefined && (LOCALES as readonly string[]).includes(value);
}
