import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { LegalPage } from "../../../../components/legal-page";
import { LEGAL_DOCS, LEGAL_ROUTE, getLegalDocument, isLegalDoc } from "../../../../lib/legal";
import { getMessages } from "../../../../lib/messages";
import { pageMetadata } from "../../../../lib/metadata";
import { resolveLocale } from "../../../../lib/params";

type LegalParams = { params: Promise<{ locale: string; doc: string }> };

export function generateStaticParams() {
  return LEGAL_DOCS.map((doc) => ({ doc }));
}

export const dynamicParams = false;

export async function generateMetadata({ params }: LegalParams): Promise<Metadata> {
  const locale = await resolveLocale(params);
  const { doc } = await params;
  if (!isLegalDoc(doc)) {
    return {};
  }
  const copy = getMessages(locale).legal[doc];
  return pageMetadata(locale, LEGAL_ROUTE[doc], copy.metaTitle, copy.metaDescription);
}

export default async function LegalDocumentPage({ params }: LegalParams) {
  const locale = await resolveLocale(params);
  const { doc } = await params;
  if (!isLegalDoc(doc)) {
    notFound();
  }
  getLegalDocument(locale, doc);
  return <LegalPage locale={locale} doc={doc} />;
}
