import type { Locale } from "../lib/locales";
import { getLegalDocument, type LegalDoc } from "../lib/legal";
import { getMessages } from "../lib/messages";
import { DocumentReader } from "./document-reader";
import { LegalBody } from "./legal-body";

export function LegalPage({ locale, doc }: { locale: Locale; doc: LegalDoc }) {
  const messages = getMessages(locale);
  const document = getLegalDocument(locale, doc);
  const legal = messages.legal;

  return (
    <div className="rm-legal-shell">
      <div className="rm-shell">
        <div className="rm-notice" role="note">
          <h2>{legal.draftTitle}</h2>
          <p>{legal.draftBody}</p>
        </div>
        <p className="rm-hint">
          {legal.lastUpdatedLabel}
          {locale === "fr" ? " : " : ": "}
          {document.updated}
        </p>
      </div>

      <DocumentReader labels={legal.reader}>
        <LegalBody blocks={document.blocks} />
      </DocumentReader>
    </div>
  );
}
