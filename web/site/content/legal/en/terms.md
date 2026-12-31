# Terms of service — Recogniz-Me

**Version:** 0.3 · **Date:** 31 December 2026  
**Status:** draft under review. Services have not launched yet. This text is not authoritative.  
**Effective date:** `[EFFECTIVE DATE]`

## Article 1 — Parties and definitions

The Recogniz-Me platform is operated by `[LEGAL NAME]`, `[LEGAL FORM]`, registered under number `[REGISTRATION NUMBER]`, whose registered office is at `[REGISTERED OFFICE ADDRESS]`, hereinafter “Recogniz-Me”.

The “Customer” is the organisation that opens an account and uses the platform for its professional needs. An “Authorised User” is a person to whom the Customer grants access to the console or administration tools. A “Data Subject” is the natural person whose data is submitted to a service at the Customer’s request: a verified person, an authenticated person, or a screened person. An “Integration” is the configuration that connects a Product to the Customer’s systems, in test or production mode. A “Product” is a sold service of the platform: identity verification, biometric authentication, or AML screening. A “File” is the dated result of a request made on a Product.

The “Verified Person” is the person whose identity verification the Customer requests. The “Authenticated Person” is the person whom the Customer asks to confirm that they are the person already enrolled. The “Screened Person” is the person whose identity the Customer submits for screening. An “Enrolment” is the facial reference created for an organisation and a customer reference, from an approved live identity verification.

## Article 2 — Purpose, acceptance and contractual documents

These terms govern the Customer’s access to the Recogniz-Me website and to all services offered, and the use of those services. Access to the service is subject to acceptance of these terms and compliance with them.

They apply to the public website, the console, the API, hosted journeys and the three Products sold: identity verification, biometric authentication and AML screening. Identity verification is the principal Product. The other two Products attach to it when they depend on it, without merging with it. The representative who accepts these terms declares that they are authorised to bind the Customer. The applicable version is the one presented and accepted at subscription, subject to the changes provided for in Article 20.

In the event of a conflict, a particular agreement accepted by both parties prevails for the subject it governs. The [data processing agreement](/legal/dpa) (“DPA”) prevails for questions of processing personal data on behalf of the Customer. These terms apply to the remainder.

A Data Subject who opens a journey link, or whose name is submitted for screening, does not become a Customer. Their consent, where collected, is not acceptance of this commercial contract.

## Article 3 — Description of the platform and services

Recogniz-Me is a SaaS platform for organisations. It provides an account, a console, an API, integration keys, usage credit and the Products sold.

The Products sold are, in this order:

- **identity verification**, the principal Product, which reads a document, performs the planned document checks, verifies real presence and compares the face with the portrait on the document, then communicates a reasoned decision;
- **biometric authentication**, which confirms that a presented face matches a reference already enrolled for a given person, after an approved live identity verification;
- **AML screening**, which compares a person with sanctions lists, politically exposed persons, close associates or relatives, and disqualifications.

Each has its own integration, key and price. A key for one Product does not give access to another. Activating one Product does not activate the others. A Product that is not activated for the Customer’s account is not part of the offer used.

Only the types, countries, versions, document sides, lists and functions described in the offer or applicable documentation are covered. An item outside that scope may result in a refusal, a stop of the journey, or the absence of a usable result.

## Article 4 — Account, organisation and permissions

The Customer keeps account and billing information up to date. The Customer appoints administrators, grants each Authorised User the rights needed for their role, and promptly removes access that is no longer justified.

Accounts are nominative. The Customer ensures that Authorised Users comply with these terms and informs Recogniz-Me of any suspected access or change of authorised representative.

## Article 5 — Integration and access security

The Customer keeps API keys on the server, separates them by Product and by environment, and does not disclose them to Data Subjects. The Customer limits distribution of journey links to their recipients, verifies the signatures of notifications received when a Product uses webhooks, and protects the files and exports it receives.

If a key is lost or compromised, the Customer revokes it as soon as possible and informs Recogniz-Me. Integrations must follow the applicable documentation, including call limits and the conditions for reusing an idempotency key. A new distinct request must not be confused with a repeat of the same request.

## Article 6 — Sandbox and production

When a Product has a sandbox, it is intended for integration and testing. Its responses are simulated or drawn from a practice corpus, it does not debit credit, and it must not receive real documents, faces or other personal data. A test result is neither proof of identity, nor an authentication, nor a compliance screening.

Biometric authentication has no sandbox, no test key and no simulated journey: every session of this Product processes a real person.

Production processes real requests on authorised integrations. Before opening it to people, the Customer checks its information journey, receipt of results, review conditions, retention configuration and the separation of test and production keys.

## Article 7 — Identity verification

Identity verification is the principal Product of the platform. It allows the Customer to request remote proof that a person presents a supported document and that the captured face matches the portrait on that document. The Customer creates the file, gives the link to the Verified Person, then reads the decision.

Depending on the configuration and the document submitted, the service may read the front and, where the document requires it, the back. A document outside the catalogue, unreadable or outside the corridor may result in a recapture, a refusal or a review.

The journey asks for explicit consent to biometric processing before capture. This mechanism does not replace the information the Customer must provide, nor the Customer’s assessment of the applicable legal basis.

Identity verification does not authenticate a person already enrolled and does not screen a name, unless AML attachment is expressly configured. That attachment is described in Article 9. Biometric enrolment that may follow an approved verification is described in Article 8. Neither authentication nor screening replaces the identity decision.

## Article 8 — Biometric authentication

Biometric authentication allows the Customer to confirm, at a given moment, that the presented face is that of the enrolment designated by a customer reference. The service compares that face with that reference only. It does not search for whom a face belongs to in a gallery, does not re-read an identity document and does not extract civil status.

The Customer creates the session from its server, gives the link to the Authenticated Person, then reads the decision. Only the status `approved` may authorise access in the Customer’s system. The statuses `review`, `declined`, `failed`, `expired` and `cancelled` do not authorise it. Recogniz-Me does not create the Customer’s application session and does not issue a login token.

Enrolment is possible only after an approved live identity verification, when the enrolment option is active and a customer reference is present. An isolated selfie, without that verification, does not enrol. Enrolment is distinct from the identity file: deletion or expiry of that file does not revoke the enrolment. If the reference is no longer needed, the Customer revokes it separately. After revocation, a new session on that reference is refused.

The journey asks for explicit consent before any capture. A refusal closes the session without an image. Real presence is required. A recapture remains in the same session, within the planned number of attempts.

An approval describes that moment. It is not a permanent access right. A provider failure produces `failed`: this is neither an approval nor a refusal of the person. The Customer treats `failed` as unavailability. The decision is returned in the close response and can be read again afterwards. This Product does not send a webhook.

The Customer enrols only people whose identity has already been verified under Article 7. The Customer uses an `approved` session only for the access or action announced to the person. Before opening the journey, the Customer checks that the live integration exists, that the balance is sufficient and that the people concerned are already enrolled.

## Article 9 — AML screening

AML screening allows the Customer to submit a person, or the identity read from a document when screening is attached to an identity verification, and to receive a dated outcome. The categories covered are sanctions, politically exposed persons, close associates or relatives, and disqualifications. Adverse media, legal entities, beneficial owners and ongoing monitoring are not part of this Product.

The score measures a resemblance of name and attributes. It is not a probability that the person is the listed person. A `failed` file means that the engine did not conclude; it does not mean that the person is cleared. The Customer does not treat a failure as a `clear` result.

The Customer may create a standalone screening, or attach a screening to an identity verification according to its policy: ignore, send to review, or block. The name entered when creating a verification is not, by itself, the subject of the attached screening. The attached subject is the identity read from the document. When a screening is attached, the two Products remain distinct. A later qualification updates the screening file and does not rewrite an identity decision already given.

The outcomes of a concluded file are `clear`, `potential_match` or `confirmed_match`. The Customer may qualify a match as a false positive or a true positive, with a reason. That qualification applies to the pair formed by that subject and that listed entity. It does not remove the entity from the lists. Screening is a check at a given moment. A later change to the lists does not reopen the file. A new check is a new file.

The Customer provides accurate data, examines matches that require it, and keeps a record of its review when its obligations require it.

## Article 10 — Permitted and prohibited uses

The Customer uses the platform and each Product for a lawful and determined purpose. The Customer does not use them to monitor a person without their knowledge, to build a biometric database without an authorised purpose, to identify a person in a crowd, to verify or screen third parties without a right, to circumvent data-protection rules, or to take a discriminatory or otherwise unlawful measure.

It is also forbidden to share access without authorisation, to circumvent access controls or technical limits, to disrupt the service, or to resell access to the platform without written agreement. This does not prevent the Customer from integrating a journey into its own service for the agreed professional needs.

## Article 11 — Information and consent of Data Subjects

The Customer informs the Data Subject of its identity, the purpose of the processing, the data required, the applicable legal basis and the means of exercising rights. The Customer chooses a configuration and a journey compatible with the requirements of the country and use concerned.

When the journey collects consent, the Customer respects a refusal or withdrawal and provides an alternative where the law or the context requires it. Consent collected in the journey does not replace that information. For screening carried out without a hosted journey, the Customer remains responsible for the information and legal basis applicable to the Screened Person.

## Article 12 — Results, review and regulatory obligations

A favourable, unfavourable, review or failed result follows from the data provided and the checks performed. Errors, an absence of result or a need for review remain possible. The Customer interprets the result in its context, organises human review when needed, and handles contestation requests that fall to it.

The Customer remains responsible for its decisions to enter into a relationship, grant access, maintain or refuse a service, and for its customer-knowledge, anti-money-laundering and record-keeping obligations. Recogniz-Me does not guarantee acceptance of evidence by an authority, completeness of lists, or the Customer’s overall regulatory compliance.

## Article 13 — Prices, credits, payments and disputes

Production operates on prepaid organisation credit, unless a different commercial agreement applies. Top-up is made through the payment method offered. Credit is shared by the organisation; each Product debits its own unit. The unit price, currency and applicable taxes are shown in the accepted offer or in the console before purchase. Credit is intended for use of the services.

For identity verification in production, a sufficient balance is checked when the file is created. Credit is debited when the service records a billable result, including a refusal or a review when they close the billable journey. Verification alone is configured at 0.80 USD. When a screening is attached, the configured amount is 1.30 USD.

For live authentication, the balance is checked when the session is created. The configured price is 0.10 USD. Debit occurs at the decision when the session is `approved`, `review`, or `declined` for presence, score or the attempt limit. No debit occurs in the event of refused consent, inactive enrolment, failure, expiry or cancellation. A recapture, a review or a replay of the same request does not debit a second time.

For live screening, the balance is checked at creation. The configured price is 0.50 USD. Debit occurs when a file is concluded. A `failed` file is not debited. The sandbox is not debited. A qualification and a replay of the same request do not debit a second time. A standalone screening remains at 0.50 USD.

A debit does not mean that the person was approved, authenticated, or cleared of every match. The credit journal allows recorded operations to be consulted.

To dispute an operation, the Customer contacts [contact@recogniz-me.com](mailto:contact@recogniz-me.com), stating its date and identifier, without sending an identity document or a face image by email. The conditions for refund, any expiry of credit and treatment of the balance at closure are: `[COMMERCIAL RULES TO BE COMPLETED]`, subject to applicable mandatory rules.

## Article 14 — Availability, support and maintenance

The platform and services may be affected by maintenance, incidents, network failure or unavailability of a provider. Recogniz-Me announces planned interruptions when they are foreseeable and endeavours to restore the service within a reasonable time. No availability rate or guaranteed response time applies without a separate written commitment.

Support can be reached at [contact@recogniz-me.com](mailto:contact@recogniz-me.com). The Customer uses the technical identifiers needed for diagnosis and communicates documents, images or screening data only through an agreed secure channel.

## Article 15 — Personal data and processing

For Data Subject data processed on the Customer’s instructions, the Customer acts as controller and Recogniz-Me as processor, unless a different documented allocation applies to a given operation. Recogniz-Me acts as controller for its own purposes, including account management, support and billing.

The [DPA](/legal/dpa) governs instructions, security measures, subprocessors, international transfers, assistance with rights and incident notifications. The [privacy policy](/legal/privacy) presents the processing to data subjects. Questions about personal data may be sent to [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com).

## Article 16 — Retention, export and deletion

The applicable deadlines are described in the [data retention policy](/legal/retention) and in the DPA. The Customer chooses a suitable duration, checks deadlines and exports the items it must keep before they are purged. The Customer protects the copies it exports and sets their own retention period.

Expiry of a link does not delete the file. Deletion of a verification file does not mean simultaneous erasure of all backups, nor deletion of an attached screening, nor revocation of a distinct biometric enrolment. Authentication sessions and screening files have their own deadline. The Customer revokes enrolments that are no longer needed. At the end of the contract, return and deletion are organised according to the DPA and applicable legal obligations.

## Article 17 — Confidentiality

Each party protects non-public information received from the other, accesses it only to perform the contract, and discloses it only to people or providers who need it and are bound by an appropriate confidentiality obligation.

This obligation does not cover information that became public without breach, was already lawfully held, was lawfully received from a third party, or was independently developed. If an authority requires disclosure, the party concerned limits it to what is required and informs the other party where the law allows. Confidentiality continues after the end of the contract for as long as the information remains protected.

## Article 18 — Intellectual property and rights of use

Recogniz-Me and its licensors retain their rights in the platform, its software, its documentation and its distinctive signs. The Customer receives, for the duration of the contract, a non-exclusive right to use the website, the platform and the documentation for the agreed professional purposes. Each party retains the rights it holds in the items it provides.

The Customer authorises Recogniz-Me to use the data and content provided solely to the extent necessary to perform the services and, for personal data, within the limits of the DPA. The Customer may use the results and exports for the agreed purposes and its evidential obligations, without prejudice to the rights of data subjects.

## Article 19 — Liability

Each party is liable for breaches attributable to it, under the conditions set by applicable law. The Customer is in particular responsible for the lawfulness of its instructions, the configuration choices that belong to it, and the decisions it takes on the basis of the results.

Any cap, its method of calculation and the agreed exclusions or exceptions are: `[CAP, REFERENCE PERIOD AND EXCEPTIONS TO BE VALIDATED]`. No clause excludes liability that cannot be excluded, or limits the mandatory rights of data subjects.

## Article 20 — Term, suspension, termination and changes

The contract takes effect on acceptance and remains in force until terminated, unless a particular term is agreed. Each party may terminate with notice of `[NOTICE PERIOD]`. In the event of a remediable breach, the party concerned receives written notice and has `[CURE PERIOD]` to remedy it. Immediate and proportionate suspension may occur in the event of a serious security risk, unlawful use or a legal obligation. Recogniz-Me informs the Customer as soon as possible, unless legally prohibited.

Termination ends access to the customer website, the console, the API and the Products, subject to the agreed export, return or deletion terms. It does not erase sums already due or obligations intended to survive the contract. Unused credit follows Article 13.

Any substantial change is notified at least `[NOTIFICATION PERIOD]` before it takes effect, except for a legal requirement or a security emergency. The Customer may terminate before that date under the conditions stated in the notice. Price changes do not apply retroactively to operations already counted.

## Article 21 — Governing law, disputes and notices

The contract is governed by the law of `[JURISDICTION TO BE COMPLETED]`, subject to applicable mandatory provisions. The parties first seek an amicable resolution. Failing agreement, the dispute is brought before `[COMPETENT COURTS OR DISPUTE METHOD TO BE COMPLETED]`, within the limits permitted by law.

Contractual notices are sent to the contact details of the administrator designated by the Customer and, for Recogniz-Me, to `[CONTRACTUAL NOTICE ADDRESS]`. For ordinary exchanges: [contact@recogniz-me.com](mailto:contact@recogniz-me.com).
