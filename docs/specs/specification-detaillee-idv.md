# Spécification détaillée — Vérification d’identité

**Produit :** Identity & Document Verification (`ProductCode.IDENTITY`)  
**Moteurs :** `vision-1` (document), `bio-1` (visage), `template-1` (authenticité)  
**Version :** 1.0 · **Date :** 27 novembre 2026  
**Statut :** comportement livré dans l’API

**Documents liés :**

- [`specification-fonctionnelle-idv.md`](./specification-fonctionnelle-idv.md) — métier cible
- [`specification-regles-idv.md`](./specification-regles-idv.md) — politique d’organisation
- [`specification-implementation-idv.md`](./specification-implementation-idv.md) — contrat de reconstruction
- [`todo-conformite-canafe-idv.md`](./todo-conformite-canafe-idv.md) — verrous encore à poser
- [`../DocumentIA/specification-detaillee-document-ia.md`](../DocumentIA/specification-detaillee-document-ia.md) — pipeline de lecture
- [`../auth-bio/specification-detaillee-auth.md`](../auth-bio/specification-detaillee-auth.md) — authentification sans pièce, produit séparé

---

## 1. Objet

Ce document fixe le comportement livré du produit Identity & Document Verification : modèle de données, architecture, workflow, cas d’utilisation et règles de gestion.

Le produit permet à une organisation de prouver à distance trois choses, dans cet ordre :

1. la pièce est lisible et appartient au corridor accepté ;
2. la personne est physiquement devant la caméra ;
3. son visage correspond au portrait de la pièce.

Le client crée une session, transmet un lien hébergé, et relit une décision motivée (`approved`, `declined` ou `review`). Il n’opère ni la caméra ni les moteurs.

L’authentification biométrique (visage déjà enrôlé, sans pièce) et le criblage AML sont d’autres produits. Ils n’apparaissent ici que là où ils s’accrochent à une session.

---

## 2. Architecture

Trois cycles. Le parcours web capture. Le moteur tranche en Java. Un modèle de langage ne décide pas.

| Cycle | Qui | Rôle |
|---|---|---|
| A — Contrat | Clé d’API ou console, puis le navigateur de l’applicant | Créer la session, ouvrir le lien, consentir, déposer les images |
| B — Document | API, à la fin de l’upload | Qualité, classification, lecture, MRZ, indicateurs, verdict `vision-1` |
| C — Personne | API + Amazon Rekognition (`us-east-1`) | Liveness actif, comparaison au portrait, verdict `bio-1` |

```
Console :3000  ou  client HTTP
        │  clé ky_test_ / ky_live_  ou session console
        ▼
API Spring :8080
  VerificationsController     /v1/verifications
  FlowController              /v1/flow/{token}
  IdvPolicyService            politique par intégration
  HostedFlowService           parcours
  VisionDocumentPort          lecture vision-1
  IdvDecisionEngine           règles Java
  Rekognition                 liveness + CompareFaces
        │
        ├── MySQL   verifications, médias, signaux, politiques, schémas
        ├── objet privé (object_key, URL signée courte)
        └── webhook VERIFICATION_COMPLETED

Applicant : web/flow, jeton opaque, jamais de clé d’API
```

Le navigateur envoie la vidéo de liveness directement à AWS, avec un rôle STS limité à quelques minutes. L’API ne reçoit pas le flux. Le bac à sable n’appelle ni Rekognition, ni Textract, ni le modèle de vision live : un scénario nommé produit la décision.

Isolation : toute lecture et toute écriture filtre `organization_id`. Une session appartient à l’intégration qui l’a créée. Une clé d’un autre produit reçoit un refus. Une ressource d’une autre organisation répond `404`.

---

## 3. Modèle de données

Chaque dossier porte `organization_id`. Les tables filles le tiennent par `verification_id`. Le catalogue documentaire est commun à la plateforme, sans `organization_id`. Les valeurs d’énumération sont stockées par leur nom ; l’API les rend en minuscules.

### 3.1 Entités

#### `verifications`

Session de vérification. Créée vide : pas d’image, pas d’identité extraite. Elle appartient à l’intégration qui l’a créée. À la création elle fige la politique. Le nom saisi est un indice ; la vérité ensuite est la pièce.

`extracted_identity` est un JSON : `first_name`, `last_name`, `birth_date`, `document_type`, `document_country`, `issuing_jurisdiction`, `document_number`, `expiration_date`. Les dates sont en ISO `yyyy-MM-dd`.

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | uuid | PK. |
| `organization_id` | uuid | NOT NULL. FK `organizations`. |
| `integration_id` | uuid | NOT NULL. FK `integrations`. Périmètre de lecture. |
| `external_id` | varchar(128) | NULL. Référence client. Réutilisable. |
| `status` | `VerificationStatus` | NOT NULL. |
| `applicant_first_name` | varchar(128) | NULL. |
| `applicant_last_name` | varchar(128) | NULL. |
| `applicant_email` | varchar(320) | NULL. |
| `metadata` | text | NULL. JSON borné, rendu tel quel. Pas de secret. |
| `hosted_token_hash` | varchar(64) | NOT NULL. Hash du jeton de lien, pas le jeton. UNIQUE. |
| `hosted_expires_at` | timestamp | NOT NULL. |
| `decision` | `VerificationDecision` | NULL. Posée quand le moteur ou l’analyste tranche. |
| `decision_reasons` | text | NULL. JSON des codes de raison. |
| `rules_version` | varchar(32) | NULL. `vision-1` après le document, `bio-1` après le visage. Bac à sable : `m4-1` ou `m5-1`. |
| `policy_id` | uuid | NULL. FK `idv_policies`. Figé. Absent = plancher plateforme. |
| `policy_version` | int | NULL. Figé avec `policy_id`. |
| `sandbox_scenario` | varchar(64) | NULL. Intégration `test` seulement. |
| `extracted_identity` | text | NULL. JSON lu sur la pièce. |
| `aml_screening_id` | uuid | NULL. Accroche au produit AML. |
| `screening_report` | text | NULL. JSON du rapport de criblage. |
| `document_back_required` | boolean | NOT NULL. Défaut faux. Vrai si le schéma exige le verso. |
| `authenticity_verdict` | varchar(32) | NULL. `conforme`, `suspect`, `unsupported` ou `a_verifier`. |
| `authenticity_document_id` | varchar(128) | NULL. Gabarit comparé. |
| `authenticity_version` | varchar(32) | NULL. `template-1`, écrit seulement si le verdict est `conforme`. |
| `authenticity_score` | double | NULL. Moyenne des zones déjà vues. |
| `authenticity_zone_count` | int | NULL. Nombre de zones entrées dans la moyenne. |
| `created_at` | timestamp | NOT NULL. |
| `updated_at` | timestamp | NOT NULL. |

Index : (`organization_id`, `created_at`), (`organization_id`, `status`), (`integration_id`).

#### `idempotency_keys`

Rejeu de `POST /v1/verifications`. Même clé et même hash renvoient la même session ; même clé et autre hash → `idempotency_key_conflict`.

| Colonne | Type | Contraintes |
|---|---|---|
| `organization_id` | uuid | PK. FK `organizations`. |
| `idempotency_key` | varchar(64) | PK. |
| `request_hash` | varchar(64) | NOT NULL. Hash du corps. |
| `verification_id` | uuid | NOT NULL. Session créée. |
| `created_at` | timestamp | NOT NULL. |

#### `consents`

Une ligne par dossier. Posée avant toute photo. L’adresse IP en clair n’est pas stockée.

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | uuid | PK. |
| `verification_id` | uuid | NOT NULL. FK `verifications`. UNIQUE. |
| `decision` | `ConsentDecision` | NOT NULL. |
| `text_version` | varchar(64) | NOT NULL. `consent-v1`. |
| `accepted_at` | timestamp | NOT NULL. Horodatage du choix, accepté ou refusé. |
| `ip_hash` | varchar(64) | NULL. Empreinte. |
| `user_agent` | varchar(512) | NULL. |

#### `verification_media`

Un essai de capture. L’URL permanente n’existe pas. La lecture passe par une URL signée courte. Un webhook ne porte jamais cette URL.

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | uuid | PK. |
| `verification_id` | uuid | NOT NULL. FK `verifications`. UNIQUE avec `kind` et `attempt`. |
| `kind` | `MediaKind` | NOT NULL. |
| `attempt` | int | NOT NULL. Compteur de cette face, à partir de 1. |
| `object_key` | varchar(512) | NOT NULL. |
| `content_type` | varchar(64) | NULL. Posé à l’acceptation. |
| `byte_size` | bigint | NULL. Posé à l’acceptation. |
| `status` | `MediaStatus` | NOT NULL. |
| `created_at` | timestamp | NOT NULL. |

#### `verification_signals`

Un signal n’est pas une décision. Codes du moteur : `liveness_pass`, `liveness_fail`, `face_match_pass`, `face_match_borderline`, `face_match_fail`, `document_expired`, `unsupported_document`, `document_fields_incomplete`, `mrz_unavailable`, `ocr_analyze_id`, `ocr_detect_text`, `provider_unavailable`, `consent_declined`, `capture_attempts_exceeded`, et les raisons `vision-1` (`IMAGE_TOO_BLURRY`, `DOCUMENT_SIDE_MISMATCH`, `DOCUMENT_UNKNOWN`, `MISSING_REQUIRED_FIELD`, `MRZ_MISMATCH`, `LOW_OCR_CONFIDENCE`, `SUSPICIOUS_INDICATOR`, `LOW_CONFIDENCE`).

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | uuid | PK. |
| `verification_id` | uuid | NOT NULL. FK `verifications`. |
| `code` | varchar(64) | NOT NULL. |
| `outcome` | `SignalOutcome` | NOT NULL. |
| `score` | double | NULL. Confiance 0–1 quand le signal en a une. |
| `created_at` | timestamp | NOT NULL. |

Index : (`verification_id`).

#### `verification_liveness_checks`

Un essai Face Liveness. La vidéo n’est pas stockée ici : le navigateur l’envoie à Rekognition. `billed` passe à vrai seulement à `completed`.

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | uuid | PK. |
| `verification_id` | uuid | NOT NULL. FK `verifications`. UNIQUE avec `attempt`. |
| `attempt` | int | NOT NULL. |
| `session_id` | varchar(64) | NOT NULL. Session Rekognition. |
| `region` | varchar(32) | NOT NULL. `us-east-1`. |
| `expires_at` | timestamp | NOT NULL. |
| `status` | `LivenessCheckStatus` | NOT NULL. |
| `confidence` | double | NULL. Score AWS / 100, posé à la complétion. |
| `billed` | boolean | NOT NULL. Défaut faux. |
| `created_at` | timestamp | NOT NULL. |

Index : (`verification_id`, `status`).

#### `verification_document_analyses`

Lecture d’une face. Une ligne par couple (dossier, côté).

| Colonne | Type | Contraintes |
|---|---|---|
| `verification_id` | uuid | PK. FK `verifications`. |
| `side` | varchar(16) | PK. `FRONT` ou `BACK`. |
| `schema_version_id` | uuid | NULL. FK `document_definition_versions`. |
| `provider` | varchar(32) | NOT NULL. |
| `model_id` | varchar(64) | NOT NULL. |
| `detection_json` | text | NULL. Présence et cadrage. |
| `classification_json` | text | NULL. Code de pièce et confiance. |
| `fields_json` | text | NULL. Champs lus. |
| `mrz_json` | text | NULL. Zone machine et chiffres de contrôle. |
| `validation_json` | text | NULL. Règles L3 / L5. |
| `indicators_json` | text | NULL. Indices suspects. |
| `scores_json` | text | NULL. Bandes et confiances. |
| `created_at` | timestamp | NOT NULL. |

#### `idv_policies`

Une version publiée des seuils, par intégration. La présence d’une ligne n’est pas obligatoire : sans version active, la session est décidée avec le plancher plateforme. Publier retire l’activité de la précédente sans l’effacer.

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | uuid | PK. |
| `organization_id` | uuid | NOT NULL. FK `organizations`. |
| `integration_id` | uuid | NULL. FK `integrations`. Intégration concernée. |
| `version` | int | NOT NULL. UNIQUE avec `integration_id`. |
| `active` | boolean | NOT NULL. Une seule version active par intégration. |
| `active_marker` | varchar(36) | NULL. `integration_id` tant que `active`, sinon NULL. UNIQUE. |
| `expired_outcome` | `VerificationDecision` | NOT NULL. `declined` ou `review`. |
| `attempts_outcome` | `VerificationDecision` | NOT NULL. `declined` ou `review`. |
| `ocr_review_at` | decimal(4,3) | NOT NULL. De 0,700 à 0,950. |
| `liveness_pass_at` | decimal(4,3) | NOT NULL. De 0,800 à 0,990. |
| `face_match_fail_at` | decimal(4,3) | NOT NULL. De 0,750 à 0,980. Strictement inférieur à `face_match_pass_at`. |
| `face_match_pass_at` | decimal(4,3) | NOT NULL. De 0,900 à 0,990. |
| `link_ttl_seconds` | int | NOT NULL. De 900 à 259 200. |
| `max_capture_attempts` | int | NOT NULL. De 1 à 5. |
| `max_liveness_attempts` | int | NOT NULL. De 1 à 5. |
| `screening_enabled` | boolean | NOT NULL. Défaut faux. |
| `screening_on_match` | `IdentityScreeningEffect` | NOT NULL. Défaut `review`. |
| `enrollment_enabled` | boolean | NOT NULL. Défaut faux. Enrôlement du visage à l’approbation. |
| `published_at` | timestamp | NOT NULL. |
| `published_by` | uuid | NOT NULL. Membre. Le nom n’est pas copié dans le journal métier. |

Index : (`organization_id`), (`integration_id`).

#### `idv_policy_documents`

Corridor d’une version de politique. Une publication sans ligne est refusée. Le code doit exister dans le catalogue actif.

| Colonne | Type | Contraintes |
|---|---|---|
| `policy_id` | uuid | PK. FK `idv_policies`. |
| `definition_code` | varchar(64) | PK. Code du catalogue, par exemple `QUEBEC_DRIVER_LICENSE`. |

#### `document_definitions`

Édition d’une pièce, une ligne par face. L’organisation coche dans ce catalogue. Elle ne crée pas un schéma.

Éditions actives livrées : `QUEBEC_DRIVER_LICENSE` (CA, permis, recto et verso, sans MRZ), `PASSPORT_TD3` (spécimen ICAO `UT`, recto, TD3), `CANADA_PERMANENT_RESIDENT` (CA, titre de séjour, recto et verso, TD1 au verso).

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | uuid | PK. |
| `code` | varchar(64) | NOT NULL. UNIQUE avec `side`. |
| `country` | varchar(2) | NOT NULL. ISO-2. |
| `document_type` | varchar(32) | NOT NULL. |
| `side` | varchar(16) | NOT NULL. `FRONT` ou `BACK`. |
| `mrz_format` | `MrzFormat` | NOT NULL. |
| `enabled` | boolean | NOT NULL. |
| `created_at` | timestamp | NOT NULL. |
| `updated_at` | timestamp | NOT NULL. |

#### `document_definition_versions`

Version immuable d’une définition. Une seule version `active` par définition : `active_marker` porte l’`id` de cette version.

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | uuid | PK. |
| `definition_id` | uuid | NOT NULL. FK `document_definitions`. UNIQUE avec `version`. |
| `version` | varchar(32) | NOT NULL. |
| `status` | `SchemaStatus` | NOT NULL. |
| `schema_json` | text | NOT NULL. Schéma lu par le pipeline. |
| `activated_at` | timestamp | NULL. |
| `retired_at` | timestamp | NULL. |
| `active_marker` | varchar(36) | NULL. `id` tant que `active`, sinon NULL. UNIQUE. |

#### `document_fields`

Champ attendu d’une version de schéma.

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | uuid | PK. |
| `version_id` | uuid | NOT NULL. FK `document_definition_versions`. UNIQUE avec `name`. |
| `name` | varchar(64) | NOT NULL. |
| `value_type` | `FieldValueType` | NOT NULL. |
| `required` | boolean | NOT NULL. |
| `field_order` | int | NOT NULL. |
| `normalizer` | varchar(32) | NULL. |
| `formats` | varchar(255) | NULL. Formats de date acceptés, séparés. |

#### `document_validation_rules`

Règle déterministe d’une version de schéma. Le modèle de vision ne l’évalue pas.

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | uuid | PK. |
| `version_id` | uuid | NOT NULL. FK `document_definition_versions`. |
| `level` | `RuleLevel` | NOT NULL. |
| `code` | varchar(64) | NOT NULL. |
| `expression` | varchar(255) | NOT NULL. |
| `severity` | `RuleSeverity` | NOT NULL. |

Index : (`version_id`).

### 3.2 Énumérations

#### `VerificationStatus`

Cycle de la session. Annulable : `created`, `pending_consent`, `pending_applicant`, `document`, `recapture_requested`, `selfie`. Une nouvelle capture s’arrête à `review`, `approved`, `declined`, `expired`, `cancelled`. `processing` laisse la décision s’écrire. `review` se tranche encore par l’analyste.

| Valeur | Sens |
|---|---|
| `created` | Dossier ouvert, lien émis, jamais ouvert. |
| `pending_consent` | Lien ouvert. Le consentement n’est pas encore répondu. |
| `pending_applicant` | Consentement accepté. La caméra n’a pas commencé. |
| `document` | En attente d’une pièce acceptable. |
| `recapture_requested` | Photo à refaire sur la même session. |
| `selfie` | Pièce acceptable. En attente du visage. |
| `processing` | Médias reçus, décision en cours. |
| `review` | La machine ne tranche pas seule. Un analyste approuve ou refuse. |
| `approved` | Identité vérifiée. |
| `declined` | Consentement refusé ou décision négative. |
| `expired` | Lien périmé. |
| `cancelled` | Annulé par l’organisation. Lien révoqué. |

#### `VerificationDecision`

Issue écrite sur la session. Le statut terminal reprend ce nom.

| Valeur | Sens |
|---|---|
| `approved` | Le dossier est assez sûr pour une décision automatique, ou l’analyste a approuvé. |
| `declined` | Refus motivé. |
| `review` | Bande grise. En attente d’un analyste. |

#### `ConsentDecision`

Choix de l’applicant sur le texte `consent-v1`.

| Valeur | Sens |
|---|---|
| `accepted` | La capture peut commencer. |
| `declined` | La session passe `declined`, raison `consent_declined`. Aucune photo. |

#### `MediaKind`

Face déposée.

| Valeur | Sens |
|---|---|
| `document` | Recto de la pièce. |
| `document_back` | Verso. Demandé seulement si le schéma l’exige. |
| `selfie` | Image du visage comparée au portrait. |

#### `MediaStatus`

État du fichier stocké.

| Valeur | Sens |
|---|---|
| `pending` | Objet réservé, pas encore accepté. |
| `accepted` | Fichier reçu. `content_type` et `byte_size` sont posés. |
| `rejected_quality` | Rejeté par les mesures de qualité. |

#### `SignalOutcome`

Résultat d’une étape. Il ne décide pas à la place du moteur.

| Valeur | Sens |
|---|---|
| `pass` | L’étape a réussi. |
| `fail` | L’étape a échoué, ou elle motive une revue. |
| `unavailable` | L’étape ne s’applique pas. Exemple : MRZ absente sur un schéma `none`. |

#### `LivenessCheckStatus`

État d’un essai de présence.

| Valeur | Sens |
|---|---|
| `open` | Session Rekognition créée, résultat pas encore lu. |
| `completed` | Résultat lu. `confidence` est posée. `billed` passe à vrai. |
| `expired` | L’essai n’est plus utilisable. |

#### `MrzFormat`

Zone machine attendue par le schéma.

| Valeur | Sens |
|---|---|
| `none` | Pas de MRZ. Le signal `mrz_unavailable` seul ne refuse pas. |
| `td1` | Trois lignes de 30 caractères. Verso du titre de résident permanent. |
| `td2` | Deux lignes de 36 caractères. |
| `td3` | Deux lignes de 44 caractères. Passeport. |

#### `FieldValueType`

Type d’un champ du schéma.

| Valeur | Sens |
|---|---|
| `string` | Texte libre. |
| `name` | Nom, normalisable ICAO. |
| `date` | Date, normalisée en ISO. |
| `sex` | Sexe imprimé. |
| `country` | Pays. |
| `nationality` | Nationalité. |
| `document_number` | Numéro unique de la pièce. |
| `address` | Adresse. |
| `postal_code` | Code postal. |
| `mrz` | Zone machine brute. |

#### `SchemaStatus`

Cycle d’une version de schéma.

| Valeur | Sens |
|---|---|
| `draft` | Pas encore lisible par le parcours. |
| `active` | Version que le pipeline utilise. Une seule par définition. |
| `retired` | Retirée. Les analyses déjà écrites gardent leur `schema_version_id`. |

#### `RuleLevel`

Niveau d’une règle de validation documentaire.

| Valeur | Sens |
|---|---|
| `l3` | Cohérence entre champs normalisés. |
| `l5` | Contrôle complémentaire du schéma. |

#### `RuleSeverity`

Gravité d’une règle de schéma.

| Valeur | Sens |
|---|---|
| `error` | Écart bloquant pour une bande haute. |
| `warning` | Écart signalé. La bande haute exige l’absence d’avertissement. |

#### `IdentityScreeningEffect`

Effet d’un criblage attaché sur la décision d’identité. Le criblage lui-même est le produit AML.

| Valeur | Sens |
|---|---|
| `ignore` | La décision d’identité reste celle du moteur. |
| `review` | Un signalement fait passer la session en `review`. Défaut. |
| `block` | Un signalement fait passer la session en `declined`. |

---

## 4. Workflow

```
CREATED
  │ ouverture du lien
  ▼
PENDING_CONSENT
  │ accepté                         │ refusé
  ▼                                 ▼
PENDING_APPLICANT                 DECLINED (consent_declined)
  │ première photo
  ▼
DOCUMENT  ←→  RECAPTURE_REQUESTED
  │ pièce acceptée, verso inclus si le schéma l’exige
  ▼
SELFIE
  │ liveness + comparaison
  ▼
PROCESSING
  ├─ APPROVED
  ├─ DECLINED
  └─ REVIEW ── revue humaine ── APPROVED ou DECLINED

Depuis un statut annulable : CANCELLED
Lien dépassé : EXPIRED
```

1. `POST /v1/verifications` (clé du produit `IDENTITY`) crée le dossier, hash le jeton, copie `policy_id`, `policy_version` et la durée de lien de la politique active. Sans politique publiée, les constantes plateforme s’appliquent et `policy_version` reste vide.
2. `GET /v1/flow/{token}` passe `CREATED` à `PENDING_CONSENT`. Un jeton inconnu, expiré, ou qui appartient à une session d’authentification, ne révèle pas le dossier d’identité.
3. `POST /v1/flow/{token}/consent` avec `accepted` ou `declined`. Le refus est terminal, raison `consent_declined`. Aucune photo n’est demandée.
4. `POST .../document/uploads` ouvre une URL signée. Le navigateur dépose l’objet. `POST .../document/complete` lance la lecture. Même enchaînement pour le verso (`DOCUMENT_BACK`).
5. `decideVision` rend `PASS`, `REJECT`, `REVIEW` ou `RECAPTURE`. `RECAPTURE` ne pose pas de décision : le statut revient à `RECAPTURE_REQUESTED` et l’essai suivant incrémente `attempt`.
6. `POST .../liveness/session` ouvre une session Rekognition. `POST .../liveness/complete` lit le score, compare le visage au portrait, appelle `applyFace`, écrit `bio-1`, et émet le webhook si la décision est terminale.
7. `POST /v1/verifications/{id}/review` avec `approved` ou `declined`, seulement depuis `REVIEW`.
8. `POST /v1/verifications/{id}/cancel` révoque le lien tant que le statut est annulable.

Le bac à sable (`IntegrationMode.TEST`) court-circuite les moteurs. `IdvDecisionEngine.decide(scenario)` reconnaît `approved` (défaut), `unsupported`, `expired`, `liveness_fail`, `mismatch`, `review`, `screening_nora`.

---

## 5. Cas d’utilisation

| ID | Cas | Acteur | Préconditions | Résultat |
|---|---|---|---|---|
| CU-01 | Créer une session | Backend ou console | Intégration du produit Identité | `CREATED`, lien, politique figée. Champs optionnels : référence, prénom, nom, e-mail, métadonnées, scénario sandbox. `Idempotency-Key` rejoue la même création. Le nom saisi n’est pas une preuve. |
| CU-02 | Ouvrir le lien | Applicant | Jeton valide, lien non expiré | `PENDING_CONSENT` si le statut était `CREATED`. Lien dépassé : `EXPIRED`, aucune capture. |
| CU-03 | Consentir | Applicant | Statut `PENDING_CONSENT` | Acceptation : ligne `consents` (`consent-v1`, horodatage, empreinte d’IP, user-agent), statut `PENDING_APPLICANT`. Refus : `DECLINED` / `consent_declined`. |
| CU-04 | Déposer le recto | Applicant | Consentement accepté | Média `DOCUMENT` en `PENDING`, puis `ACCEPTED` ou `REJECTED_QUALITY`. Analyse sur le schéma actif. Hors corridor : `DECLINED` / `unsupported_document`. Schéma à verso : `document_back_required`, le parcours redemande `DOCUMENT_BACK` avant le visage. |
| CU-05 | Recapture | Applicant | Qualité, côté ou cadrage insuffisant | Même session, nouvel `attempt` sur la même face. Au plafond : `attempts_outcome`, raison `capture_attempts_exceeded`. |
| CU-06 | Prouver la présence et le visage | Applicant puis système | Pièce acceptée, essais de liveness restants | Session `OPEN` en `us-east-1`. Confiance ≥ seuil : `liveness_pass`. En dessous, ou défi non réussi : `DECLINED` / `liveness_fail`. Puis similarité selfie ↔ portrait. Un essai n’est facturé qu’une fois `COMPLETED`. |
| CU-07 | Décision automatique | Système | Document en `PASS`, visage au-dessus du seuil d’approbation | `APPROVED`, raisons `liveness_pass` et `face_match_pass`, identité extraite conservée. Webhook `VERIFICATION_COMPLETED`. |
| CU-08 | Revue | Analyste (clé ou console) | Statut `REVIEW` | Médias signés, signaux, identité, `rules_version`, `policy_version`. Corps `{decision: approved\|declined}`. Un dossier déjà tranché ne se rouvre pas. |
| CU-09 | Annuler | Organisation | Statut annulable | `CANCELLED`, lien mort. Interdit pendant `PROCESSING` et après une décision. |
| CU-10 | Lire le résultat | Backend ou console | Même organisation et même intégration | `GET /v1/verifications/{id}`, liste (`status`, curseur, `limit` défaut 20). `GET .../media/{kind}` : URL signée d’un média `ACCEPTED` seulement. |
| CU-11 | Publier la politique | Propriétaire ou admin (`POLICY_WRITE`) | Valeurs dans les bornes du §6.1, au moins un document du catalogue actif | Nouvelle version. L’ancienne passe inactive sans être effacée. Les sessions déjà créées gardent leur `policy_id`. |
| CU-12 | Bac à sable | Backend, clé `ky_test_` | Intégration `TEST` | Aucun appel fournisseur. Le scénario fixe décision, signaux et identité fictive. |

**Création (`CU-01`)**

`POST /v1/verifications`

```json
{
  "external_id": "client-4821",
  "applicant": {
    "first_name": "Amina",
    "last_name": "Ngo",
    "email": "amina@example.com"
  },
  "metadata": { "channel": "mobile" },
  "sandbox_scenario": "approved"
}
```

`sandbox_scenario` n’a d’effet qu’en `TEST`. En `LIVE`, les moteurs lisent les images.

**Revue (`CU-08`)**

`POST /v1/verifications/{id}/review`

```json
{ "decision": "approved" }
```

**Politique (`CU-11`)**

`GET /v1/console/identity/policy` renvoie `source` (`platform` ou `organization`), le profil, les documents cochés, le parcours, et `bounds` pour que l’écran bloque une saisie hors plage avant l’envoi. `POST` du même chemin publie. Une publication identique à la version active ne crée pas de ligne.

**Scénarios sandbox (`CU-12`)**

| Scénario | Décision | Raison principale | Identité |
|---|---|---|---|
| `approved` (défaut) | `APPROVED` | `liveness_pass`, `face_match_pass` | Marie Dupont, passeport FR |
| `unsupported` | `DECLINED` | `unsupported_document` | vide |
| `expired` | `DECLINED` | `document_expired` | vide |
| `liveness_fail` | `DECLINED` | `liveness_fail` | vide |
| `mismatch` | `DECLINED` | `face_match_fail` | vide |
| `review` | `REVIEW` | `mrz_unavailable` | Marie Dupont |
| `screening_nora` | `APPROVED` | `liveness_pass`, `face_match_pass` | Nora Potentialexample, pour exercer le criblage |

---

## 6. Règles de gestion

Le Java tranche. L’écran de règles publie des bornes. Deux numéros coexistent sur la session : `rules_version` (moteur) et `policy_version` (intégration). La décision relit la politique figée à la création, même si une version plus récente a été publiée pendant le parcours.

### 6.1 Plancher plateforme

Une publication peut resserrer. Sous le plancher, l’API refuse et nomme le champ.

| Paramètre | Plancher | Plafond | Défaut |
|---|---|---|---|
| `ocr_review_at` | 0,70 | 0,95 | 0,70 |
| `liveness_pass_at` | 0,80 | 0,99 | 0,80 |
| `face_match_fail_at` | 0,75 | 0,98 | 0,75 |
| `face_match_pass_at` | 0,90 | 0,99 | 0,90 |
| `link_ttl_seconds` | 900 | 259 200 | 3 600 |
| essais photo | 1 | 5 | 3 |
| essais de liveness | 1 | 5 | 3 |
| `expired_outcome` | `DECLINED` ou `REVIEW` | | `DECLINED` |
| `attempts_outcome` | `DECLINED` ou `REVIEW` | | `DECLINED` |

`face_match_fail_at` est strictement inférieur à `face_match_pass_at`. Approuver une pièce expirée est refusé. Le texte `consent-v1` n’est pas un champ de politique.

### 6.2 Chaîne documentaire `vision-1`

La première condition vraie fixe l’issue. Les conditions suivantes s’ajoutent aux raisons.

| Ordre | Condition | Issue |
|---|---|---|
| 1 | Image illisible | Recapture (`IMAGE_TOO_BLURRY` ou motif de capture) |
| 2 | Mauvais côté | Revue `DOCUMENT_SIDE_MISMATCH` |
| 3 | Date d’expiration passée | Refus ou revue selon `expired_outcome`, raison `document_expired` |
| 4 | Classe inconnue | Refus `DOCUMENT_UNKNOWN` |
| 5 | Type connu hors corridor de la politique | Refus `unsupported_document` |
| 6 | Champ requis absent | Revue `MISSING_REQUIRED_FIELD` |
| 7 | MRZ en échec | Revue `MRZ_MISMATCH` |
| 8 | Confiance d’un champ requis sous `ocr_review_at` | Revue `LOW_OCR_CONFIDENCE` |
| 9 | Indicateur suspect | Revue `SUSPICIOUS_INDICATOR` |
| 10 | Bande haute, aucune erreur, aucun avertissement | Approuvé |
| 11 | Reste | Revue `LOW_CONFIDENCE` |

Règles qui accompagnent cette chaîne :

- Une MRZ absente sur un schéma `NONE` (permis du Québec) produit `mrz_unavailable`. Ce signal seul ne refuse pas et n’envoie pas en revue.
- Un fournisseur indisponible produit une revue `provider_unavailable`. Ce n’est pas une approbation.
- Le chemin live historique exige prénom, nom, date de naissance, numéro et date d’expiration. L’un manquant envoie en revue `document_fields_incomplete` sur ce chemin.
- Le consentement refusé reste `consent_declined`, hors de cette chaîne.
- Au plafond photo, l’issue est `attempts_outcome`, raison `capture_attempts_exceeded`.

### 6.3 Chaîne visage `bio-1`

Elle ne démarre que si le document n’a pas déjà refusé ou demandé une recapture.

| Condition | Issue |
|---|---|
| Liveness absent, défi non réussi, ou score sous le seuil | Refus `liveness_fail` |
| Similarité sous le seuil de refus | Refus `face_match_fail` |
| Similarité sous le seuil d’approbation | Revue `face_match_borderline` |
| Présence et similarité au-dessus des seuils | Approuvé, raisons `liveness_pass` et `face_match_pass` |

Le seuil est appliqué dans `IdvDecisionEngine`, pas dans l’adaptateur AWS. Un statut Rekognition réussi avec une confiance sous le seuil reste un échec. Le score de similarité nul ou absent est traité comme 0.

### 6.4 Authenticité `template-1`

`recordAuthenticity` fige le verdict sur la session. Le score stocké est la moyenne pondérée des zones déjà vues.

| Verdict | Effet |
|---|---|
| `conforme` | `authenticity_version = template-1`. N’approuve pas à lui seul |
| `suspect` | Bloque l’approbation |
| `unsupported` | Bloque l’approbation |
| `a_verifier` | Bloque l’approbation |
| absent | `applyReview(APPROVED)` refuse : preuve manquante. Le moteur n’en fait pas un refus `authenticity_failed` |

### 6.5 Politique, catalogue, produits voisins

- Une version active par intégration. Publier crée la version suivante et retire l’activité de la précédente.
- Le corridor se coche dans le catalogue `ACTIVE`. Décocher un type produit `unsupported_document` sur les sessions suivantes. Les sessions déjà ouvertes gardent la liste de leur version.
- Le verso n’est pas une case séparée. S’il existe dans la définition active, le parcours le demande.
- `screening_on_match` : `IGNORE` laisse la décision IDV, `REVIEW` la fait passer en revue, `BLOCK` la fait refuser. Le criblage lui-même est le produit AML.
- `enrollment_enabled` prépare l’enrôlement du visage à l’approbation, pour le produit d’authentification. Il ne remplace pas la comparaison à la pièce.
- Le texte de consentement affiché est celui du parcours, version `consent-v1`. Une nouvelle rédaction sera `consent-v2`. L’ancienne ligne de consentement n’est pas réécrite.

### 6.6 Sécurité des données

- Journaux : identifiants techniques. Pas de nom, de numéro de pièce, de jeton, de clé, de numéro de carte.
- Médias dans un espace privé. URL signée courte. Pas d’URL dans un webhook.
- Consentement enregistré avant toute photo.
- Le bac à sable n’envoie aucune image à un fournisseur.
- HTTPS hors local. Limitation de débit sur la création de vérification.

---

## 7. Hors de ce document

- Verrou « approuvé seulement si pièce authentique, non expirée, et visage concordant » : [`todo-conformite-canafe-idv.md`](./todo-conformite-canafe-idv.md). Aujourd’hui une revue humaine peut encore confirmer une zone grise, et une expiration peut être configurée en revue.
- CNI et passeports hors du catalogue actif. Ajouter un pays est un chantier de schéma Document IA, pas un réglage de politique.
- Adresse, profession, bénéficiaire effectif, personnes politiquement exposées, déclaration de soupçon : à la charge du client, ou du produit AML pour le criblage.
- Marque du tenant sur le parcours, langue forcée, URL de retour : pas dans cette version.
- SDK natif iOS / Android : le parcours hébergé est le canal livré.
