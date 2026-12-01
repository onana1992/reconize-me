# Spécification détaillée — AD5 Lectures au niveau statut

**Produit :** Recogniz-Me, administration de la plateforme  
**Palier :** AD5  
**Version :** 1.0  
**Date :** 29 novembre 2026  
**Document qui prime :** [`cahier-des-charges-administration.md`](./cahier-des-charges-administration.md)  
**Ordre :** [`roadmap-implementation-admin.md`](./roadmap-implementation-admin.md)  
**Contrats déjà livrés :** AD1 à AD4

AD5 ouvre la plateforme sans montrer une personne. Les trois rôles reçoivent la même forme de réponse. Une fiche de ce palier porte des identifiants, des statuts, des décisions, des raisons, des versions, des scores et des catégories. Elle ne porte ni nom, ni date de naissance, ni numéro de pièce, ni image, ni secret.

La colonne `organizations.status` est créée ici, défaut `active`. L’effet de la suspension est AD7. Le motif, les médias, la révocation, la relance et l’avoir restent hors de ce palier. Ces lectures n’écrivent pas le journal : l’ouverture d’un extrait, qui elle journalise, est AD6.

---

## 1. Cas d’utilisation

| ID | Cas | Acteur | Résultat |
|---|---|---|---|
| CU-01 | Lister les organisations | Les trois rôles | Nom, slug, date, statut, solde, nombre d’intégrations. |
| CU-02 | Ouvrir une organisation | Les trois rôles | Membres (e-mail, rôle client, état), intégrations par préfixe, compteurs, dix dernières écritures. |
| CU-03 | Lire un dossier | Les trois rôles | Fiche statut. Le même identifiant d’une autre organisation est lisible. |
| CU-04 | Lire les clés | Les trois rôles | Préfixe, produit, mode, révocation. Pas le secret. |
| CU-05 | Lire les webhooks | Les trois rôles | `failed` par défaut. `delivered` sur demande. Pas de relance. |
| CU-06 | Lire la facturation | Les trois rôles | Prix publié, packs, soldes, consommation. Pas d’écriture. |
| CU-07 | Lire les référentiels | Les trois rôles | Catalogue, gabarits, trois planchers. Un `POST` sur ces chemins n’existe pas. |

---

## 2. Modèle

Migration `V67__organization_status.sql`.

```sql
ALTER TABLE organizations ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'active';
```

Valeurs : `active`, `suspended`. Les lignes déjà là deviennent `active`. Aucune route de ce palier n’écrit `suspended`.

---

## 3. API

Toutes les routes sont `GET`, sous `/v1/admin`, session staff, les trois rôles. `limit` vaut 50 par défaut, 100 au plus. `before` est une date exclusive sur `created_at`. Les filtres absents ne filtrent pas.

| Route | Filtres | Corps |
|---|---|---|
| `/organizations` | `status` | `organizations[]` : id, name, slug, status, created_at, balance_minor, integration_count |
| `/organizations/{id}` | | Membres, intégrations, compteurs, ledger |
| `/verifications` | `organization_id`, `integration_id`, `status`, `before` | Fiches statut |
| `/verifications/{id}` | | Une fiche |
| `/authentications` | mêmes filtres | Sessions, sans `face_id` |
| `/authentications/{id}` | | Une session |
| `/enrollments` | `organization_id`, `status`, `before` | Sans `face_id` |
| `/enrollments/{id}` | | Un enrôlement |
| `/screenings` | `organization_id`, `integration_id`, `status`, `before` | Sans le sujet |
| `/screenings/{id}` | | Fiche plus correspondances (catégorie, score, qualification). Pas de nom |
| `/integrations` | | organization, produit, mode, préfixe, `revoked`, date |
| `/webhooks` | `status` défaut `failed`, `organization_id` | type, tentatives, dernière erreur, date. Pas le corps |
| `/billing` | | devise, `identity_amount_minor`, packs, soldes, consommation des débits |
| `/references/documents` | | code, pays, type, côté, version active |
| `/references/templates` | | `document_id`, version, `checksum_present` |
| `/references/floors` | | trois fiches |

Inconnu : `404`. Filtre illisible : `400` `validation_error`. Sans session : `401`.

### 3.1 Fiche vérification

Champs rendus : identifiants d’organisation et d’intégration, `external_id`, statut, décision, raisons, `rules_version`, `policy_version`, scénario bac à sable, verdict d’authenticité, score, nombre de zones, identifiant de gabarit, identifiant de criblage, dates.

Champs absents, y compris imbriqués : `first_name`, `last_name`, `birth_date`, `date_of_birth`, `document_number`, `id_number`, `hosted_token_hash`, `hosted_url`, `extracted_identity`, `metadata`, toute URL de média.

La fiche authentification ajoute `match_score`, `policy_version`, moteur, essais, `failure_reason`. Elle n’a pas `face_id`.

La fiche AML ajoute moteur, versions, issue, et pour chaque correspondance la catégorie, le score et la qualification. Elle n’a pas le nom listé, les alias, ni la date de naissance.

### 3.2 Fiche organisation

Membres : e-mail du compte client, rôle, état. Pas le prénom. Intégrations : produit, mode, nom, préfixe, `revoked`. Compteurs : vérifications, authentifications, criblages. Ledger : type, montant, solde après, produit, date. Dix lignes au plus, les plus récentes. Pas d’identifiant Stripe.

### 3.3 Planchers

Les nombres sont ceux déjà appliqués par le code, pas une copie saisie dans l’écran.

| Identité | Min | Max | Défaut |
|---|---|---|---|
| `ocr_review_at` | 0,70 | 0,95 | 0,70 |
| `liveness_pass_at` | 0,80 | 0,99 | 0,80 |
| `face_match_fail_at` | 0,75 | 0,98 | 0,75 |
| `face_match_pass_at` | 0,90 | 0,99 | 0,90 |

Durée de lien : 900 à 259 200 secondes. Essais photo et liveness : 1 à 5, défaut 3.

Authentification : approbation plancher 0,90, revue plancher 0,80, présence 0,80, présence non désactivable.

AML : revue défaut 0,70 (bornes 0,50–0,85), confirmation défaut 0,95 (plancher 0,90), sanction non retirable.

### 3.4 Facturation

`identity_amount_minor` et les packs viennent de `kyc.billing`. L’écran ne les écrit pas. Le solde vient de `credit_accounts`. La consommation est la somme des écritures `DEBIT` par produit.

---

## 4. Écrans

Navigation : Organisations, Dossiers, Intégrations, Webhooks, Facturation, Référentiels, en plus d’Accueil, Journal et Équipe.

Les listes ont un filtre par formulaire. Aucun bouton Suspendre, Révoquer, Relancer ou Avoir. L’accueil ne compte pas encore les volumes : ces compteurs sont AD10.

Le gabarit affiche l’identifiant et si la somme est présente. Il n’affiche pas la photo de spécimen dans ce palier : la photo n’est pas un secret, mais elle ne fait pas partie de la réponse JSON de statut.

---

## 5. Règles

| ID | Règle |
|---|---|
| **RG-AD5-01** | Les trois rôles reçoivent les mêmes champs. |
| **RG-AD5-02** | Le sérialiseur de ce palier n’a pas les champs d’identité, le jeton hébergé, le `FaceId`, le corps de webhook, ni le secret de clé. |
| **RG-AD5-03** | Une ressource d’une autre organisation est lisible ici. Le cookie client sur `/v1/console/**` reste borné à son organisation. |
| **RG-AD5-04** | `POST /v1/admin/references/floors` n’est pas une route. La réponse est 405. |
| **RG-AD5-05** | `organizations.status` existe et vaut `active` tant qu’AD7 ne le change pas. |
| **RG-AD5-06** | Ces lectures n’écrivent ni `staff_audit_events` ni `audit_events`. |

---

## 6. Preuves

| # | Disposition | Attendu |
|---|---|---|
| 1 | Fiche vérification, support puis administrateur | Ni prénom, ni nom, ni date de naissance, ni numéro, ni URL de média, ni jeton. |
| 2 | Liste des clés | Le secret entier est absent. Le préfixe est présent. |
| 3 | `GET /v1/admin/references/floors` | 0,70 / 0,80 / 0,90 pour l’identité. |
| 4 | `POST /v1/admin/references/floors` avec session | 405. |
| 5 | Dossier de l’organisation A | Lu par le staff. Le cookie console de l’organisation B reçoit 404. |

---

## 7. Hors de ce palier

| Sujet | Palier |
|---|---|
| Motif, extraits, médias, journal client | AD6 |
| Suspension effective | AD7 |
| Révocation | AD8 |
| Relance | AD9 |
| Avoir et compteurs d’accueil | AD10 |
