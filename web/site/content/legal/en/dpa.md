# Data processing agreement — Recogniz-Me

**Version:** 0.1 · **Date:** 31 December 2026  
**Status:** draft under review. Services have not launched yet. This text is not authoritative.  
**Effective date:** `[EFFECTIVE DATE]`

This data processing agreement (“DPA”) is concluded between the Customer and Recogniz-Me. It governs the processing of personal data that Recogniz-Me carries out on behalf of the Customer. It supplements the [terms of service](/legal/terms), which cover identity verification, biometric authentication and AML screening. In the event of a conflict on the processing of personal data on behalf of the Customer, this DPA prevails.

Where European Union or United Kingdom law applies, this DPA constitutes the processing contract within the meaning of Article 28 GDPR and Article 28 UK GDPR.

## Article 1 — Parties

The Customer is the organisation that uses the Recogniz-Me platform. Recogniz-Me is `[LEGAL NAME]`, `[LEGAL FORM]`, registered under number `[REGISTRATION NUMBER]`, whose registered office is at `[REGISTERED OFFICE ADDRESS]`.

The representative who accepts the DPA declares that they are authorised to bind the Customer.

## Article 2 — Definitions

The terms “Customer”, “Authorised User”, “Data Subject”, “Integration”, “Product” and “File” have the meaning given in the terms of service.

“Customer Data” means the personal data that Recogniz-Me processes on behalf of the Customer in connection with the activated Products. “Subprocessor” means a provider to whom Recogniz-Me entrusts all or part of that processing. “Data Breach” means a security breach leading, accidentally or unlawfully, to the destruction, loss, alteration, unauthorised disclosure of, or unauthorised access to, Customer Data.

The notions of controller, processor and personal data are understood within the meaning of applicable law, including the GDPR, the UK GDPR, PIPEDA and Quebec Law 25, as the case may be.

## Article 3 — Roles

For Customer Data, the Customer is the controller. The Customer determines the Data Subjects, the purpose, the legal basis and the necessary duration. Recogniz-Me is the processor and acts only on the Customer’s instructions, within the limits of the subscribed service and this DPA.

Recogniz-Me is the controller for its own purposes: website visitors, accounts and Authorised Users, platform security, support, billing, and legal obligations that fall on it in its own right. Those processing activities are not covered by this DPA. They are described in the [privacy policy](/legal/privacy).

Stripe processes card data in its own name. That processing is not processing on behalf of the Customer under this DPA.

## Article 4 — Purpose, duration and nature

The processing has as its purpose the provision of the Products activated by the Customer:

- identity verification of the people designated by the Customer;
- biometric authentication of a person already enrolled, when the Customer uses this sold Product;
- AML screening of a person, when the Customer uses this sold Product;
- retention, return and deletion of the corresponding Files.

The nature of the processing includes collection from the Customer and the Data Subject, hosting, storage, reading, comparison, screening, technical logging, return to the Customer and deletion.

The DPA lasts for as long as Recogniz-Me processes Customer Data, including after the end of the commercial contract, until the return or deletion provided for in Article 16.

## Article 5 — Categories of people and data

The Data Subjects are those whom the Customer submits to a Product: verified people, authenticated people and screened people. The Customer’s Authorised Users are not, in that capacity, Data Subjects under this DPA.

Depending on the activated Products, Customer Data may include:

- data transmitted by the Customer when creating a File: internal reference, name, email, metadata;
- consent, when a journey collects it: decision, timestamp, version of the text, IP address fingerprint, user agent;
- document and face images, and the elements of the real-presence check;
- the identity read from the document, including the MRZ or barcode when the document carries one;
- technical checks, scores, signals, device risk and reasoned decision;
- for authentication: the enrolment, the facial vector and the session;
- for screening: the subject, matches, source, score and analyst qualification.

The detail of the categories is in the privacy policy. The Customer does not send real data to the sandbox.

## Article 6 — Instructions

The Customer instructs Recogniz-Me through this DPA, the applicable terms, the account and Integration configuration, API calls, console actions and written requests sent to [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com).

Recogniz-Me processes Customer Data only to provide the activated Products, carry out the Customer’s documented instructions, ensure the security of the service and comply with a legal obligation. If an instruction appears unlawful, Recogniz-Me informs the Customer, unless legally prohibited.

Recogniz-Me does not use Customer Data to prospect a Data Subject, sell them a product, resell the data, or use it for advertising. Customer Data is not used to train a model, except under a separate specific written agreement and a valid legal basis.

## Article 7 — Customer obligations

The Customer ensures that its instructions are lawful. It informs Data Subjects, determines the legal basis, collects consent when the law or the Product requires it, and responds to their rights requests.

It configures a suitable retention period, protects its access and keys, sends a link only to an informed person, and does not use the platform to monitor a person without their knowledge. It remains responsible for its decisions to enter into a relationship, grant access, maintain or refuse a service.

## Article 8 — Confidentiality

Recogniz-Me ensures that people authorised to process Customer Data are bound by an appropriate confidentiality obligation. Internal access is limited to what is needed for operations, support or security.

## Article 9 — Security

Recogniz-Me implements technical and organisational measures appropriate to the risk, including:

- isolation by organisation;
- encryption in transit by HTTPS and encryption at rest of the database and media, provided by the underlying storage;
- private storage of media, consulted through a short-lived signed link;
- absence of media in business API responses and in webhooks;
- storage of API keys and passwords as hashes;
- separation of test and production keys;
- technical logs without a name, document number, image or secret;
- least privilege on internal access;
- journey links with a short lifetime.

The public detail is on the Security page and in the privacy policy. Recogniz-Me does not announce a certification that an auditor has not observed.

## Article 10 — Subprocessors

The Customer authorises Recogniz-Me to use the subprocessors listed in Annex B. Recogniz-Me imposes on them data-protection obligations equivalent to those of this DPA, to the extent applicable to their service.

Any addition or replacement of a subprocessor that processes Customer Data is notified to the Customer at least `[OBJECTION PERIOD]` before it takes effect, except in a security emergency. The Customer may object for a reasonable data-protection reason. If the parties find no solution, the Customer may stop using the Product concerned and, if the change affects the whole service, terminate the contract.

Recogniz-Me remains liable to the Customer for the performance, by the subprocessor, of the obligations entrusted to it.

## Article 11 — Transfers

Processing takes place mainly in the United States, according to the locations indicated in Annex B. A Customer or Data Subject located in Canada, Quebec, the European Union, the United Kingdom, Cameroon or elsewhere may therefore see their data processed outside their country.

Where the law requires it, Recogniz-Me relies on a recognised transfer mechanism: an adequacy decision, the European Commission’s standard contractual clauses or the United Kingdom equivalent, and, for Quebec, an assessment of privacy factors and a contract governing the provider. Additional measures include encryption, limited access and isolation.

The Customer checks that its own transfers and legal basis are lawful. Recogniz-Me provides, on request to [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com), the information it has on the applicable safeguards.

## Article 12 — Assistance with data-subject rights

If a Data Subject contacts Recogniz-Me to exercise a right relating to a Customer File, Recogniz-Me forwards the request to the Customer and answers it itself only if the law requires it or the Customer instructs it to do so.

Recogniz-Me assists the Customer, as far as possible and taking account of the nature of the processing, in responding to requests for access, rectification, erasure, restriction, objection and portability, and in providing the reasons already stored with the File.

## Article 13 — Impact assessments and consultations

Recogniz-Me provides the Customer, on reasonable request, with the information it has that is necessary for a data-protection impact assessment or a prior consultation of an authority, insofar as that information concerns the processing carried out on behalf of the Customer.

## Article 14 — Data breaches

Recogniz-Me notifies the Customer without undue delay after becoming aware of a Data Breach affecting Customer Data. The notification describes, insofar as these elements are known: the nature of the breach, the categories and approximate number of people and records concerned, the likely consequences, and the measures taken or proposed.

When Recogniz-Me is the processor, the Customer decides on notifications to the authority and to people, unless a legal obligation provides otherwise. Recogniz-Me cooperates reasonably in that process.

## Article 15 — Retention

Recogniz-Me retains Customer Data according to the [retention policy](/legal/retention) and the Integration configuration. The default setting of a File is 36 months, adjustable from 1 to 60 months. Biometric enrolment follows a distinct rule: deletion of the identity File does not revoke the enrolment.

The Customer exports, before the deadline, the items it must keep longer. A legal obligation of the Customer does not by itself suspend the platform’s automatic purge.

## Article 16 — Return and deletion

At the end of the contract, the Customer chooses the return or deletion of Customer Data still held by Recogniz-Me, subject to a legal retention obligation. If no choice is made within `[CHOICE PERIOD AFTER THE END OF THE CONTRACT]`, Recogniz-Me deletes Customer Data still present in the active systems, according to the applicable purge procedure.

Deletion in production does not mean simultaneous erasure of all backups, former storage versions or copies held by subprocessors. Those copies follow their own timelines, which must be confirmed before publication. Recogniz-Me no longer uses those copies for an operational purpose after deletion in the active systems.

Closing an account does not, by itself, immediately purge every File. Deleting a verification deletes neither an attached screening nor a distinct enrolment.

## Article 17 — Audit

The Customer may request the documentary elements reasonably available that attest to compliance with this DPA. An on-site audit or an audit by an independent agent may be organised at most once a year, except where an authority requires it or a breach is established, with reasonable notice, during business hours, at shared cost, and without disrupting the service of other customers or accessing their data.

The Customer protects confidential information obtained during the audit.

## Article 18 — Liability

Each party is liable for breaches attributable to it, under the terms of service and applicable law. No clause excludes liability that cannot be excluded, or limits the mandatory rights of Data Subjects.

## Article 19 — Term, governing law and contact

The DPA takes effect on acceptance and remains in force for as long as Recogniz-Me processes Customer Data. It is governed by the same law as the terms of service, subject to applicable mandatory provisions.

Questions about the DPA, rights and incidents are sent to [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com).

---

## Annex A — Description of the processing

| Element | Content |
|---|---|
| Controller | The Customer |
| Processor | Recogniz-Me |
| Data subjects | Verified, authenticated or screened people, designated by the Customer |
| Purposes | Identity verification, biometric authentication, AML screening, retention and return of Files |
| Data | Identity, document, face, biometrics, consent, signals, screening, decision |
| Operations | Collection, hosting, reading, comparison, screening, return, deletion |
| Duration | Term of the contract, then configured retention, then return or deletion |

## Annex B — Subprocessors

List as of this version. Any addition is notified under Article 10.

| Provider | Role | Data concerned | Main location |
|---|---|---|---|
| Render | Hosting of the API, console, journey and website; session cache | Files, technical logs | Ohio, United States |
| Neon | PostgreSQL database | Files, extracted identities, decisions, consents | `us-east-2` (Ohio), United States |
| Amazon Web Services — S3 | Private storage of images | Document and face photos | `us-east-1` (Virginia), United States |
| Amazon Web Services — Rekognition | Real presence, face comparison, facial reference collection | Face images, document portrait, facial vectors | `us-east-1` (Virginia), United States |
| OpenAI | Reading and analysis of the document image, when this provider is enabled | Document image, extracted text | United States, according to the provider contract |
| OpenSanctions | Matching against lists, when live AML screening is enabled | Name and attributes of the screened subject | According to OpenSanctions |
| Email delivery provider | Messages related to the journey or the account, when this sending is necessary for the service | Email address, recipient name | According to the configured provider |

The Data Subject’s browser may send the real-presence sequence directly to AWS, with an access right limited to a few minutes. Stripe appears in the privacy policy for payment; it processes the card in its own name.

## Annex C — Security measures

The measures in Article 9 apply. They are supplemented by console access controls, key revocation, and limitation of exports to Authorised Users who have the right to them.
