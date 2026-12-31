# Data retention policy — Recogniz-Me

**Version:** 0.1 · **Date:** 21 December 2026  
**Status:** draft under review. Services have not launched yet. This text is not authoritative.  
**Publisher:** `[LEGAL NAME]` · **Contact:** [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com)

This policy supplements the [Recogniz-Me privacy policy](/legal/privacy). It describes how long data is retained on the platform, from which date, and how to request deletion. The [data processing agreement](/legal/dpa) governs the Customer’s instructions and the fate of data at the end of the contract.

## 1. Who sets the periods?

For verifications and other processing carried out at a Customer’s request, that Customer defines the purpose and the necessary duration. Recogniz-Me acts as processor and applies the policy of the integration associated with the file. For its own processing, including account management, billing and support, Recogniz-Me determines the periods according to the purpose and applicable obligations.

The default setting is a product configuration, not a period imposed by law. The Customer chooses the shortest period compatible with its obligations and does not send real data to the sandbox.

## 2. Periods applied on the platform

- **Identity verification file: 36 months by default, adjustable from 1 to 60 months.** A deadline is calculated at creation, then recalculated from the first recorded decision. A later revision of the decision does not restart the period. The rule covers the file, including extracted fields, analyses, signals, consent, device checks and document or face captures still present in the file.
- **Biometric authentication session: 36 months by default, adjustable from 1 to 60 months, from session creation** for new sessions. This covers the decision, checks and session captures still present. The enrolled facial reference follows a distinct rule (§ 3).
- **AML screening file: 36 months by default, adjustable from 1 to 60 months, from creation.** This covers the submitted data, the result and the recorded matches. A screening linked to a verification has its own deadline: deleting the verification is not enough to delete the screening.
- **Audit log events: 12 months by default, from recording.** They are purged separately. Deletion of a file may leave an audit trace of the action, without keeping the file itself. This period does not automatically apply to the host’s technical logs.
- **Hosted links: 1 hour by default.** For identity verification, the validity period is configurable from 15 minutes to 72 hours. Expiry of the link blocks access to the journey; it does not delete the file or the data already collected.

A policy change does not automatically recalculate deadlines already recorded. To establish the date applicable to a file, refer to its retention deadline (`retained_until`, when it is displayed or returned). Verification files migrated from the former rule may keep a deadline calculated over five years.

## 3. Biometric enrolment

When biometric authentication is enabled and a facial reference is enrolled, it is distinct from the identity file and authentication sessions. **Purging the original file does not revoke the enrolment.** If the reference is no longer needed, the Customer must revoke the enrolment separately.

Revocation or replacement triggers deletion of the former reference in the facial collection. The historical record and audit traces remain distinct from the facial vector. No maximum automatic purge period for the enrolment record is set in this version of the policy.

## 4. Account, support and billing data

- **Accounts and access:** retained to administer the account for as long as the relationship is active. At closure, the treatment of residual data and the deletion schedule must be confirmed according to the category and the contract. Disabling access is not deletion of its data.
- **Support and privacy requests:** retained to handle the request, follow it up and, if necessary, establish proof of its handling or manage a complaint. The archiving period must be validated before publication.
- **Billing and transactions:** the required records are retained according to the accounting and tax obligations applicable to the entity that invoices. They follow a rule distinct from identity files.
- **Technical logs:** retained for operations and security. The period depends on each system’s settings; it must be confirmed separately from the audit log period.

## 5. Deletion, backups and providers

A daily task processes files that have reached their deadline and deletes their application records and associated media objects in active storage. The deadline makes the file eligible for purge; deletion does not necessarily occur at the exact time of the deadline. A Customer user with the required rights may also delete a file before that deadline from the console.

Deletion in production does not mean that data disappears simultaneously from all backups, former storage versions or copies held by providers. Their own timelines must be confirmed according to production configurations and applicable agreements. No single period is announced for those copies. In the event of a legal retention obligation, the scope, duration and access restrictions must be documented; the Customer must not assume that automatic purge will be suspended.

## 6. Export, end of contract and requests

The Customer may export selected identity files still retained, and available captures, before their deadline. It is the Customer’s responsibility to check the content of the export and keep its copy for the required period. For example, if a rule applicable to the Customer requires five years of retention, the default setting of 36 months is not enough: the Customer must configure a suitable period where possible or export the required items before the purge.

At the end of the contract, the return or deletion terms are defined in the data processing agreement. Closing an account must not be interpreted as an immediate purge of every file. For an export, early deletion or a retention exception, contact [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com) before the deadline. If a company asked you to verify your identity, contact that company first; Recogniz-Me assists it in handling your request.
