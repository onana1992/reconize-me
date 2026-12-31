/*
 * Documents légaux de la vitrine.
 *
 * Les textes longs ne vivent pas dans les dictionnaires : un contrat se relit
 * dans un fichier, pas dans un JSON. Chaque langue a son dossier sous
 * `content/legal/`. Le français est la version de travail ; l'anglais en est
 * la traduction publiée en même temps.
 *
 * Les notes internes des brouillons restent dans `docs/`. Seul le texte
 * destiné au lecteur est copié ici.
 */

import { readFileSync } from "node:fs";
import { join } from "node:path";
import type { Locale } from "./locales";
import type { RouteKey } from "./routes";

export const LEGAL_DOCS = ["terms", "privacy", "dpa", "retention"] as const;

export type LegalDoc = (typeof LEGAL_DOCS)[number];

export function isLegalDoc(value: string): value is LegalDoc {
  return (LEGAL_DOCS as readonly string[]).includes(value);
}

export const LEGAL_ROUTE: Record<LegalDoc, RouteKey> = {
  terms: "terms",
  privacy: "privacy",
  dpa: "dpa",
  retention: "retention",
};

export type LegalInline =
  | { type: "text"; value: string }
  | { type: "strong"; value: string }
  | { type: "em"; value: string }
  | { type: "code"; value: string }
  | { type: "link"; href: string; label: string };

export type LegalBlock =
  | { type: "h1" | "h2" | "h3"; text: LegalInline[] }
  | { type: "p"; text: LegalInline[] }
  | { type: "ul" | "ol"; items: LegalInline[][] }
  | { type: "quote"; text: LegalInline[] }
  | { type: "table"; headers: LegalInline[][]; rows: LegalInline[][][] }
  | { type: "hr" };

export type LegalDocument = {
  slug: LegalDoc;
  title: string;
  updated: string;
  blocks: LegalBlock[];
};

const LINK = /\[([^\]]+)\]\(([^)]+)\)/g;
const INLINE = /(\*\*[^*]+\*\*|\*[^*]+\*|`[^`]+`|\[[^\]]+\]\([^)]+\))/g;

function parseInline(source: string): LegalInline[] {
  const parts: LegalInline[] = [];
  let cursor = 0;
  for (const match of source.matchAll(INLINE)) {
    const index = match.index ?? 0;
    if (index > cursor) {
      parts.push({ type: "text", value: source.slice(cursor, index) });
    }
    const token = match[0];
    if (token.startsWith("**") && token.endsWith("**")) {
      parts.push({ type: "strong", value: token.slice(2, -2) });
    } else if (token.startsWith("`") && token.endsWith("`")) {
      parts.push({ type: "code", value: token.slice(1, -1) });
    } else if (token.startsWith("[")) {
      const link = LINK.exec(token);
      LINK.lastIndex = 0;
      if (link) {
        parts.push({ type: "link", href: link[2], label: link[1] });
      } else {
        parts.push({ type: "text", value: token });
      }
    } else if (token.startsWith("*") && token.endsWith("*")) {
      parts.push({ type: "em", value: token.slice(1, -1) });
    } else {
      parts.push({ type: "text", value: token });
    }
    cursor = index + token.length;
  }
  if (cursor < source.length) {
    parts.push({ type: "text", value: source.slice(cursor) });
  }
  return parts.length > 0 ? parts : [{ type: "text", value: source }];
}

function plain(nodes: LegalInline[]): string {
  return nodes
    .map((node) => (node.type === "link" ? node.label : node.value))
    .join("")
    .trim();
}

function splitRow(line: string): string[] {
  return line
    .trim()
    .replace(/^\|/, "")
    .replace(/\|$/, "")
    .split("|")
    .map((cell) => cell.trim());
}

function isDivider(line: string): boolean {
  return /^\|?\s*:?-{3,}:?\s*(\|\s*:?-{3,}:?\s*)+\|?$/.test(line.trim());
}

export function parseLegalMarkdown(markdown: string): LegalBlock[] {
  const lines = markdown.replace(/\r\n/g, "\n").split("\n");
  const blocks: LegalBlock[] = [];
  let index = 0;

  while (index < lines.length) {
    const line = lines[index];
    const trimmed = line.trim();

    if (trimmed === "") {
      index += 1;
      continue;
    }

    if (trimmed === "---") {
      blocks.push({ type: "hr" });
      index += 1;
      continue;
    }

    const heading = /^(#{1,3})\s+(.+)$/.exec(trimmed);
    if (heading) {
      const level = heading[1].length;
      blocks.push({
        type: level === 1 ? "h1" : level === 2 ? "h2" : "h3",
        text: parseInline(heading[2]),
      });
      index += 1;
      continue;
    }

    if (trimmed.startsWith("|") && index + 1 < lines.length && isDivider(lines[index + 1])) {
      const headers = splitRow(trimmed).map(parseInline);
      index += 2;
      const rows: LegalInline[][][] = [];
      while (index < lines.length && lines[index].trim().startsWith("|")) {
        rows.push(splitRow(lines[index]).map(parseInline));
        index += 1;
      }
      blocks.push({ type: "table", headers, rows });
      continue;
    }

    if (/^>\s?/.test(trimmed)) {
      const quote: string[] = [];
      while (index < lines.length && /^>\s?/.test(lines[index].trim())) {
        quote.push(lines[index].trim().replace(/^>\s?/, ""));
        index += 1;
      }
      blocks.push({ type: "quote", text: parseInline(quote.join(" ")) });
      continue;
    }

    if (/^[-*]\s+/.test(trimmed)) {
      const items: LegalInline[][] = [];
      while (index < lines.length && /^[-*]\s+/.test(lines[index].trim())) {
        items.push(parseInline(lines[index].trim().replace(/^[-*]\s+/, "")));
        index += 1;
      }
      blocks.push({ type: "ul", items });
      continue;
    }

    if (/^\d+\.\s+/.test(trimmed)) {
      const items: LegalInline[][] = [];
      while (index < lines.length && /^\d+\.\s+/.test(lines[index].trim())) {
        items.push(parseInline(lines[index].trim().replace(/^\d+\.\s+/, "")));
        index += 1;
      }
      blocks.push({ type: "ol", items });
      continue;
    }

    const paragraph: string[] = [trimmed];
    index += 1;
    while (index < lines.length) {
      const next = lines[index].trim();
      if (
        next === "" ||
        next === "---" ||
        next.startsWith("#") ||
        next.startsWith("|") ||
        next.startsWith(">") ||
        /^[-*]\s+/.test(next) ||
        /^\d+\.\s+/.test(next)
      ) {
        break;
      }
      paragraph.push(next);
      index += 1;
    }
    blocks.push({ type: "p", text: parseInline(paragraph.join(" ")) });
  }

  return blocks;
}

function localizeHref(href: string, locale: Locale): string {
  if (href.startsWith("/legal/")) {
    return `/${locale}${href}`;
  }
  return href;
}

function localizeBlocks(blocks: LegalBlock[], locale: Locale): LegalBlock[] {
  const rewrite = (nodes: LegalInline[]): LegalInline[] =>
    nodes.map((node) =>
      node.type === "link" ? { ...node, href: localizeHref(node.href, locale) } : node,
    );

  return blocks.map((block) => {
    switch (block.type) {
      case "h1":
      case "h2":
      case "h3":
      case "p":
      case "quote":
        return { ...block, text: rewrite(block.text) };
      case "ul":
      case "ol":
        return { ...block, items: block.items.map(rewrite) };
      case "table":
        return {
          ...block,
          headers: block.headers.map(rewrite),
          rows: block.rows.map((row) => row.map(rewrite)),
        };
      case "hr":
        return block;
    }
  });
}

function updatedFrom(markdown: string, locale: Locale): string {
  const match =
    locale === "fr"
      ? /\*\*Date :\*\*\s*([^\n]+)/.exec(markdown)
      : /\*\*Date:\*\*\s*([^\n]+)/.exec(markdown);
  return match ? match[1].trim().replace(/\s*·.*$/, "") : "";
}

export function getLegalDocument(locale: Locale, slug: LegalDoc): LegalDocument {
  const markdown = readFileSync(join(process.cwd(), "content", "legal", locale, `${slug}.md`), "utf8");
  const blocks = localizeBlocks(parseLegalMarkdown(markdown), locale);
  const heading = blocks.find((block) => block.type === "h1");
  return {
    slug,
    title: heading && heading.type === "h1" ? plain(heading.text) : slug,
    updated: updatedFrom(markdown, locale),
    blocks,
  };
}
