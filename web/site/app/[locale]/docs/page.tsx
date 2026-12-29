import type { Metadata } from "next";
import { DocsPage } from "../../../components/docs-page";
import { getMessages } from "../../../lib/messages";
import { pageMetadata } from "../../../lib/metadata";
import { resolveLocale, type LocaleParams } from "../../../lib/params";

export async function generateMetadata({ params }: LocaleParams): Promise<Metadata> {
  const locale = await resolveLocale(params);
  const copy = getMessages(locale).docs;
  return pageMetadata(locale, "docs", copy.metaTitle, copy.metaDescription);
}

export default async function DocumentationPage({ params }: LocaleParams) {
  const locale = await resolveLocale(params);
  return <DocsPage locale={locale} />;
}
