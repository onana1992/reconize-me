import type { MetadataRoute } from "next";
import { BLOG_POSTS, postHref } from "../lib/blog";
import { DEFAULT_LOCALE, LOCALES } from "../lib/locales";
import { SITEMAP_PRIORITY, href } from "../lib/routes";
import { SITE_URL } from "../lib/site-config";

export const dynamic = "force-static";

/*
 * Le sitemap ne porte que les pages servies : l'accueil, les trois produits,
 * la documentation, la liste des pièces, le blog et les documents légaux.
 */
const SERVED = [
  "home",
  "identityVerification",
  "biometricAuthentication",
  "amlScreening",
  "docs",
  "supportedDocuments",
  "blog",
  "terms",
  "privacy",
  "dpa",
  "retention",
] as const;

export default function sitemap(): MetadataRoute.Sitemap {
  const absolute = (path: string) => new URL(path, SITE_URL).toString();
  const languages = (pathFor: (locale: (typeof LOCALES)[number]) => string) => ({
    ...Object.fromEntries(LOCALES.map((other) => [other, absolute(pathFor(other))])),
    "x-default": absolute(pathFor(DEFAULT_LOCALE)),
  });

  return LOCALES.flatMap((locale) => [
    ...SERVED.map((key) => ({
      url: absolute(href(locale, key)),
      priority: SITEMAP_PRIORITY[key],
      alternates: { languages: languages((other) => href(other, key)) },
    })),
    ...BLOG_POSTS.map((post) => ({
      url: absolute(postHref(locale, post.slug)),
      lastModified: new Date(`${post.published}T00:00:00Z`),
      priority: 0.5,
      alternates: { languages: languages((other) => postHref(other, post.slug)) },
    })),
  ]);
}
