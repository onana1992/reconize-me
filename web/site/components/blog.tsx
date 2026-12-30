import Link from "next/link";
import type { ReactNode } from "react";
import { formatPostDate, postHref, type BlogBlock, type BlogPost } from "../lib/blog";
import type { Locale } from "../lib/locales";
import type { Messages } from "../lib/messages";
import { BlogCover } from "./blog-cover";

/*
 * Briques du blog : la ligne de date, la carte d'article et le corps de texte.
 *
 * Le corps est rendu à partir de blocs typés (`lib/blog.ts`), pas d'un HTML
 * libre : chaque article garde la même voix typographique, et rien de ce qui
 * est écrit dans un article ne peut casser la mise en page.
 */

type BlogLabels = Messages["blog"];

export function BlogMeta({ locale, post, labels }: { locale: Locale; post: BlogPost; labels: BlogLabels }) {
  return (
    <p className="rm-blog-meta">
      <time dateTime={post.published}>{formatPostDate(locale, post.published)}</time>
      <span aria-hidden="true">·</span>
      <span>{labels.minutes.replace("{minutes}", String(post.minutes))}</span>
    </p>
  );
}

/*
 * Carte d'article. Toute la carte est cliquable, mais il n'y a qu'un seul lien,
 * celui du titre, étiré sur la carte en CSS : un lecteur d'écran n'entend pas
 * trois fois la même destination.
 */
export function BlogCard({
  locale,
  post,
  labels,
  as: Heading = "h3",
}: {
  locale: Locale;
  post: BlogPost;
  labels: BlogLabels;
  as?: "h2" | "h3";
}) {
  return (
    <article className="rm-blog-card">
      <BlogCover name={post.cover} />
      <div className="rm-blog-card-copy">
        <p className="rm-eyebrow">{post.category}</p>
        <Heading className="rm-blog-card-title">
          <Link href={postHref(locale, post.slug)}>{post.title}</Link>
        </Heading>
        <p className="rm-lead">{post.description}</p>
        <BlogMeta locale={locale} post={post} labels={labels} />
      </div>
    </article>
  );
}

/* `code` entre accents graves, **gras** entre doubles astérisques. Rien d'autre. */
const INLINE = /(`[^`]+`|\*\*[^*]+\*\*)/g;

function Inline({ text }: { text: string }): ReactNode {
  return text.split(INLINE).map((part, index) => {
    if (part.startsWith("`") && part.endsWith("`") && part.length > 2) {
      return <code key={index}>{part.slice(1, -1)}</code>;
    }
    if (part.startsWith("**") && part.endsWith("**") && part.length > 4) {
      return <strong key={index}>{part.slice(2, -2)}</strong>;
    }
    return part;
  });
}

function Block({ block }: { block: BlogBlock }) {
  switch (block.type) {
    case "p":
      return (
        <p>
          <Inline text={block.text} />
        </p>
      );

    case "list": {
      const List = block.ordered ? "ol" : "ul";
      return (
        <List className="rm-post-list">
          {block.items.map((item) => (
            <li key={item}>
              <Inline text={item} />
            </li>
          ))}
        </List>
      );
    }

    case "steps":
      return (
        <ol className="rm-post-steps">
          {block.items.map((item) => (
            <li key={item.title}>
              <div>
                <h3>{item.title}</h3>
                <p>
                  <Inline text={item.text} />
                </p>
              </div>
            </li>
          ))}
        </ol>
      );

    case "highlight":
      return <p className="rm-post-highlight">{block.text}</p>;

    case "note":
      return (
        <aside className="rm-post-note">
          <h3>{block.title}</h3>
          <p>
            <Inline text={block.text} />
          </p>
        </aside>
      );

    case "table":
      return (
        <figure className="rm-post-figure">
          <div className="rm-table-wrap">
            <table
              className="rm-table"
              data-dense={block.dense ? "true" : undefined}
              data-wide={!block.dense && block.columns.length > 2 ? "true" : undefined}
            >
              <caption className="rm-sr-only">{block.caption}</caption>
              <thead>
                <tr>
                  {block.columns.map((column) => (
                    <th key={column} scope="col">
                      {column}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {block.rows.map((row) => (
                  <tr key={row.join("|")}>
                    {row.map((cell, index) =>
                      index === 0 ? (
                        <th key={index} scope="row">
                          {cell}
                        </th>
                      ) : (
                        <td key={index}>{cell}</td>
                      ),
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </figure>
      );

    case "specimen":
      return (
        <figure className="rm-post-figure">
          <div className="rm-console">
            <div className="rm-console-bar">
              <p className="rm-console-label">{block.label}</p>
            </div>
            <pre>{block.lines.join("\n")}</pre>
          </div>
          <figcaption>{block.caption}</figcaption>
        </figure>
      );
  }
}

export function BlogBody({ post, labels }: { post: BlogPost; labels: BlogLabels }) {
  return (
    <div className="rm-post-body">
      <aside className="rm-post-takeaways" aria-labelledby="post-takeaways">
        <p id="post-takeaways" className="rm-eyebrow">
          {labels.takeaways}
        </p>
        <ul>
          {post.takeaways.map((item) => (
            <li key={item}>{item}</li>
          ))}
        </ul>
      </aside>

      {post.sections.map((section) => (
        <section key={section.id} id={section.id} className="rm-post-section" aria-labelledby={`${section.id}-title`}>
          <h2 id={`${section.id}-title`} className="rm-title">
            {section.title}
          </h2>
          {section.blocks.map((block, index) => (
            <Block key={index} block={block} />
          ))}
        </section>
      ))}
    </div>
  );
}
