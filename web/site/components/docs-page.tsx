import Link from "next/link";
import type { ReactNode } from "react";
import type { Locale } from "../lib/locales";
import { getMessages } from "../lib/messages";
import { href } from "../lib/routes";
import { API_URL, OPENAPI_URL, SIGNUP_URL, SWAGGER_URL } from "../lib/site-config";
import { Band, BandHead } from "./band";
import { DocsToc } from "./docs-toc";
import { HomeClose } from "./home-close";
import { Reveal } from "./reveal";

/*
 * Documentation d'intégration.
 *
 * Les exemples d'appel vivent ici, pas dans les dictionnaires : ce n'est pas
 * du texte traduisible, et un copier-coller doit coller aux contrôleurs.
 */

function CallTable({
  caption,
  callLabel,
  roleLabel,
  rows,
}: {
  caption: string;
  callLabel: string;
  roleLabel: string;
  rows: { call: string; role: string }[];
}) {
  return (
    <div className="rm-table-wrap">
      <table className="rm-table">
        <caption className="rm-sr-only">{caption}</caption>
        <thead>
          <tr>
            <th scope="col">{callLabel}</th>
            <th scope="col">{roleLabel}</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.call}>
              <th scope="row">
                <code>{row.call}</code>
              </th>
              <td>{row.role}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function FieldTable({
  caption,
  fieldLabel,
  detailLabel,
  rows,
}: {
  caption: string;
  fieldLabel: string;
  detailLabel: string;
  rows: { field: string; detail: string }[];
}) {
  return (
    <div className="rm-table-wrap">
      <table className="rm-table">
        <caption className="rm-sr-only">{caption}</caption>
        <thead>
          <tr>
            <th scope="col">{fieldLabel}</th>
            <th scope="col">{detailLabel}</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.field}>
              <th scope="row">
                <code>{row.field}</code>
              </th>
              <td>{row.detail}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function StatusTable({
  caption,
  statusLabel,
  meaningLabel,
  rows,
}: {
  caption: string;
  statusLabel: string;
  meaningLabel: string;
  rows: { status: string; meaning: string }[];
}) {
  return (
    <div className="rm-table-wrap">
      <table className="rm-table">
        <caption className="rm-sr-only">{caption}</caption>
        <thead>
          <tr>
            <th scope="col">{statusLabel}</th>
            <th scope="col">{meaningLabel}</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.status}>
              <th scope="row">
                <code>{row.status}</code>
              </th>
              <td>{row.meaning}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function DocsBlock({ title, lead, children }: { title: string; lead?: string; children?: ReactNode }) {
  return (
    <div className="rm-docs-block">
      <h3>{title}</h3>
      {lead ? <p className="rm-docs-note">{lead}</p> : null}
      {children}
    </div>
  );
}

function DocsConsole({
  method,
  label,
  children,
}: {
  method: string;
  label: string;
  children: string;
}) {
  return (
    <div className="rm-console">
      <div className="rm-console-bar">
        <span className="rm-console-method">{method}</span>
        <p className="rm-console-label">{label}</p>
      </div>
      <pre>
        <code>{children}</code>
      </pre>
    </div>
  );
}

export function DocsPage({ locale }: { locale: Locale }) {
  const messages = getMessages(locale);
  const copy = messages.docs;
  const toc = [
    copy.start,
    copy.auth,
    copy.identity,
    copy.biometric,
    copy.aml,
    copy.webhooks,
    copy.errors,
    copy.reference,
  ];

  return (
    <>
      <section className="rm-hero rm-product-hero rm-photo-hero">
        <div className="rm-shell">
          <div className="rm-hero-grid">
            <div className="rm-hero-copy">
              <p className="rm-eyebrow">{copy.eyebrow}</p>
              <h1 className="rm-title" data-size="hero">
                {copy.title}
              </h1>
              <p className="rm-lead" data-size="hero">
                {copy.lead}
              </p>
              <div className="rm-actions">
                <a className="rm-button" href={SIGNUP_URL}>
                  {messages.actions.signup}
                </a>
                <a className="rm-button" data-variant="secondary" href={OPENAPI_URL}>
                  {copy.openapiLink}
                </a>
              </div>
            </div>

            <div className="rm-console">
              <div className="rm-console-bar">
                <span className="rm-console-method">POST</span>
                <p className="rm-console-label">{copy.identity.requestLabel}</p>
              </div>
              <pre>
                <code>{`curl -X POST ${API_URL}/v1/verifications \\
  -H "Authorization: Bearer ky_test_…" \\
  -H "Idempotency-Key: order-4821" \\
  -d '{"external_id":"order-4821"}'`}</code>
              </pre>
            </div>
          </div>
        </div>
      </section>

      <Band tone="stone" className="rm-docs-band">
        <div className="rm-docs">
          <DocsToc
            label={copy.tocLabel}
            items={toc.map((section) => ({ id: section.id, title: section.title }))}
          />

          <div className="rm-docs-body">
            <section id={copy.start.id} className="rm-docs-section">
              <Reveal>
                <BandHead id={`${copy.start.id}-title`} title={copy.start.title} lead={copy.start.lead} />
              </Reveal>
              <ol className="rm-docs-steps">
                {copy.start.steps.map((step, index) => (
                  <li key={step.title}>
                    <p className="rm-docs-index" aria-hidden="true">
                      {String(index + 1).padStart(2, "0")}
                    </p>
                    <div>
                      <h3>{step.title}</h3>
                      <p>{step.body}</p>
                    </div>
                  </li>
                ))}
              </ol>
            </section>

            <section id={copy.auth.id} className="rm-docs-section">
              <Reveal>
                <BandHead id={`${copy.auth.id}-title`} title={copy.auth.title} lead={copy.auth.lead} />
              </Reveal>
              <DocsBlock title={copy.heads.rules}>
                <ul className="rm-docs-rules">
                  {copy.auth.points.map((point) => (
                    <li key={point}>{point}</li>
                  ))}
                </ul>
              </DocsBlock>
              <DocsConsole method="HTTP" label={copy.auth.requestLabel}>
                Authorization: Bearer ky_test_…
              </DocsConsole>
            </section>

            <section id={copy.identity.id} className="rm-docs-section">
              <Reveal>
                <BandHead
                  id={`${copy.identity.id}-title`}
                  title={copy.identity.title}
                  lead={copy.identity.lead}
                />
              </Reveal>
              <DocsBlock title={copy.heads.create}>
                <div className="rm-console">
                  <div className="rm-console-bar">
                    <span className="rm-console-method">POST</span>
                    <p className="rm-console-label">{copy.identity.requestLabel}</p>
                  </div>
                  <pre>
                    <code>{`curl -X POST ${API_URL}/v1/verifications \\
  -H "Authorization: Bearer ky_test_…" \\
  -H "Idempotency-Key: order-4821" \\
  -H "Content-Type: application/json" \\
  -d '{"external_id":"order-4821"}'`}</code>
                  </pre>
                  <div className="rm-console-bar">
                    <span className="rm-console-method">201</span>
                    <p className="rm-console-label">{copy.identity.responseLabel}</p>
                  </div>
                  <pre>
                    <code>{`{
  "id": "9f2b6c14-3d5a-4e8b-9a71-2c0d5e7f8a13",
  "status": "created",
  "hosted_url": "https://flow.recogniz-me.com/…",
  "expires_at": "2026-09-02T13:05:00Z"
}`}</code>
                  </pre>
                </div>
              </DocsBlock>
              <DocsBlock title={copy.heads.fields} lead={copy.identity.fieldsLead}>
                <FieldTable
                  caption={copy.identity.title}
                  fieldLabel={copy.columns.field}
                  detailLabel={copy.columns.detail}
                  rows={copy.identity.fields}
                />
              </DocsBlock>
              <DocsBlock title={copy.heads.calls} lead={copy.identity.endpointsLead}>
                <CallTable
                  caption={copy.identity.title}
                  callLabel={copy.columns.call}
                  roleLabel={copy.columns.role}
                  rows={copy.identity.endpoints}
                />
              </DocsBlock>
              <DocsBlock title={copy.heads.list} lead={copy.identity.listLead} />
              <DocsBlock title={copy.heads.decision} lead={copy.identity.decisionLead}>
                <FieldTable
                  caption={copy.identity.title}
                  fieldLabel={copy.columns.field}
                  detailLabel={copy.columns.detail}
                  rows={copy.identity.decisionFields}
                />
              </DocsBlock>
              <DocsBlock title={copy.heads.review} lead={copy.identity.reviewLead}>
                <DocsConsole method="POST" label={copy.identity.reviewLabel}>
                  {`curl -X POST ${API_URL}/v1/verifications/{id}/review \\
  -H "Authorization: Bearer ky_test_…" \\
  -H "Content-Type: application/json" \\
  -d '{"decision":"approved"}'`}
                </DocsConsole>
              </DocsBlock>
              <DocsBlock title={copy.heads.media} lead={copy.identity.mediaLead} />
              <DocsBlock title={copy.heads.export} lead={copy.identity.exportLead} />
              <DocsBlock title={copy.heads.statuses} lead={copy.identity.statusesLead}>
                <StatusTable
                  caption={copy.identity.title}
                  statusLabel={copy.columns.status}
                  meaningLabel={copy.columns.meaning}
                  rows={copy.identity.statuses}
                />
              </DocsBlock>
              <DocsBlock title={copy.heads.documents}>
                <p className="rm-docs-note">
                  {copy.identity.documentsLead}{" "}
                  <Link href={href(locale, "supportedDocuments")}>{copy.identity.documentsLink}</Link>
                </p>
              </DocsBlock>
            </section>

            <section id={copy.biometric.id} className="rm-docs-section">
              <Reveal>
                <BandHead
                  id={`${copy.biometric.id}-title`}
                  title={copy.biometric.title}
                  lead={copy.biometric.lead}
                />
              </Reveal>
              <div className="rm-notice">
                <h3>{copy.biometric.noticeTitle}</h3>
                <p>{copy.biometric.noticeBody}</p>
              </div>
              <DocsBlock title={copy.biometric.enrollTitle} lead={copy.biometric.enrollBody} />
              <DocsBlock title={copy.heads.session} lead={copy.biometric.sessionLead}>
                <DocsConsole method="POST" label={copy.biometric.requestLabel}>
                  {`curl -X POST ${API_URL}/v1/authentications \\
  -H "Authorization: Bearer ky_live_…" \\
  -H "Idempotency-Key: session-42" \\
  -H "Content-Type: application/json" \\
  -d '{"external_id":"customer-42"}'`}
                </DocsConsole>
              </DocsBlock>
              <DocsBlock title={copy.heads.calls}>
                <CallTable
                  caption={copy.biometric.title}
                  callLabel={copy.columns.call}
                  roleLabel={copy.columns.role}
                  rows={copy.biometric.endpoints}
                />
              </DocsBlock>
              <DocsBlock title={copy.heads.list} lead={copy.biometric.listLead} />
              <DocsBlock title={copy.heads.media} lead={copy.biometric.mediaLead} />
              <DocsBlock title={copy.heads.statuses} lead={copy.biometric.statusesLead}>
                <StatusTable
                  caption={copy.biometric.title}
                  statusLabel={copy.columns.status}
                  meaningLabel={copy.columns.meaning}
                  rows={copy.biometric.statuses}
                />
              </DocsBlock>
            </section>

            <section id={copy.aml.id} className="rm-docs-section">
              <Reveal>
                <BandHead id={`${copy.aml.id}-title`} title={copy.aml.title} lead={copy.aml.lead} />
              </Reveal>
              <div className="rm-notice">
                <h3>{copy.aml.sandboxTitle}</h3>
                <p>{copy.aml.sandboxBody}</p>
              </div>
              <DocsBlock title={copy.heads.create}>
                <div className="rm-console">
                  <div className="rm-console-bar">
                    <span className="rm-console-method">POST</span>
                    <p className="rm-console-label">{copy.aml.requestLabel}</p>
                  </div>
                  <pre>
                    <code>{`curl -X POST ${API_URL}/v1/screenings \\
  -H "Authorization: Bearer ky_test_…" \\
  -H "Content-Type: application/json" \\
  -d '{"first_name":"Ivan","last_name":"Sanctionexample","date_of_birth":"1971-04-12"}'`}</code>
                  </pre>
                  <div className="rm-console-bar">
                    <span className="rm-console-method">201</span>
                    <p className="rm-console-label">{copy.aml.responseLabel}</p>
                  </div>
                  <pre>
                    <code>{`{
  "status": "completed",
  "outcome": "confirmed_match",
  "hit_count": 1
}`}</code>
                  </pre>
                </div>
              </DocsBlock>
              <DocsBlock title={copy.heads.cases} lead={copy.aml.casesLead}>
                <FieldTable
                  caption={copy.aml.title}
                  fieldLabel={copy.columns.field}
                  detailLabel={copy.columns.detail}
                  rows={copy.aml.cases}
                />
              </DocsBlock>
              <DocsBlock title={copy.heads.calls}>
                <CallTable
                  caption={copy.aml.title}
                  callLabel={copy.columns.call}
                  roleLabel={copy.columns.role}
                  rows={copy.aml.endpoints}
                />
              </DocsBlock>
              <DocsBlock title={copy.heads.list} lead={copy.aml.listLead} />
              <DocsBlock title={copy.heads.statuses} lead={copy.aml.statusesLead}>
                <StatusTable
                  caption={copy.aml.title}
                  statusLabel={copy.columns.status}
                  meaningLabel={copy.columns.meaning}
                  rows={copy.aml.statuses}
                />
              </DocsBlock>
              <DocsBlock title={copy.heads.outcomes}>
                <div className="rm-table-wrap">
                  <table className="rm-table">
                    <caption className="rm-sr-only">{copy.aml.title}</caption>
                    <thead>
                      <tr>
                        <th scope="col">{copy.columns.outcome}</th>
                        <th scope="col">{copy.columns.meaning}</th>
                      </tr>
                    </thead>
                    <tbody>
                      {copy.aml.outcomes.map((row) => (
                        <tr key={row.outcome}>
                          <th scope="row">
                            <code>{row.outcome}</code>
                          </th>
                          <td>{row.meaning}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </DocsBlock>
              <DocsBlock title={copy.heads.fields} lead={copy.aml.fieldsLead}>
                <FieldTable
                  caption={copy.aml.title}
                  fieldLabel={copy.columns.field}
                  detailLabel={copy.columns.detail}
                  rows={copy.aml.fields}
                />
              </DocsBlock>
              <DocsBlock title={copy.heads.hits} lead={copy.aml.hitLead}>
                <FieldTable
                  caption={copy.aml.title}
                  fieldLabel={copy.columns.field}
                  detailLabel={copy.columns.detail}
                  rows={copy.aml.hitFields}
                />
              </DocsBlock>
              <DocsBlock title={copy.heads.disposition} lead={copy.aml.dispositionLead}>
                <FieldTable
                  caption={copy.aml.title}
                  fieldLabel={copy.columns.field}
                  detailLabel={copy.columns.detail}
                  rows={copy.aml.dispositions}
                />
                <DocsConsole method="POST" label={copy.aml.dispositionLabel}>
                  {`curl -X POST ${API_URL}/v1/screenings/{id}/hits/{hitId}/disposition \\
  -H "Authorization: Bearer ky_test_…" \\
  -H "Content-Type: application/json" \\
  -d '{"disposition":"false_positive","reason":"different_person"}'`}
                </DocsConsole>
              </DocsBlock>
            </section>

            <section id={copy.webhooks.id} className="rm-docs-section">
              <Reveal>
                <BandHead
                  id={`${copy.webhooks.id}-title`}
                  title={copy.webhooks.title}
                  lead={copy.webhooks.lead}
                />
              </Reveal>
              <DocsBlock title={copy.heads.rules}>
                <ul className="rm-docs-rules">
                  {copy.webhooks.points.map((point) => (
                    <li key={point}>{point}</li>
                  ))}
                </ul>
              </DocsBlock>
              <DocsBlock title={copy.heads.calls}>
                <CallTable
                  caption={copy.webhooks.title}
                  callLabel={copy.columns.call}
                  roleLabel={copy.columns.role}
                  rows={copy.webhooks.endpoints}
                />
              </DocsBlock>
              <DocsBlock title={copy.heads.payload}>
                <DocsConsole method="POST" label={copy.webhooks.payloadLabel}>
                  {`{
  "id": "evt_8f2c1a9b4d6e4f0a9c3b7e1d5a2f8c40",
  "type": "verification.completed",
  "created_at": "2026-09-02T13:04:12Z",
  "data": {
    "id": "9f2b6c14-3d5a-4e8b-9a71-2c0d5e7f8a13",
    "external_id": "order-4821",
    "status": "approved",
    "decision": "approved",
    "decision_reasons": []
  }
}`}
                </DocsConsole>
              </DocsBlock>
              <DocsBlock title={copy.heads.verify} lead={copy.webhooks.verifyLead}>
                <ol className="rm-docs-verify">
                  {copy.webhooks.verifyPoints.map((point) => (
                    <li key={point}>{point}</li>
                  ))}
                </ol>
              </DocsBlock>
            </section>

            <section id={copy.errors.id} className="rm-docs-section">
              <Reveal>
                <BandHead id={`${copy.errors.id}-title`} title={copy.errors.title} lead={copy.errors.lead} />
              </Reveal>
              <DocsBlock title={copy.heads.rules}>
                <ul className="rm-docs-rules">
                  {copy.errors.points.map((point) => (
                    <li key={point}>{point}</li>
                  ))}
                </ul>
              </DocsBlock>
              <DocsBlock title={copy.heads.codes} lead={copy.errors.codesLead}>
                <FieldTable
                  caption={copy.errors.title}
                  fieldLabel={copy.columns.field}
                  detailLabel={copy.columns.detail}
                  rows={copy.errors.codes}
                />
              </DocsBlock>
              <DocsConsole method="4xx" label={copy.errors.requestLabel}>
                {`{
  "code": "validation_error",
  "message": "Invalid request",
  "request_id": "req_8f2c…"
}`}
              </DocsConsole>
            </section>

            <section id={copy.reference.id} className="rm-docs-section">
              <Reveal>
                <BandHead
                  id={`${copy.reference.id}-title`}
                  title={copy.reference.title}
                  lead={copy.reference.lead}
                />
              </Reveal>
              <div className="rm-actions">
                <a className="rm-button" href={OPENAPI_URL}>
                  {copy.reference.schema}
                </a>
                <a className="rm-button" data-variant="secondary" href={SWAGGER_URL}>
                  {copy.reference.explorer}
                </a>
              </div>
            </section>
          </div>
        </div>
      </Band>

      <HomeClose locale={locale} copy={messages.home} />
    </>
  );
}
