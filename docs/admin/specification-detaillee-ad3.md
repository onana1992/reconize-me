# Spécification détaillée — AD3 Journal staff

**Produit :** Recogniz-Me, administration de la plateforme  
**Palier :** AD3  
**Version :** 1.0  
**Date :** 29 novembre 2026  
**Document qui prime :** [`cahier-des-charges-administration.md`](./cahier-des-charges-administration.md)  
**Ordre :** [`roadmap-implementation-admin.md`](./roadmap-implementation-admin.md)  
**Contrats déjà livrés :** [`specification-detaillee-ad1.md`](./specification-detaillee-ad1.md), [`specification-detaillee-ad2.md`](./specification-detaillee-ad2.md)

AD3 pose le journal des actions staff, avant les modules qui écrivent. À la fin du palier, une connexion et une déconnexion laissent une ligne, et les trois rôles la lisent dans l’écran Journal. `audit_events` ne reçoit rien.

Le journal client sert de modèle de lecture (page, curseur), pas de table. Une ligne staff n’a pas d’organisation obligatoire.

---

## 1. Cas d’utilisation

| ID | Cas | Acteur | Préconditions | Résultat |
|---|---|---|---|---|
| CU-01 | Enregistrer une connexion | Staff | Mot de passe juste, compte `active` | Une ligne `staff.login`, sans organisation, avant la réponse `204`. |
| CU-02 | Enregistrer une déconnexion | Staff | Session valable | Une ligne `staff.logout`, puis le cookie est effacé. |
| CU-03 | Lire le journal | Support, conformité ou administrateur | Session valable | `200`, page d’événements, du plus récent au plus ancien. |
| CU-04 | Refuser un payload d’identité | Code appelant | Le payload contient un champ interdit | Aucune ligne. L’appel échoue. |
| CU-05 | Ouvrir l’écran | Staff | Session valable | Page `/journal`. Les lignes de connexion et de déconnexion s’y lisent. |

Un login refusé ne produit pas de ligne. Il reste le log `staff.login_failed`, sans e-mail. Le journal client d’une organisation n’est pas cet écran.

---

## 2. Workflow

```
POST /v1/admin/login
    ├─ échec ──► 401, aucune ligne staff_audit_events
    └─ succès ─► INSERT staff.login (organization_id null)
                 puis 204 + cookie

POST /v1/admin/logout
    └─ INSERT staff.logout
       puis cookie effacé, 204

GET /v1/admin/audit?limit&cursor
    ├─ sans session staff ──► 401
    └─ session valable ─────► 200 { events, next_cursor }
                               les trois rôles
```

L’écriture passe par un seul helper. Les paliers AD6 à AD10 l’appellent. Ils n’écrivent pas dans `audit_events`.

---

## 3. Modèle de données

Migration `V65__staff_audit.sql`. Table `staff_audit_events`. Aucune écriture dans `audit_events`.

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | `BIGINT` | PK. Identité. |
| `staff_user_id` | `CHAR(36)` | NOT NULL. FK `staff_users`. L’acteur. |
| `action` | `VARCHAR(64)` | NOT NULL. |
| `resource_type` | `VARCHAR(32)` | NOT NULL. |
| `resource_id` | `VARCHAR(64)` | Nullable. Identifiant de la ressource, pas forcément un UUID. |
| `organization_id` | `CHAR(36)` | Nullable. |
| `reason` | `VARCHAR(500)` | Nullable. Le motif, quand un palier ultérieur en exige un. |
| `payload` | `TEXT` | NOT NULL. JSON d’identifiants. `{}` si rien à porter. |
| `ip_address` | `VARCHAR(45)` | Nullable. `ClientIps`, comme le journal client. |
| `created_at` | `TIMESTAMP(6)` | NOT NULL. |

Index sur `created_at`. Pas de mise à jour, pas de suppression depuis l’API.

Connexion et déconnexion de ce palier :

| Action | `resource_type` | `resource_id` | `organization_id` | `reason` | `payload` |
|---|---|---|---|---|---|
| `staff.login` | `session` | null | null | null | `{}` |
| `staff.logout` | `session` | null | null | null | `{}` |

L’e-mail n’est pas dans le payload. L’écran le relit sur `staff_users` à l’affichage.

---

## 4. Helper

Une classe, appelée par les services staff. Signature :

- acteur : `staff_users.id`
- action, type de ressource, identifiant de ressource
- organisation, nullable
- motif, nullable
- payload : objet JSON

Avant l’insert, le helper parcourt l’objet, y compris les objets imbriqués et les listes. Il refuse si une clé, comparée en minuscules, est l’une de :

`first_name`, `last_name`, `name`, `birth_date`, `document_number`, `secret`, `image`.

Il refuse aussi une valeur texte qui contient `data:image`. Le message d’échec est stable : `staff audit payload refused`. Aucune ligne n’est écrite.

Un payload `{ "verification_id": "…" }` est accepté. Ce palier n’en produit pas : le login et le logout envoient `{}`.

---

## 5. API

`GET /v1/admin/audit`. Authentifié. Les trois rôles. Pas de filtre par rôle.

| Paramètre | Règle |
|---|---|
| `limit` | Défaut 50. Minimum 1. Maximum 100. |
| `cursor` | Identifiant du dernier événement déjà rendu. La page suivante ne contient que des `id` strictement plus petits. Absent ou vide : la première page. Non numérique : `400` `validation_error`. |

```json
{
  "events": [
    {
      "id": 12,
      "staff_user_id": "…",
      "email": "ada@recogniz.me",
      "action": "staff.login",
      "resource_type": "session",
      "resource_id": null,
      "organization_id": null,
      "reason": null,
      "payload": {},
      "ip_address": "203.0.113.10",
      "created_at": "2026-11-29T13:00:00Z"
    }
  ],
  "next_cursor": "10"
}
```

`email` est relu en base. S’il n’y a plus de ligne `staff_users`, le champ est null. `next_cursor` est null quand la page est la dernière.

Pas de `POST`, `PATCH` ou `DELETE` sur ce chemin. Sans session : `401` `unauthorized`, message `Invalid or missing session`.

Le corps de `POST /v1/admin/login`, `POST /v1/admin/logout` et `GET /v1/admin/me` ne change pas.

---

## 6. Écran

Page `/journal`, dans la coquille. Entrée de navigation **Journal**, à côté d’Accueil. Le fil d’Ariane affiche Journal sur cette page, Accueil sur `/`.

Tableau : date, action, e-mail, ressource, organisation, motif, adresse IP. Libellés affichés : Connexion pour `staff.login`, Déconnexion pour `staff.logout`. Une liste vide dit « Aucune action. » Un `next_cursor` donne un lien vers la page suivante. Aucun bouton modifier ou supprimer.

---

## 7. Règles

| ID | Règle |
|---|---|
| **RG-AD3-01** | Toute écriture de journal staff passe par le helper. |
| **RG-AD3-02** | `audit_events` ne reçoit pas ces lignes. |
| **RG-AD3-03** | Le login réussi écrit `staff.login` avant le `204`. L’échec n’écrit pas. |
| **RG-AD3-04** | Le logout écrit `staff.logout` avant d’effacer le cookie. |
| **RG-AD3-05** | Un payload avec un champ interdit n’est pas inséré. |
| **RG-AD3-06** | `GET /v1/admin/audit` est lisible par les trois rôles, et par eux seuls. |
| **RG-AD3-07** | L’écran ne propose ni édition ni suppression. |

---

## 8. Preuves

| # | Disposition | Attendu |
|---|---|---|
| 1 | Login réussi | Une ligne `staff.login`, `organization_id` null, payload `{}`. `audit_events` inchangé. |
| 2 | Mauvais mot de passe | Aucune ligne `staff_audit_events`. |
| 3 | Logout puis lecture | La page contient `staff.logout` puis `staff.login`. |
| 4 | `GET /v1/admin/audit` sans cookie | `401` `unauthorized`. |
| 5 | Même lecture avec un rôle `support` | `200`. |
| 6 | Payload `{ "document_number": "X" }` passé au helper | Exception `staff audit payload refused`, aucune ligne. |
| 7 | Plus de lignes que `limit` | `next_cursor` égal au dernier `id` de la page. La page suivante est plus ancienne. |

---

## 9. Hors de ce palier

| Sujet | Palier |
|---|---|
| Invitation, retrait, dernier administrateur | AD4 |
| Journal client d’une organisation | AD6 |
| Motif obligatoire sur une fiche, une suspension, une révocation, un avoir, une relance | AD6 à AD10 |
| Effacement ou correction d’une ligne | Hors produit |

AD4 appellera le même helper pour l’invitation et le retrait, sans changer `GET /v1/admin/audit`.
