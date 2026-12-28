import type { Metadata } from "next";
import { Band } from "../../../../components/band";
import { getMessages } from "../../../../lib/messages";
import { pageMetadata } from "../../../../lib/metadata";
import { resolveLocale, type LocaleParams } from "../../../../lib/params";

export async function generateMetadata({ params }: LocaleParams): Promise<Metadata> {
  const locale = await resolveLocale(params);
  const copy = getMessages(locale).supportedDocuments;
  return pageMetadata(locale, "supportedDocuments", copy.metaTitle, copy.metaDescription);
}

export default async function SupportedDocumentsPage({ params }: LocaleParams) {
  const locale = await resolveLocale(params);
  const copy = getMessages(locale).supportedDocuments;

  return (
    <Band labelledBy="supported-documents-title">
      <div className="rm-band-head">
        <h1 id="supported-documents-title" className="rm-title">
          {copy.title}
        </h1>
        <p className="rm-lead">{copy.lead}</p>
      </div>
      <div className="rm-table-wrap">
        <table className="rm-table" aria-labelledby="supported-documents-title">
          <thead>
            <tr>
              <th scope="col">{copy.columns.country}</th>
              <th scope="col">{copy.columns.document}</th>
              <th scope="col">{copy.columns.sides}</th>
            </tr>
          </thead>
          <tbody>
            {copy.rows.map((row) => (
              <tr key={`${row.country}-${row.document}`}>
                <th scope="row">{row.country}</th>
                <td>{row.document}</td>
                <td>{row.sides}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <p className="rm-product-note">{copy.note}</p>
    </Band>
  );
}
