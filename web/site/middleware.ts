/*
 * Préfixe de langue.
 *
 * Toutes les pages vivent sous un préfixe (`/en/...`, `/fr/...`) : une URL est
 * donc toujours explicite, et le SSG produit les deux versions. Une adresse
 * sans préfixe part vers la langue par défaut, sans lire `Accept-Language` —
 * sinon un navigateur en français atterrit sur `/fr` alors que l'anglais est
 * le défaut.
 */

import { NextResponse, type NextRequest } from "next/server";
import { DEFAULT_LOCALE, isLocale } from "./lib/locales";

/*
 * Fichiers servis à la racine : ils n'ont pas de langue.
 *
 * `/media/` en fait partie, et l'oubli coûte cher : sans lui, une image du
 * dossier `public` est redirigée vers `/fr/media/...`, qui n'existe pas. Le
 * navigateur ne montre rien et l'optimiseur d'images répond 400 — on croit à
 * un problème de mise en page alors que le fichier n'a jamais été servi.
 */
const UNPREFIXED =
  /^\/(?:media\/|email\/|opengraph-image|icon|apple-icon|robots\.txt|sitemap\.xml|favicon\.ico)/;

export function middleware(request: NextRequest) {
  const { pathname } = request.nextUrl;

  if (UNPREFIXED.test(pathname)) {
    return NextResponse.next();
  }

  if (isLocale(pathname.split("/")[1])) {
    return NextResponse.next();
  }

  const target = request.nextUrl.clone();
  target.pathname = pathname === "/" ? `/${DEFAULT_LOCALE}` : `/${DEFAULT_LOCALE}${pathname}`;
  return NextResponse.redirect(target);
}

export const config = {
  matcher: ["/((?!_next/).*)"],
};
