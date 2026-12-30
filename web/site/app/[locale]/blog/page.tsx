import type { Metadata } from "next";
import Link from "next/link";
import { Band, BandHead } from "../../../components/band";
import { BlogCard, BlogMeta } from "../../../components/blog";
import { BlogCover } from "../../../components/blog-cover";
import { HomeClose } from "../../../components/home-close";
import { Reveal } from "../../../components/reveal";
import { getPosts, postHref } from "../../../lib/blog";
import { getMessages } from "../../../lib/messages";
import { pageMetadata } from "../../../lib/metadata";
import { resolveLocale, type LocaleParams } from "../../../lib/params";

/*
 * Sommaire du blog.
 *
 * L'ouverture reprend la trame des pages produit : pastille, titre, sous-titre,
 * et l'article à la une dans la colonne de droite. Les autres articles suivent
 * en grille. Pas de pagination ni de filtre : ils n'auraient de sens qu'avec un
 * volume que le blog n'a pas.
 */

export async function generateMetadata({ params }: LocaleParams): Promise<Metadata> {
  const locale = await resolveLocale(params);
  const copy = getMessages(locale).blog;
  return pageMetadata(locale, "blog", copy.metaTitle, copy.metaDescription);
}

export default async function BlogPage({ params }: LocaleParams) {
  const locale = await resolveLocale(params);
  const messages = getMessages(locale);
  const copy = messages.blog;
  const [featured, ...others] = getPosts(locale);

  return (
    <>
      <section className="rm-hero rm-product-hero rm-photo-hero rm-blog-hero" aria-labelledby="blog-title">
        <div className="rm-shell">
          <div className="rm-hero-grid">
            <div className="rm-hero-copy">
              <p className="rm-eyebrow">{copy.eyebrow}</p>
              <h1 id="blog-title" className="rm-title" data-size="hero">
                {copy.title}
              </h1>
              <p className="rm-lead" data-size="hero">
                {copy.lead}
              </p>
            </div>

            <Reveal>
              <article className="rm-blog-featured">
                <BlogCover name={featured.cover} />
                <div className="rm-blog-featured-copy">
                  <p className="rm-blog-category">
                    <span className="rm-blog-flag">{copy.featured}</span>
                    <span className="rm-eyebrow">{featured.category}</span>
                  </p>
                  <h2 className="rm-blog-featured-title">
                    <Link href={postHref(locale, featured.slug)}>{featured.title}</Link>
                  </h2>
                  <p className="rm-lead">{featured.description}</p>
                  <BlogMeta locale={locale} post={featured} labels={copy} />
                  {/* Décoratif : le lien est celui du titre, étiré sur toute la carte. */}
                  <span className="rm-link-action rm-blog-read" aria-hidden="true">
                    {copy.read}
                  </span>
                </div>
              </article>
            </Reveal>
          </div>
        </div>
      </section>

      <Band tone="stone" labelledBy="blog-all">
        <Reveal>
          <BandHead id="blog-all" title={copy.allTitle} />
        </Reveal>
        <ul className="rm-blog-grid">
          {others.map((post, index) => (
            <li key={post.slug}>
              <Reveal delay={(index % 2) * 90}>
                <BlogCard locale={locale} post={post} labels={copy} />
              </Reveal>
            </li>
          ))}
        </ul>
      </Band>

      <HomeClose locale={locale} copy={messages.home} />
    </>
  );
}
