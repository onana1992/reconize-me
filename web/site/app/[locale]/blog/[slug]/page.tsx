import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Band, BandHead } from "../../../../components/band";
import { BlogBody, BlogCard, BlogMeta } from "../../../../components/blog";
import { BlogCover } from "../../../../components/blog-cover";
import { DocsToc } from "../../../../components/docs-toc";
import { HomeClose } from "../../../../components/home-close";
import { BLOG_POSTS, getPost, getPosts, postHref, type BlogSlug } from "../../../../lib/blog";
import type { Locale } from "../../../../lib/locales";
import { getMessages } from "../../../../lib/messages";
import { localizedMetadata } from "../../../../lib/metadata";
import { resolveLocale } from "../../../../lib/params";
import { href } from "../../../../lib/routes";

/*
 * Un article.
 *
 * L'ouverture reprend la trame produit : pastille, titre, sous-titre, et la
 * couverture dans la colonne de droite. Le texte suit, avec le sommaire
 * collant à droite. Sur téléphone, le sommaire passe au-dessus du texte.
 */

type PostParams = { params: Promise<{ locale: string; slug: string }> };

/** Combien d'autres articles proposer en fin de lecture. */
const MORE_COUNT = 2;

export function generateStaticParams() {
  return BLOG_POSTS.map((post) => ({ slug: post.slug }));
}

/** Hors des articles connus, 404 : pas de rendu à la demande. */
export const dynamicParams = false;

export async function generateMetadata({ params }: PostParams): Promise<Metadata> {
  const locale = await resolveLocale(params);
  const { slug } = await params;
  const post = getPost(locale, slug);
  if (!post) {
    return {};
  }
  return localizedMetadata(
    locale,
    (other: Locale) => postHref(other, post.slug as BlogSlug),
    post.title,
    post.description,
    { publishedTime: post.published },
  );
}

export default async function BlogPostPage({ params }: PostParams) {
  const locale = await resolveLocale(params);
  const { slug } = await params;
  const post = getPost(locale, slug);
  if (!post) {
    notFound();
  }

  const messages = getMessages(locale);
  const copy = messages.blog;

  /* Les suivants dans l'ordre de publication, en bouclant sur le premier. */
  const posts = getPosts(locale);
  const position = posts.findIndex((candidate) => candidate.slug === post.slug);
  const more = Array.from({ length: MORE_COUNT }, (_, offset) => posts[(position + 1 + offset) % posts.length]);

  return (
    <>
      <section className="rm-hero rm-product-hero rm-photo-hero rm-blog-hero" aria-labelledby="post-title">
        <div className="rm-shell">
          <Link className="rm-post-back" href={href(locale, "blog")}>
            {copy.back}
          </Link>

          <div className="rm-hero-grid">
            <header className="rm-hero-copy rm-post-head">
              <p className="rm-eyebrow">{post.category}</p>
              <h1 id="post-title" className="rm-title" data-size="hero">
                {post.title}
              </h1>
              <p className="rm-lead" data-size="hero">
                {post.description}
              </p>
              <BlogMeta locale={locale} post={post} labels={copy} />
            </header>

            <BlogCover name={post.cover} />
          </div>
        </div>
      </section>

      <Band labelledBy="post-title">
        <article>
          <div className="rm-post-layout">
            <DocsToc
              label={copy.toc}
              items={post.sections.map((section) => ({ id: section.id, title: section.title }))}
            />

            <div>
              <BlogBody post={post} labels={copy} />

              <footer className="rm-post-foot">
                <p>{copy.productLabel}</p>
                <Link className="rm-link-action" href={href(locale, post.product)}>
                  {messages.nav[post.product]}
                </Link>
              </footer>
            </div>
          </div>
        </article>
      </Band>

      <Band tone="stone" labelledBy="post-more">
        <BandHead id="post-more" title={copy.moreTitle} />
        <ul className="rm-blog-grid">
          {more.map((other) => (
            <li key={other.slug}>
              <BlogCard locale={locale} post={other} labels={copy} />
            </li>
          ))}
        </ul>
      </Band>

      <HomeClose locale={locale} copy={messages.home} />
    </>
  );
}
