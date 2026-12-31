# Privacy policy — Recogniz-Me

**Product:** Recogniz-Me — identity verification, biometric authentication and AML screening  
**Version:** 1.0  
**Date:** 20 December 2026  
**Status:** draft under review. Services have not launched yet. This text is not authoritative.  
**Personal data contact:** [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com)  
**General contact:** [contact@recogniz-me.com](mailto:contact@recogniz-me.com)  
**Website:** [https://recogniz-me.com](https://recogniz-me.com)

Related documents:

- [Terms of service](/legal/terms)
- [Data processing agreement (DPA)](/legal/dpa)
- [Data retention policy](/legal/retention)

---

## 1. This policy in brief

Recogniz-Me provides businesses with three sold services: remote identity verification, authentication of a person already verified, and screening of an identity against sanctions lists and politically exposed persons.

Two situations are distinct:

1. **You are a customer, a website visitor, or a console user.** Recogniz-Me then decides why and how your data is processed. We are the **controller**.
2. **A company sent you a link to verify your identity.** That company decides the purpose. Recogniz-Me processes your data **on its behalf**, as a **processor**. Also read that company’s privacy policy.

We do not sell your data. We do not use it for advertising. We do not train a model on our customers’ documents, faces or identities without a separate and specific written agreement.

Biometric data (face, real presence, comparison with the portrait) is processed only after **explicit consent**, collected before any capture.

---

## 2. Who we are

**Recogniz-Me** (“we”, “our”) operates the platform accessible in particular through:

- the public website;
- the customer console;
- the hosted verification journey;
- the API.

The publisher of the platform is:

| | |
|---|---|
| Legal name | `[LEGAL NAME]` |
| Legal form | `[LEGAL FORM]` |
| Registration number | `[REGISTRATION NUMBER]` |
| Registered office | `[REGISTERED OFFICE ADDRESS]` |
| Personal data email | [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com) |
| General email | [contact@recogniz-me.com](mailto:contact@recogniz-me.com) |
| Person responsible for the protection of personal information | `[NAME]`, `[TITLE]` |
| Data protection officer | `[DPO NAME, or “not appointed”]` |
| Representative in the European Union | `[NAME AND ADDRESS, or “not appointed”]` |
| Representative in the United Kingdom | `[NAME AND ADDRESS, or “not appointed”]` |

Any request relating to personal data is made to [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com).

---

## 3. Definitions

| Term | Meaning in this policy |
|---|---|
| **Customer** | The organisation that opens a Recogniz-Me account and requests a verification, an authentication or a screening. |
| **Console user** | The natural person who signs in to the console on behalf of a Customer. |
| **Verified Person** | The natural person whose identity, face or name is submitted to the service, at a Customer’s request. |
| **Visitor** | Any person who consults the public website or writes through the contact form. |
| **Personal data** | Any information relating to an identified or identifiable natural person. |
| **Biometric data** | Data resulting from specific technical processing, relating to a person’s physical characteristics, which allows or confirms unique identification — here, the captured face, proof of real presence, and comparison with the document portrait or an enrolment. |
| **Controller** | The party that determines the purposes and means of the processing. |
| **Processor** | The party that processes data on behalf of the controller, on instruction. |
| **Subprocessor** | A provider to whom Recogniz-Me entrusts part of the processing. |
| **Decision** | The result returned to the Customer: approved, declined, review, recapture requested, expired or cancelled, with the associated reasons. |

---

## 4. Scope

This policy applies to:

- the Recogniz-Me public website;
- the creation and use of a console account;
- the hosted journey opened by a verification or authentication link;
- API calls and notifications (webhooks) related to these services;
- exchanges with us (contact, support, rights requests, vulnerability report).

It does not replace:

- the privacy policy of the Customer who asked you to verify yourself;
- the data processing agreement concluded with the Customer;
- the policies of subprocessors, for processing they carry out in their own name (for example card payment).

The sandbox returns simulated results. It must receive **no real personal data**.

---

## 5. Our principles

We apply the following principles:

1. **Limited purpose.** A document and a face are used to verify an identity, authenticate a person already enrolled, or screen a name. They are not used to build a biometric database detached from that purpose, or to monitor a person without their knowledge.
2. **Minimisation.** We collect what the check requires. Technical logs carry identifiers, statuses and durations — no name, no document number, no image.
3. **Transparency.** The subprocessors that see an image or an identity are named. Retention periods are written down.
4. **Consent before capture.** No document or face photo is taken before the person’s explicit choice, in the language of the journey.
5. **Isolation.** One organisation sees nothing of another. A foreign resource responds as a non-existent resource.
6. **Bounded retention.** A file has an end date. At the deadline, the media and the file are erased, unless a contrary legal obligation falls on the Customer or on us.
7. **Honesty about compliance.** We announce neither SOC 2, nor ISO 27001, nor a real-presence detection certification, nor compliance that an auditor has not observed. We do not display a subprocessor’s certification logo as if it were ours.

---

## 6. Who decides the processing

### 6.1 Recogniz-Me as controller

We are the controller for:

- website visitors and people who write to us;
- console users (account, authentication, billing, log of sensitive actions);
- platform security, abuse prevention, and defence of our rights;
- legal obligations that fall on us in our own right (accounting, response to an authority when the law requires it).

### 6.2 Recogniz-Me as processor

For Verified Persons, the **Customer is the controller**. The Customer chooses whom to verify, for which purpose (entering a relationship, KYC / AML obligation, fraud prevention, re-authentication), and which legal basis applies.

Recogniz-Me:

- acts only on the Customer’s instructions, within the limits of the subscribed service and the processing agreement;
- returns to the Customer the decision, the reasons, and — depending on the configuration — the elements of the file;
- does not use this data to prospect the Verified Person, or to sell them a product.

The Verified Person first exercises rights with the Customer. If the Customer does not respond, the person may write to us: we relay the request and carry out the Customer’s instruction, or we answer directly when the law requires it.

### 6.3 What the Customer must tell the Verified Person

Before sending a link, the Customer informs the person:

- that a provider, Recogniz-Me, will process their document and face on its behalf;
- of the purpose of the verification;
- of the legal basis it relies on;
- of the period for which it will keep the file on its side;
- of the means of exercising rights with it.

The Recogniz-Me journey also collects explicit consent to biometric processing, before any capture.

---

## 7. Data we process

### 7.1 Website visitors

| Category | Examples | Source |
|---|---|---|
| Contact data | Name, business email, company, message content | Contact form or email |
| Technical consultation data | IP address, browser type, pages requested, timestamp — in hosting logs, for security and operation | Automatic collection |

The public website is static. It does not set an audience-measurement or advertising cookie. No third-party tracker is loaded. Fonts are served from our domain. Language is inferred from the preferences sent by the browser.

### 7.2 Console users

| Category | Examples |
|---|---|
| Account identity | Name, email address |
| Authentication | Password stored as a hash; the secret is never stored in clear text. When two-factor authentication is enabled, a one-time code is sent by email and kept only as a hash for the duration of the challenge |
| Organisation | Organisation name, role, invitations |
| Security | Sessions, sign-in attempts, second factor when it is enabled |
| Billing | Payment identifiers at the provider, top-up and consumption history. **No bank card number is stored by Recogniz-Me.** |
| Activity log | Sensitive actions (key creation, policy publication, file review, deletion), without the content of documents |

API keys are stored as hashes. The secret is displayed only once, at creation.

### 7.3 Verified Persons — identity verification

Collected from the Customer, the Verified Person, or produced by the service:

| Category | Examples |
|---|---|
| Data transmitted by the Customer at creation | Internal reference, first name, last name, email, metadata — the entered name is not proof of identity |
| Consent | Decision (accepted or refused), date and time, version of the text, IP address fingerprint, user agent. The clear IP address is not kept on the consent record |
| Document images | Front, and back when the document requires it |
| Face image or sequence | Selfie and elements of the real-presence check |
| Identity read from the document | Name, date of birth, document type, issuing country and authority, number, expiry date, machine-readable zone (MRZ) or barcode data when the document carries it |
| Technical checks | Image quality, classification, authenticity, MRZ consistency, visual fraud indicators, presence and facial similarity scores |
| Device and network risk | Condensed technical fingerprint, IP address hash, country and network type, risk codes (automation, virtual camera, velocity, VPN, Tor, hosting). The clear IP address lives only for the duration of the check |
| Decision | Status, reasons, engine versions (`vision-1`, `template-1`, `bio-1`), analyst identity in the event of review, timestamps |
| Retention | End date of file retention, set by the integration policy |

### 7.4 Verified Persons — biometric authentication

When the Customer uses this sold service:

| Category | Examples |
|---|---|
| Enrolment | Customer reference, link to the source identity verification, face identifier in the organisation’s biometric collection |
| Facial vector | Technical representation of the face, kept by the biometric provider, not reversible into a photograph |
| Session | Consent, presence challenge, audit selfie, score, decision, reasons |

The question asked is: *is this face the announced reference?* The service does not answer *who is this face?* and does not return a list of people.

### 7.5 Screened persons — AML screening

When the Customer uses this sold service:

| Category | Examples |
|---|---|
| Subject | Name, middle name, date of birth, nationality, country of residence, document number |
| Result | Matches, category (sanction, politically exposed person, close associate, disqualification), source, score, explanatory features, decision, analyst qualification |

The score measures a resemblance of name and attributes. It is not a probability that the person is the listed person.

### 7.6 Data we do not collect for the identity service

- Health data, racial or ethnic origin, political opinions, religious beliefs, sexual life — unless they appear incidentally on a presented document, in which case they are read only to the extent the document check requires, and are not subject to any separate processing.
- Bank card number of the Verified Person.
- Notification content: webhooks carry the decision and identifiers, never a photo or an attachment.

---

## 8. Biometric data

Comparison of the face with the document portrait, the real-presence check, and authentication of a person already enrolled constitute processing of **biometric data**. Depending on the country, this data is sensitive data or a special category.

### 8.1 What we do

- Capture a face and verify that a real person is in front of the camera.
- Compare that face with the portrait read from the identity document.
- When biometric authentication is enabled: enrol a reference after an approved identity verification, then compare a new face with **that** reference only.
- Return a score, a signal and a decision to the Customer.

### 8.2 What we do not do

- Identify a person in a crowd or in an open database (free “1:N”).
- Sell, rent or disclose biometric templates for commercial purposes unrelated to the service.
- Enrol a face during a simple identity verification, unless the Customer has enabled biometric authentication and the enrolment conditions are met.
- Keep a facial vector after revocation or replacement of the enrolment: deletion at the biometric provider is requested without delay.

### 8.3 Consent

Biometric processing relies on the **explicit consent** of the Verified Person, collected at the start of the journey, before the camera is opened.

The following are kept: the decision, the timestamp, the version of the accepted text, an IP address fingerprint, and the user agent. A refusal closes the session. **No capture takes place.**

The person may withdraw consent. Withdrawal does not erase the lawfulness of processing already carried out. It may prevent the verification from being completed. For a session already closed, the request is addressed first to the responsible Customer.

The Customer uses the service only for people who have been informed and who can consent. The service is not intended for children. See section 16.

### 8.4 Specific biometric laws

In some states (notably Illinois — BIPA, Texas, Washington), specific rules apply to biometric identifiers: written notice, consent, retention period, prohibition of sale. When the service is offered to people located in those jurisdictions, the Customer and Recogniz-Me apply those requirements. Biometric templates are destroyed no later than the end of the file retention period, or earlier if applicable law requires it, and in any event when they are no longer necessary for the purpose.

---

## 9. Why we process this data, and on what basis

### 9.1 When Recogniz-Me is the controller

| Purpose | Data | Legal basis (GDPR / equivalent principles) |
|---|---|---|
| Provide the website and answer messages | Contact, message | Pre-contractual measures; legitimate interest in responding |
| Create and secure console accounts | Account, authentication, logs | Performance of the contract; legitimate interest in securing the service |
| Bill the Customer | Billing data, consumption | Performance of the contract; legal accounting obligation |
| Ensure security, prevent fraud and abuse | Technical logs, access traces | Legitimate interest |
| Comply with the law, answer an authority, defend a right | Strictly necessary data | Legal obligation; legitimate interest |
| Improve the service through aggregated statistics, without re-identifying a person | Anonymised or aggregated data | Legitimate interest |

### 9.2 When Recogniz-Me is the processor

| Purpose | Data | Basis |
|---|---|---|
| Verify an identity at the Customer’s request | Document, face, read identity, signals, decision | Customer instructions. The Customer determines its own basis: consent, legal obligation (KYC / AML), legitimate interest, or performance of a contract with the person |
| Process biometric data | Face, presence, comparison | Explicit consent collected on the journey, in addition to the basis retained by the Customer |
| Authenticate a person already verified | Enrolment, face, presence | Customer instructions and the person’s consent |
| Screen an identity | Name and attributes, list results | Customer instructions, generally a Customer AML legal obligation |
| Allow the Customer to justify a decision | File, reasons, engine versions, review | Customer instructions and the Customer’s compliance needs |
| Detect document fraud or impersonation | Images, signals, device risk | Customer instructions |

We do not take, in the Customer’s place, the decision to enter or not enter a relationship with the person. The Recogniz-Me decision is an element of assessment returned to the Customer.

### 9.3 Model training

Customer and Verified Person data **is not used** to train a model, except under a separate specific written agreement and a valid legal basis. Subprocessors are bound by equivalent commitments for processing carried out on our behalf. A provider must not reuse images transmitted to it to improve its own consumer models, when its processing contract prohibits it — this point is checked before any addition to the subprocessor list.

---

## 10. Automated decision

The service produces a decision by combining automated checks: document quality and reading, authenticity, expiry, real presence, facial similarity, and where applicable device risk or screening.

- Some files are decided automatically (approved or declined).
- Some are sent to **review**: a Customer analyst examines the file and decides.
- An unusable photo leads to a **recapture**, which is not a decision.

The Verified Person may ask the **Customer**:

- for an explanation of the logic of the decision concerning them;
- for human re-examination, where applicable law provides for it;
- to put forward their point of view.

Recogniz-Me assists the Customer in providing the reasons already stored with the file (stable codes, with no personal data in the reason label).

---

## 11. Recipients

### 11.1 The Customer

The Customer who opened the session receives the decision, the reasons, and the file elements to which its role gives access (including, from the console, media through a short-lived signed link). The images are intended for that company.

### 11.2 Subprocessors

We use providers to host, store, read a document, check a face, send an email, collect a payment, or query a list. They act only to provide their part of the service, on the basis of a contract.

List as of this version. Any addition is notified to Customers with a period allowing objection, in accordance with the processing agreement.

| Provider | Role | Data concerned | Main location |
|---|---|---|---|
| **Render** | Hosting of the API, console, journey and website; session cache | Account data, files, technical logs | Ohio, United States |
| **Neon** | PostgreSQL database | Accounts, files, extracted identities, decisions, consents | `us-east-2` region (Ohio), United States |
| **Amazon Web Services — S3** | Private storage of images | Document and face photos | Virginia (`us-east-1`), United States |
| **Amazon Web Services — Rekognition** | Real presence (*Face Liveness*), face comparison (*CompareFaces*), and, for authentication, facial reference collection | Face images, document portrait, facial vectors | Virginia (`us-east-1`), United States |
| **OpenAI** | Reading and analysis of the document image (vision engine), when this provider is enabled | Document image, extracted text | United States, according to the provider contract |
| **Stripe** | Card payment and top-up confirmation | Customer billing data; Stripe processes the card in its own name | According to Stripe |
| **OpenSanctions** | Matching against lists, when live AML screening is enabled | Name and attributes of the screened subject | According to OpenSanctions |
| **Email delivery provider** | Account messages (address verification, invitation, reset, two-factor code) | Email address, recipient name | According to the configured provider |

The Verified Person’s browser may send the real-presence sequence directly to AWS, with an access right limited to a few minutes. The Recogniz-Me API does not receive this video stream.

The website home page already names the subcontracted processing. If a marketing page and this policy differ, **this policy and the processing agreement prevail**.

### 11.3 Other recipients

- Authorities, courts or regulators, when the law requires it.
- Advisers (lawyer, auditor) bound by secrecy, strictly to the extent necessary.
- An acquirer, in the event of a merger, sale or reorganisation, provided the data remains subject to equivalent commitments.

We do not sell personal data. We do not share it for targeted advertising.

---

## 12. Transfers outside the country of residence

The processing described above takes place **mainly in the United States** (hosting, database, image storage, biometric services and, where applicable, document reading).

A Verified Person or a Customer located in Canada, Quebec, the European Union, the United Kingdom, Cameroon or elsewhere may therefore see their data processed in a country whose law differs from theirs.

Where the law requires it, these transfers rely on a recognised mechanism, including:

- an adequacy decision, where one exists;
- the European Commission’s standard contractual clauses, or the United Kingdom equivalent;
- for Quebec, an assessment of privacy factors before communicating personal information outside the province, and a contract governing the provider;
- reasonable additional measures (encryption in transit and at rest, limited access, isolation).

The detail of the safeguards applicable to a Customer is provided in the processing agreement, on request to [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com).

---

## 13. Retention periods

We keep data for as long as necessary for the purpose, then we erase or anonymise it.

| Data | Period |
|---|---|
| Hosted journey link | **1 hour**, then invalid |
| Console session | Duration of the session, then expiry |
| Document and face images, extracted identity, signals, consent, decision | Period set by the integration policy: **36 months by default**, adjustable by the Customer between **1 and 60 months**. At the deadline, the file and media are deleted |
| File after deletion requested by the Customer | Deletion of media and the file, subject to a contrary Customer instruction or a legal obligation |
| Biometric enrolment and facial vector | Lifetime of the active record. Deletion of the vector upon revocation or replacement |
| AML screening | Same duration rule as the integration policy, 36 months by default |
| Activity log (sensitive actions) | **12 months** by default |
| Technical logs | Short operational period, without identity personal data |
| Raw body of a network-risk provider, if it is one day called | At most **30 days**; the IP address is not stored in clear text |
| Contact messages | The time needed to handle the request, then limited archiving if a contractual follow-up or a dispute requires it |
| Billing data | Applicable legal accounting period |
| Console account | Duration of the relationship, then deletion or anonymisation after closure, subject to logs and accounting records |

The Customer remains responsible for the period during which **it** keeps, on its side, the export or the decision received. Some AML obligations require the Customer to retain data longer than the platform. In that case, the Customer exports the file before the deadline and keeps it itself. Deletion of a Recogniz-Me account is not, by itself, the file the Customer must be able to show its regulator.

At the end of the contract, Customer data is deleted or returned, at the Customer’s choice, subject to legal retention obligations.

---

## 14. Security

Measures in place, also described on the Security page:

- isolation by organisation; another Customer’s resource responds `404`;
- HTTPS for all exchanges;
- encryption at rest of media and the database, provided by the underlying storage;
- media in private storage; no permanent URL; consultation through a short-lived signed link;
- no media in business API responses or in webhooks;
- API keys and passwords stored as hashes;
- distinct *sandbox* and *live* keys;
- logs without a name, document number, image or secret;
- least privilege on internal access;
- journey links with a short lifetime, invalidated after use.

No system is infallible. In the event of a personal data breach, we:

- investigate and contain the incident;
- notify the Customer concerned **without undue delay**;
- when we are the controller, notify the competent authority and, if the law requires it, the people concerned, within the applicable deadlines (notably 72 hours for a notification to the authority under the GDPR, where the risk justifies it).

To report a vulnerability: [contact@recogniz-me.com](mailto:contact@recogniz-me.com). We do not pursue a person acting in good faith who has warned us.

---

## 15. Your rights

Depending on your place of residence, you may have all or some of the following rights:

- **access**: know whether we process data concerning you, and obtain a copy;
- **rectification** of inaccurate data;
- **erasure**;
- **restriction** of processing;
- **objection** to processing based on legitimate interest;
- **portability**, when processing is automated and based on consent or contract;
- **withdrawal of consent**, without effect on processing already carried out;
- **instructions** on the fate of your data after death, where Quebec law or an equivalent law provides for them;
- **complaint** to a supervisory authority.

### 15.1 How to exercise a right

Write to [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com).

- If you are a **Visitor** or a **console user**, we handle the request ourselves.
- If you are a **Verified Person**, contact first the company that asked you to verify yourself. It decides the purpose. Tell us the name of that company and, if you have it, the session identifier. We forward the request and carry out the Customer’s instruction.

We may ask for proportionate proof of identity, so as not to disclose one person’s file to another. We do not ask, for this sole verification of the requester’s identity, for a new complete copy of a document if other elements are sufficient.

Response time: **one month** in principle, extendable where the law allows because of complexity or the number of requests. In Quebec, the period applicable to an access or rectification request is that of the *Act respecting the protection of personal information in the private sector*.

We do not discriminate against a person who exercises their rights.

### 15.2 Authorities

| Residence | Authority |
|---|---|
| Quebec | Commission d’accès à l’information du Québec |
| Canada (outside Quebec) | Office of the Privacy Commissioner of Canada |
| European Union | Supervisory authority of the Member State of residence, work, or the place of the breach |
| United Kingdom | Information Commissioner’s Office (ICO) |
| Cameroon and other countries | Competent national authority, where one exists |

You may also contact the authority without writing to us first. We would, however, prefer to be able to correct a problem if it is reported to us.

---

## 16. Minors

The service is intended for professional Customers and Verified Persons able to consent. It is not intended for children.

We do not knowingly collect data of a child under 14 (Quebec) or under 16 (default GDPR threshold, or a lower national threshold where it applies) without the authorisation of the holder of parental authority, collected by the Customer under its responsibility.

If we learn that a file concerns a minor outside that framework, we report it to the Customer and delete the data when the law or the Customer’s instruction requires it.

---

## 17. Cookies and trackers

| Surface | Trackers |
|---|---|
| Public website | No audience-measurement or advertising cookie. Fonts served from our domain |
| Console | Session cookie strictly necessary for sign-in. It never authenticates the public API |
| Hosted journey | Link token in the URL; no advertising cookie |
| Payment | The payment provider may set its own cookies on its pages, according to its policy |

We do not use the *Global Privacy Control* signal for advertising, because the service has no advertising.

---

## 18. Notices by place of residence

### 18.1 Canada — PIPEDA

Recogniz-Me subscribes to the PIPEDA principles for processing for which it is responsible: accountability, identifying purposes, consent, limiting collection, limiting use, disclosure and retention, accuracy, safeguards, openness, access, and the ability to challenge compliance.

The Customer that collects information for a verification remains responsible for its own PIPEDA compliance.

### 18.2 Quebec — Law 25

For personal information of people located in Quebec:

- the person responsible for the protection of personal information is `[NAME]`, `[TITLE]`, reachable at [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com);
- collection by technological means (camera, device fingerprint) is preceded by clear information;
- biometric information is processed with the person’s explicit consent, for a determined purpose;
- any confidentiality incident presenting a risk of serious injury is reported to the Commission d’accès à l’information and to the people concerned, in accordance with the law;
- a communication outside Quebec is subject to an assessment of privacy factors;
- the person may request cessation of dissemination, de-indexing or re-indexing, in the cases provided by law — these rights mainly concern publications, and the identity service does not publish a file.

### 18.3 European Union and United Kingdom — GDPR / UK GDPR

The legal bases are in section 9. The rights are in section 15. Transfers outside the EEA / United Kingdom are in section 12.

When Recogniz-Me acts as processor, the processing contract within the meaning of Article 28 GDPR is the data processing agreement.

### 18.4 Cameroon and other corridor countries

When the presented document is a Cameroonian passport, or when the person is in a country whose local law applies, Recogniz-Me processes the data according to this policy and the Customer’s instructions. The Customer checks that its own legal basis and transfers are lawful under local law.

### 18.5 United States

If the service is offered to residents of states with a general law (California — CCPA/CPRA, and similar laws):

- we do not sell personal information and we do not share it for cross-context behavioural advertising;
- the categories collected are those in section 7;
- access, deletion, correction and non-discrimination rights are exercised at [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com);
- an authorised agent may submit a request, subject to proof of authorisation.

The biometric laws of some states are addressed in section 8.4.

---

## 19. Customer obligations

The Customer undertakes to:

- send a link only to an informed person;
- not use the service to monitor a person without their knowledge;
- not put real personal data in the sandbox;
- configure a retention period suited to its obligations;
- answer Verified Persons’ rights requests;
- protect its organisation’s console access and API keys;
- not attempt to re-identify a person from a vector or a hash.

Use contrary to these obligations may lead to immediate suspension of access.

---

## 20. Changes

We may update this policy when the service, the subprocessors or the law change. The date at the top of the document is authoritative for the version.

A substantial change is notified to Customers before it takes effect, with a reasonable period. For a Verified Person, the applicable version is the one online at the time of the journey, whose consent-text version is kept with the session.

Earlier versions are provided on request to [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com).

---

## 21. Contact

| Subject | Address |
|---|---|
| Publisher | `[LEGAL NAME]`, `[REGISTERED OFFICE ADDRESS]` |
| Personal data, rights, incident | [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com) |
| General questions, security, vulnerability | [contact@recogniz-me.com](mailto:contact@recogniz-me.com) |
| Signable processing agreement | [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com) |

Please indicate, for a request relating to a verification: the name of the company that sent the link, the approximate date, and any session identifier you have. Do not send a photo of an identity document by email, unless we expressly ask you to in order to verify your identity as part of a rights request.

---

## Annex A — Journey consent text (reference)

The text presented to the Verified Person must remain aligned with this policy. Working wording, to be frozen with the `consentTextVersion` version before go-live:

> By continuing, you agree that your identity document, your face and the technical data of this session will be processed by Recogniz-Me on behalf of the company that sent you this link, in order to verify your identity. This includes a real-presence check and a comparison of your face with the portrait on the document, which constitute processing of biometric data. Your images are transmitted to that company. You may refuse: no photo will be taken. To learn more, read the Recogniz-Me privacy policy and that of the company.

A refusal closes the session without capture.
