/*
 * La gamme, et surtout ce qui est vendable dedans.
 *
 * Un seul endroit décide de la disponibilité d'un produit. Les trois produits
 * sont vendus. Le badge du menu et les cartes lisent ce tableau : une ligne
 * à false les repasse en feuille de route.
 */

import type { RouteKey } from "./routes";

export type ProductKey = "idv" | "biometric" | "aml";

/** L'ordre d'affichage partout : le produit vendable d'abord. */
export const PRODUCT_ORDER: ProductKey[] = ["idv", "biometric", "aml"];

export const PRODUCT_ROUTE: Record<ProductKey, RouteKey> = {
  idv: "identityVerification",
  biometric: "biometricAuthentication",
  aml: "amlScreening",
};

export const PRODUCT_AVAILABLE: Record<ProductKey, boolean> = {
  idv: true,
  biometric: true,
  aml: true,
};

const BY_ROUTE = new Map<RouteKey, ProductKey>(
  PRODUCT_ORDER.map((product) => [PRODUCT_ROUTE[product], product]),
);

export function productForRoute(route: RouteKey): ProductKey | undefined {
  return BY_ROUTE.get(route);
}
