# Spécification détaillée — AD6 Extraits et médias

**Produit :** Recogniz-Me, administration de la plateforme  
**Palier :** AD6  
**Version :** 1.0  
**Date :** 29 novembre 2026  
**Document qui prime :** [`cahier-des-charges-administration.md`](./cahier-des-charges-administration.md)  
**Ordre :** [`roadmap-implementation-admin.md`](./roadmap-implementation-admin.md)  
**Contrats déjà livrés :** AD1 à AD5

AD6 ouvre l’identité, la capture et le sujet AML sur une route distincte de la fiche statut. La conformité et l’administrateur saisissent un motif. Le support reste sur la fiche d’AD5. La ligne de journal est écrite avant le corps, et elle ne contient pas ce corps.

Les lectures `GET` d’AD5 ne changent pas. Elles n’écrivent toujours pas le journal.

---

## 1. Cas d’utilisation

| ID | Cas | Acteur | Résultat |
|---|---|---|---|
| CU-01 | Ouvrir les extraits d’une vérification | Conformité ou administrateur | Motif non vide. Prénom, nom, date de naissance, type, pays, numéro, expiration, médias acceptés. |
| CU-02 | Ouvrir une authentification | Conformité ou administrateur | Capture du défi et photo de référence. Pas de `FaceId`. |
| CU-03 | Ouvrir un enrôlement | Conformité ou administrateur | Photo de référence issue de la vérification source. Pas de `FaceId`. |
| CU-04 | Ouvrir un criblage | Conformité ou administrateur | Sujet et correspondances détaillées. Pas la réponse fournisseur. |
| CU-05 | Lire un média | Le compte qui vient de l’ouvrir | Une fois. Le second appel ne renvoie plus les octets. |
| CU-06 | Lire le journal client | Conformité ou administrateur | Les événements d’**une** organisation, depuis sa fiche. |
| CU-07 | Rester au statut | Support | Refus sur l’extrait, le média et le journal client. Aucune ligne d’ouverture. |

Un dossier inconnu répond `404`. Cette absence n’écrit pas de ligne.

---

## 2. Workflow

```
POST /v1/admin/{verifications|authentications|enrollments|screenings}/{id}/extract
    ├─ support ──────────────► 403, aucune ligne
    ├─ motif vide ou absent ─► 400 validation_error, aucune ligne
    ├─ id inconnu ───────────► 404, aucune ligne
    └─ conformité ou administrateur, motif tenu
           ├─ INSERT staff.extract_opened (id + motif, pas le contenu)
           ├─ émission des jetons de média, s’il y a un objet accepté
           └─ 200, le corps

GET /v1/admin/media/{token}
    ├─ support ──────────────► 403, jeton intact
    ├─ autre compte, ou jeton déjà pris, ou expiré ► 404
    └─ le compte émetteur, première fois
           ├─ le jeton passe à consommé
           ├─ INSERT staff.media_opened (kind + id, pas l’URL)
           └─ 200, les octets

GET /v1/admin/organizations/{id}/audit
    ├─ support ► 403
    └─ conformité ou administrateur ► 200
       aucune ligne staff, le payload client n’est pas recopié
```

---

## 3. Modèle

Migration `V68__staff_media_grants.sql`. Table `staff_media_grants`. Aucune colonne nouvelle sur les dossiers. Aucune écriture dans `audit_events` depuis ces routes.

| Colonne | Type | Contraintes |
|---|---|---|
| `token` | `VARCHAR(64)` | PK. Jeton opaque, 24 caractères url-safe. |
| `staff_user_id` | `CHAR(36)` | NOT NULL. FK `staff_users`. Le compte qui a ouvert. |
| `organization_id` | `CHAR(36)` | Nullable. |
| `object_key` | `VARCHAR(512)` | NOT NULL. Reste dans cette table. |
| `content_type` | `VARCHAR(128)` | NOT NULL. |
| `resource_type` | `VARCHAR(32)` | NOT NULL. |
| `resource_id` | `VARCHAR(64)` | NOT NULL. |
| `kind` | `VARCHAR(32)` | NOT NULL. |
| `expires_at` | `TIMESTAMP(6)` | NOT NULL. Deux minutes après l’émission. |
| `consumed_at` | `TIMESTAMP(6)` | Nullable. Posé au premier `GET` réussi dans le contrôle d’accès. |
| `created_at` | `TIMESTAMP(6)` | NOT NULL. |

Le jeton n’est pas une URL signée de stockage. Le stockage n’est pas exposé.

Journal staff, via le helper d’AD3 :

| Action | `resource_type` | `resource_id` | `reason` | `payload` |
|---|---|---|---|---|
| `staff.extract_opened` | `verification`, `authentication`, `enrollment` ou `screening` | l’id du dossier | le motif | `{ "verification_id": "…" }` ou l’équivalent |
| `staff.media_opened` | le même type | le même id | null | `{ "kind": "document" }` |

Le payload ne porte ni numéro, ni nom, ni date de naissance, ni image, ni jeton, ni `object_key`.

---

## 4. API

Session staff. Le rôle est relu. Le corps d’ouverture est `{ "reason": "…" }`. Le motif, une fois tronqué de ses espaces, fait entre 1 et 500 caractères.

| Route | Rôles | Corps |
|---|---|---|
| `POST /verifications/{id}/extract` | conformité, administrateur | `applicant`, `identity`, `media[]` |
| `POST /authentications/{id}/extract` | idem | `capture`, `reference`. Pas de `face_id` |
| `POST /enrollments/{id}/extract` | idem | `reference`. Pas de `face_id` |
| `POST /screenings/{id}/extract` | idem | `subject`, `hits[]`. Pas de `provider_response` |
| `GET /media/{token}` | le compte émetteur | octets, `Content-Type` de l’objet, `Cache-Control: no-store` |
| `GET /organizations/{id}/audit` | conformité, administrateur | `events`, `next_cursor`. Même forme que le journal console |

`identity` reprend les clés déjà extraites : `first_name`, `last_name`, `birth_date`, `document_type`, `document_country`, `issuing_jurisdiction`, `document_number`, `expiration_date`. `applicant` reprend le prénom, le nom et l’e-mail déclarés.

`media[]`, `capture` et `reference` sont `{ "kind", "url", "expires_at" }`. `url` vaut `/v1/admin/media/{token}`. Les kinds d’une vérification sont `document`, `document_back`, `selfie`, le dernier objet `accepted` de chaque kind. La capture d’authentification est le dernier `selfie` accepté. La référence est le `selfie` accepté de la vérification source de l’enrôlement. Un dossier sans objet répond quand même `200` : la ligne d’ouverture existe, la liste de médias est vide.

`hits[]` porte `entity_id`, `category`, `categories`, `score`, `listed_name`, `matched_name`, `aliases`, `birth_dates`, `countries`, `datasets`, `features`, `disposition`.

`subject` porte le prénom, le nom, le deuxième prénom, la date de naissance, la nationalité, le pays de résidence, le numéro et le type.

Le journal client filtre par l’organisation du chemin. `limit` vaut 50 par défaut, 100 au plus. `cursor` est l’id exclusif déjà rendu. Un curseur illisible est `400`. Une organisation inconnue est `404`.

Le jeton de lien hébergé, son hash, le secret de clé et la clé OpenSanctions ne sont pas des champs.

Sans session : `401`. Support : `403`. Motif illisible : `400` `validation_error`.

---

## 5. Écrans

La liste des dossiers reste au niveau statut. La fiche d’AD5 reste affichée pour les trois rôles.

Sous cette fiche, la conformité et l’administrateur ont un champ Motif et le bouton « Ouvrir les extraits ». Le support voit la phrase de réserve, pas le champ. Après l’ouverture, les extraits s’affichent. Chaque média est une image chargée une fois par l’application, qui appelle le jeton avec la session.

La fiche organisation gagne un lien « Journal client » pour la conformité et l’administrateur. La page liste les événements de cette organisation. Le support qui ouvre l’adresse reçoit le refus.

Le journal staff affiche « Ouverture d’extrait » et « Ouverture de média ». Il n’affiche pas l’URL.

Aucun bouton n’approuve, ne refuse, ni ne qualifie.

---

## 6. Règles

| ID | Règle |
|---|---|
| **RG-AD6-01** | Le support reçoit `403` sur l’extrait, le média et le journal client. Aucune ligne `staff.extract_opened` n’est écrite. |
| **RG-AD6-02** | Un motif vide, absent ou fait d’espaces est `400`. Aucune ligne. Au-delà de 500 caractères : `400`. |
| **RG-AD6-03** | `staff.extract_opened` est insérée avant le corps. Elle porte l’id et le motif. Elle ne porte pas le numéro, le nom, la date de naissance, ni l’URL. |
| **RG-AD6-04** | Le jeton vit deux minutes, pour le compte émetteur, une fois. Un autre compte reçoit `404` et ne le consomme pas. Le support reçoit `403` et ne le consomme pas. L’URL est absente de `staff_audit_events`. |
| **RG-AD6-05** | `staff.media_opened` porte le kind et l’id du dossier. Pas le jeton, pas l’`object_key`. |
| **RG-AD6-06** | L’authentification et l’enrôlement ne sérialisent pas `face_id`. Le criblage ne sérialise pas `provider_response`. |
| **RG-AD6-07** | Le journal client est borné à l’organisation demandée. Sa lecture n’écrit pas `staff_audit_events` et n’exige pas de motif. |
| **RG-AD6-08** | Aucune route de ce palier n’écrit `decision`, un statut terminal, ni une qualification. |

---

## 7. Preuves

| # | Disposition | Attendu |
|---|---|---|
| 1 | Support sur `POST …/extract` | `403`. Aucune ligne `staff.extract_opened`. |
| 2 | Conformité sans motif | `400`. Aucune ligne. |
| 3 | Conformité avec motif | Les extraits sont dans le corps. La ligne porte l’id et le motif. Le numéro de pièce n’est pas dans `staff_audit_events`. |
| 4 | `GET` de l’URL, puis le même `GET` | `200` une fois, puis `404`. L’URL n’est pas dans `staff_audit_events`. |
| 5 | Support sur le journal client de l’organisation | `403`. |
| 6 | Fiche `GET` d’AD5 après une ouverture | Toujours sans prénom, numéro, ni URL. |

---

## 8. Hors de ce palier

| Sujet | Palier |
|---|---|
| Suspension effective | AD7 |
| Révocation de clé | AD8 |
| Relance d’un webhook | AD9 |
| Avoir et compteurs d’accueil | AD10 |
| Export de médias ou d’extraits | Hors cycle |
| Décision sur un dossier | Hors cycle |
