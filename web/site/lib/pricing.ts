/*
 * Organization credit is debited when a live result is delivered. Sandbox is free.
 * Identity $0.80 alone, identity with screening $1.30, authentication $0.10,
 * AML screening $0.50. Packs $50 / $100 / $250 / $500.
 */

import type { Locale } from "./locales";

export const PROVISIONAL: boolean = false;

const CURRENCY = "USD";

export const PRICING = {
  identity: {
    /** Prix d'une vérification live seule. Le sandbox est à 0. */
    liveUnit: 0.8,
    withScreening: 1.3,
  },
  authentication: {
    liveUnit: 0.1,
  },
  aml: {
    liveUnit: 0.5,
  },
} as const;

const LOCALE_TAGS: Record<Locale, string> = { fr: "fr-FR", en: "en-GB" };

export function formatMoney(locale: Locale, amount: number): string {
  return new Intl.NumberFormat(LOCALE_TAGS[locale], {
    style: "currency",
    currency: CURRENCY,
    minimumFractionDigits: Number.isInteger(amount) ? 0 : 2,
  }).format(amount);
}

export function formatCount(locale: Locale, value: number): string {
  return new Intl.NumberFormat(LOCALE_TAGS[locale]).format(value);
}
