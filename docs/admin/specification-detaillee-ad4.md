# Spécification détaillée — AD4 Équipe

**Produit :** Recogniz-Me, administration de la plateforme  
**Palier :** AD4  
**Version :** 1.0  
**Date :** 29 novembre 2026  
**Document qui prime :** [`cahier-des-charges-administration.md`](./cahier-des-charges-administration.md)  
**Ordre :** [`roadmap-implementation-admin.md`](./roadmap-implementation-admin.md)  
**Contrats déjà livrés :** [`specification-detaillee-ad1.md`](./specification-detaillee-ad1.md), [`specification-detaillee-ad2.md`](./specification-detaillee-ad2.md), [`specification-detaillee-ad3.md`](./specification-detaillee-ad3.md)

AD4 ouvre l’équipe. À la fin du palier, un administrateur invite un support, une conformité ou un autre administrateur. L’invité pose son mot de passe et arrive sur l’accueil. Retirer un compte ou changer son rôle ferme sa session avant la requête suivante. Le dernier administrateur actif reste en place.

L’invitation client sert de modèle (jeton haché, lien à expiration, un seul lien en attente par e-mail). Elle ne sert pas de table. `membership_invites` et `users` ne reçoivent rien.

---

## 1. Cas d’utilisation

| ID | Cas | Acteur | Préconditions | Résultat |
|---|---|---|---|---|
| CU-01 | Lire l’équipe | Support, conformité ou administrateur | Session valable | Liste des comptes : e-mail, rôle, état, dernière activité. Invitations encore ouvertes. |
| CU-02 | Inviter | Administrateur | E-mail encore libre parmi les comptes staff | Lien envoyé, valable 7 jours. Ligne `staff.invited`. Pas de page d’inscription publique. |
| CU-03 | Poser le mot de passe | Invité | Lien encore ouvert | Compte `active` au rôle de l’invitation. Cookie `rm_admin_session`. Accueil. |
| CU-04 | Refuser l’écriture | Support ou conformité | Session valable | `POST /v1/admin/staff` répond `403`. La liste reste lisible. |
| CU-05 | Retirer | Administrateur | La cible n’est pas le dernier administrateur actif | `status` passe à `disabled`. Ses sessions sont supprimées. La requête suivante reçoit `401`. Ligne `staff.removed`. |
| CU-06 | Changer un rôle | Administrateur | La cible n’est pas le dernier administrateur actif, ou le nouveau rôle est encore `administrateur` | Le rôle est écrit. Ses sessions sont supprimées. Ligne `staff.role_changed`. |
| CU-07 | Garder le dernier administrateur | Administrateur | Un seul compte `administrateur` et `active` | Retrait et changement de rôle refusés. Le compte et sa session restent. |

Pas de mot de passe oublié, pas de TOTP, pas de réactivation d’un compte retiré.

---

## 2. Workflow

```
POST /v1/admin/staff                         administrateur
    ├─ e-mail déjà sur staff_users ─► 409 already_member
    ├─ invitation ouverte ──────────► le jeton tourne, le rôle est repris
    └─ sinon ───────────────────────► INSERT staff_invites
                                       journal staff.invited
                                       e-mail avec le lien
                                       204

GET  /v1/admin/invites?token=                public
POST /v1/admin/invites/accept                public
    ├─ jeton inconnu ou expiré ─────► 400 invalid_or_expired_token
    └─ mot de passe posé ───────────► staff_users active
                                       journal staff.invite_accepted
                                       204 + cookie

POST /v1/admin/staff/{id}/remove             administrateur
POST /v1/admin/staff/{id}/role               administrateur
    ├─ dernier administrateur actif ► 409 last_administrator, rien ne change
    └─ sinon ───────────────────────► journal, puis effet
                                       sessions de la cible supprimées
```

Le support et la conformité lisent `GET /v1/admin/staff`. Leurs écritures reçoivent `403` `forbidden`.

---

## 3. Modèle de données

Migration `V66__staff_invites.sql`. Table `staff_invites`.

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | `CHAR(36)` | PK. |
| `email` | `VARCHAR(255)` | NOT NULL. Normalisé, trim et minuscules. |
| `role` | `VARCHAR(32)` | NOT NULL. `support`, `conformite` ou `administrateur`. |
| `token_hash` | `VARCHAR(64)` | NOT NULL. SHA-256 poivré du jeton. Jamais le jeton en clair. |
| `expires_at` | `TIMESTAMP(6)` | NOT NULL. Création plus 7 jours. |
| `accepted_at` | `TIMESTAMP(6)` | Nullable. |
| `pending_key` | `VARCHAR(255)` | Nullable. L’e-mail tant que l’invitation est ouverte. Unique. |
| `created_at` | `TIMESTAMP(6)` | NOT NULL. |
| `invited_by` | `CHAR(36)` | NOT NULL. FK `staff_users`. |

À l’acceptation, `pending_key` passe à null et `token_hash` est remplacé par un hachage jetable. Le lien ne se réutilise pas.

Un second envoi pour le même e-mail encore ouvert reprend la même ligne : nouveau jeton, nouvelle échéance, rôle de la demande. L’ancien lien meurt.

`staff_users` ne gagne pas de colonne. Le retrait écrit `status = disabled`. Le changement de rôle écrit `role`. Les sessions de la cible sont supprimées dans `staff_sessions`.

Dernière activité affichée : le `last_seen_at` le plus récent des sessions encore présentes. Après un retrait ou un changement de rôle, elle est vide jusqu’à la prochaine connexion.

---

## 4. API

Les corps d’erreur restent l’enveloppe `{ "error": { "code", "message", "request_id" } }`.

### 4.1 Liste

`GET /v1/admin/staff`. Les trois rôles.

```json
{
  "members": [
    {
      "id": "…",
      "email": "ada@recogniz.me",
      "role": "administrateur",
      "status": "active",
      "last_seen_at": "2026-11-29T14:00:00Z",
      "created_at": "2026-11-29T13:00:00Z"
    }
  ],
  "invites": [
    {
      "id": "…",
      "email": "bea@recogniz.me",
      "role": "support",
      "expires_at": "2026-12-06T14:00:00Z"
    }
  ]
}
```

`invites` ne contient que les liens encore ouverts. Pas de jeton, pas d’URL.

### 4.2 Invitation

`POST /v1/admin/staff`. Administrateur. `204`.

```json
{ "email": "bea@recogniz.me", "role": "support" }
```

| Cas | Réponse |
|---|---|
| Rôle hors des trois valeurs | `400` `validation_error` |
| E-mail déjà présent dans `staff_users`, actif ou retiré | `409` `already_member` |
| Support ou conformité | `403` `forbidden`, message `Administrator role required` |
| Sans session | `401` `unauthorized` |

Le lien dans l’e-mail pointe vers l’origine d’administration, propriété `kyc.admin.public-base-url`, défaut `http://localhost:3003`, chemin `/invite?token=`. Le modèle de message est `staff_invite`.

### 4.3 Aperçu et acceptation

Publics. Le filtre staff ne les exige pas. Pas de cookie `rm_session`.

`GET /v1/admin/invites?token=`

```json
{ "email": "bea@recogniz.me", "role": "support", "expires_at": "2026-12-06T14:00:00Z" }
```

`POST /v1/admin/invites/accept`

```json
{ "token": "…", "password": "…" }
```

Le mot de passe suit la règle déjà en place : 12 à 128 caractères, majuscule, minuscule, chiffre, caractère spécial. Succès : `204` et `Set-Cookie: rm_admin_session`. Jeton inconnu, expiré, déjà accepté, ou exactement à l’échéance : `400` `invalid_or_expired_token`.

### 4.4 Retrait et rôle

`POST /v1/admin/staff/{id}/remove`. Administrateur. `204`.

`POST /v1/admin/staff/{id}/role`. Administrateur. `204`.

```json
{ "role": "conformite" }
```

| Cas | Réponse |
|---|---|
| Identifiant inconnu | `404` `not_found` |
| Compte déjà `disabled` | `409` `not_active` |
| Dernier `administrateur` actif, retrait ou rôle différent | `409` `last_administrator`. Compte, rôle et session intacts. |
| Même rôle que celui déjà écrit | `204`. Pas de ligne. Les sessions restent. |

Le message de `last_administrator` est `The last administrator cannot be removed or demoted`.

---

## 5. Journal

Le helper d’AD3 est le seul écrivain. `audit_events` ne reçoit rien. `organization_id` reste null. Le payload ne contient ni le jeton, ni l’URL, ni le mot de passe.

| Action | `resource_type` | `resource_id` | Payload |
|---|---|---|---|
| `staff.invited` | `staff_invite` | id de l’invitation | `{ "email", "role" }` |
| `staff.invite_accepted` | `staff_invite` | id de l’invitation | `{ "role" }` |
| `staff.removed` | `staff_user` | id du compte | `{ "email" }` |
| `staff.role_changed` | `staff_user` | id du compte | `{ "email", "role" }` |

`role` est le rôle demandé. `email` est celui de la cible, pas un nom. L’acteur de l’acceptation est le compte qui vient d’être créé. L’acteur des trois autres est l’administrateur.

---

## 6. Écran

Navigation **Équipe**, à côté de Journal. Page `/equipe`.

Tableau des comptes. Invitations ouvertes en dessous, sans le lien. Pour un administrateur : formulaire e-mail et rôle, bouton Retirer, choix de rôle. Pour le support et la conformité : la même liste, sans ces actions.

Page `/invite`, dans la coquille de connexion, pas dans l’application. Elle affiche l’e-mail et le rôle lus par l’aperçu, puis le mot de passe. Lien mort : « Ce lien n’est plus valable. » Succès : cookie, puis l’accueil. Pas de lien « Créer un compte » sur le login.

---

## 7. Règles

| ID | Règle |
|---|---|
| **RG-AD4-01** | Seul un administrateur invite, retire et change un rôle. |
| **RG-AD4-02** | Les trois rôles lisent la liste. |
| **RG-AD4-03** | Le jeton d’invitation n’est stocké qu’en hachage. Le journal n’a ni le jeton ni l’URL. |
| **RG-AD4-04** | Le lien expire au bout de 7 jours. Un nouvel envoi pour le même e-mail ouvert invalide le précédent. |
| **RG-AD4-05** | Retrait et changement de rôle suppriment les sessions de la cible avant la réponse. |
| **RG-AD4-06** | Le dernier administrateur actif n’est ni retiré ni rétrogradé. |
| **RG-AD4-07** | Un e-mail déjà porté par `staff_users` ne reçoit pas d’invitation, même si le compte est `disabled`. |
| **RG-AD4-08** | Accepter une invitation ne crée pas de ligne dans `users` ni dans `membership_invites`. |

---

## 8. Preuves

| # | Disposition | Attendu |
|---|---|---|
| 1 | Invitation, acceptation, login du support | `GET /v1/admin/me` a le rôle `support`. `POST /v1/admin/staff` répond `403`. |
| 2 | Retrait de ce support | La requête suivante est `401`. La ligne `staff_users` est `disabled`. |
| 3 | Retrait du seul administrateur | `409` `last_administrator`. Compte `active`, session encore valable. |
| 4 | Journal | Une ligne `staff.invited` et une ligne `staff.removed`. Aucun payload ne contient le jeton ni `http`. `audit_events` inchangé. |
| 5 | Changement de rôle du dernier administrateur | `409`. Le rôle reste `administrateur`. |
| 6 | `GET /v1/admin/invites` et `POST /v1/admin/invites/accept` sans cookie | Pas un `401` de session. Un jeton mort est `400`. |

---

## 9. Hors de ce palier

| Sujet | Palier |
|---|---|
| Réactivation d’un compte retiré | Hors de ce cycle |
| Mot de passe oublié public, SSO | Hors de ce cycle |
| Listes d’organisations et de dossiers | AD5 |
| Motif obligatoire | AD6 à AD10 |

AD5 ajoute des lectures. Il ne change pas l’invitation ni la règle du dernier administrateur.
