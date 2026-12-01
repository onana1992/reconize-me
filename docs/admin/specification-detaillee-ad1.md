# Spécification détaillée — AD1 Clôture d’accès

**Produit :** Recogniz-Me, administration de la plateforme  
**Palier :** AD1  
**Version :** 1.0  
**Date :** 29 novembre 2026  
**Document qui prime :** [`cahier-des-charges-administration.md`](./cahier-des-charges-administration.md)  
**Ordre :** [`roadmap-implementation-admin.md`](./roadmap-implementation-admin.md)

AD1 pose le compte staff et la session qui l’accompagne. À la fin du palier, un administrateur amorcé hors écran se connecte par mot de passe, `GET /v1/admin/me` répond, et aucune autre identité (cookie client, clé d’API) n’entre. Il n’y a pas d’écran, pas de liste d’organisations, pas de TOTP.

Le code existant sert de modèle, pas de support. `users`, `rm_session`, `ConsolePrincipal` et `AccountService.login` restent ceux de la console. Un compte staff n’est pas une ligne de `users`.

---

## 1. Cas d’utilisation

| ID | Cas | Acteur | Préconditions | Résultat |
|---|---|---|---|---|
| CU-01 | Amorcer le premier administrateur | Processus, au démarrage | Table `staff_users` vide, e-mail et hash BCrypt configurés | Une ligne `administrateur`, `active`. Le hash configuré n’est pas réécrit au démarrage suivant. |
| CU-02 | Ouvrir une session | Staff | Compte `active`, mot de passe juste | `204`, cookie `rm_admin_session`. Aucun cookie `rm_session`. |
| CU-03 | Lire qui est connecté | Staff | Cookie de session valide, compte encore `active` | `200` avec l’e-mail et le rôle relu en base. |
| CU-04 | Fermer la session | Staff | Cookie présent ou déjà perdu | `204`, cookie effacé, ligne de session supprimée si elle existait. |
| CU-05 | Refuser une autre identité | Client, clé, anonyme | Cookie `rm_session`, Bearer, ou rien | `401` sur `/v1/admin/**`. Aucune session staff créée. |

Pas de CU d’inscription. `POST /v1/admin/signup` n’est pas une route. Pas de mot de passe oublié. Pas de second facteur.

---

## 2. Workflow

```
Démarrage
    │
    ├─ staff_users non vide ──────────► rien (le hash configuré est ignoré)
    ├─ e-mail et hash vides ──────────► rien, l’API démarre, personne ne peut se connecter
    ├─ un seul des deux est rempli ───► le processus refuse de démarrer
    └─ les deux sont remplis, table vide
              │
              ▼
        INSERT administrateur active

POST /v1/admin/login  { email, password }
    │
    ├─ compte inconnu, mot de passe faux, ou compte disabled
    │       └─ 401 invalid_credentials, pas de cookie
    └─ mot de passe juste et active
            └─ 204 + Set-Cookie rm_admin_session
                    │
                    ▼
              GET /v1/admin/me
                    │
                    ├─ cookie absent, inconnu, expiré
                    │     ou compte plus active ──► 401 unauthorized
                    └─ session valide ───────────► 200 { email, role }

POST /v1/admin/logout
    └─ 204, cookie Max-Age=0, ligne supprimée
```

Le rôle affiché par `/me` est celui de la ligne `staff_users` au moment de la requête. La session ne le fige pas.

---

## 3. Modèle de données

Migration Flyway suivante après `V61`. Deux tables. Aucune clé étrangère vers `users` ou `organizations`.

### 3.1 `staff_users`

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | `CHAR(36)` | PK. UUID. |
| `email` | `VARCHAR(255)` | NOT NULL. Unique. Déjà normalisé : trim, minuscules. |
| `password_hash` | `VARCHAR(255)` | NOT NULL. BCrypt du `PasswordEncoder` déjà déclaré. Jamais le mot de passe. |
| `role` | `VARCHAR(32)` | NOT NULL. `support`, `conformite` ou `administrateur`. |
| `status` | `VARCHAR(16)` | NOT NULL. `active` ou `disabled`. |
| `created_at` | `DATETIME(6)` | NOT NULL. |

L’amorçage écrit `administrateur` et `active`. Aucune route de ce palier ne passe un compte à `disabled` : la colonne existe pour que le filtre ait une réponse le jour où AD4 retirera quelqu’un. Un compte `disabled` ne se connecte pas, et une session déjà émise meurt à la requête suivante.

Même e-mail qu’une ligne `users` : autorisé. Deux hash, deux cookies, deux authentifications. Chercher l’e-mail dans `users` pendant le login staff est une erreur.

### 3.2 `staff_sessions`

Le magasin de `rm_session` n’est pas réutilisé. La session staff est une ligne.

| Colonne | Type | Contraintes |
|---|---|---|
| `token_hash` | `CHAR(64)` | PK. SHA-256 hex du jeton, poivré avec `kyc.ip-hash-pepper`, le même poivre que `SessionService`. |
| `staff_user_id` | `CHAR(36)` | NOT NULL. FK `staff_users`. |
| `created_at` | `DATETIME(6)` | NOT NULL. |
| `expires_at` | `DATETIME(6)` | NOT NULL. `created_at` + 8 heures. Échéance absolue, non glissante. |

Index sur `staff_user_id`. Le jeton en clair n’est pas une colonne. Il vit dans le cookie, puis disparaît du serveur.

L’inactivité de 30 minutes n’est pas dans ce palier. Pas de colonne `last_seen_at`. Une session utilisée à la septième heure reste valable jusqu’à `expires_at`. AD2 ajoute `last_seen_at`. `expires_at` reste fixé à la création.

Une session dont le compte n’est plus `active`, ou dont `expires_at` est passé, est supprimée au moment où on la présente. Elle ne se prolonge pas.

---

## 4. API

Préfixe `/v1/admin`. Enveloppe d’erreur inchangée : `{ "error": { "code", "message", "request_id" } }`.

### 4.1 `POST /v1/admin/login`

Public. Corps JSON :

```json
{ "email": "ada@recogniz.me", "password": "…" }
```

| Champ | Règle |
|---|---|
| `email` | Obligatoire, au plus 255 caractères. Comparé après trim et minuscules. |
| `password` | Obligatoire, au plus 128 caractères. Pas de règle de robustesse au login : le hash décide. |

Succès : `204` sans corps. En-tête `Set-Cookie` décrit au §5.1.

| Condition | HTTP | `error.code` |
|---|---|---|
| Corps illisible ou champ manquant | `400` | `validation_error` |
| E-mail inconnu | `401` | `invalid_credentials` |
| Mot de passe faux | `401` | `invalid_credentials` |
| Compte `disabled` | `401` | `invalid_credentials` |
| Fenêtre de débit dépassée | `429` | `rate_limited` |

Les trois `401` ont le même message, celui déjà utilisé par la console pour `invalid_credentials`. La réponse ne dit pas si l’e-mail existe. Le journal applicatif porte `staff.login_failed` sans e-mail et sans mot de passe.

Le débit est le limiteur déjà en place (`kyc.auth-rate-limit`, fenêtre `kyc.auth-rate-window-minutes`), avec l’action `admin_login`. Un échec de console (`login`) ne remplit pas ce compteur, et l’inverse non plus. Comme pour la console : on rejette si la fenêtre est pleine, on n’enregistre l’échec qu’après un `401`.

Un login réussi n’écrit rien dans `audit_events`. Le journal staff est AD3.

### 4.2 `POST /v1/admin/logout`

Authentifié. `204` sans corps. Cookie effacé (`Max-Age=0`, même nom et mêmes attributs). La ligne dont le hash correspond au cookie est supprimée. Cookie absent, inconnu ou déjà expiré : le filtre a déjà répondu `401` avant le contrôleur. Logout ne crée pas d’erreur supplémentaire si la ligne a disparu entre la lecture du filtre et la suppression.

Logout ne touche pas `rm_session`, même si ce cookie est aussi dans la requête.

### 4.3 `GET /v1/admin/me`

Authentifié. Seule route métier de ce palier.

```json
{ "email": "ada@recogniz.me", "role": "administrateur" }
```

`role` est la valeur stockée, relue sur `staff_users` : `support`, `conformite` ou `administrateur`. Pas d’organisation, pas de permissions, pas de solde, pas de prénom. Le DTO de la console (`MeResponse`) n’est pas repris.

Sans session valable : `401`, `error.code = unauthorized`, message `Invalid or missing session`.

### 4.4 Routes absentes

`POST /v1/admin/signup`, mot de passe oublié, invitation, organisations, dossiers : non enregistrées. Une requête sous `/v1/admin/**` autre que le login, sans cookie staff, reçoit le `401` du filtre. Elle ne tombe pas sur `permitAll`.

---

## 5. Sécurité

### 5.1 Cookie

| Attribut | Valeur |
|---|---|
| Nom | `rm_admin_session` |
| Valeur | Jeton aléatoire, la même source que le jeton de `rm_session` (`CryptoTokens.randomHostedToken`) |
| `HttpOnly` | oui |
| `SameSite` | `Lax` |
| `Secure` | le drapeau existant `kyc.session-cookie-secure` |
| `Path` | `/` |
| `Max-Age` | 28 800 secondes (8 heures) |

Le cookie est posé par la réponse de l’API, comme `rm_session`. Un navigateur n’isole pas les cookies par port : sur `localhost`, une requête vers l’API peut porter les deux. L’isolation est le nom, et le filtre qui accepte ce nom-là.

`POST /v1/admin/login` ne pose pas `rm_session`. Le login console ne pose pas `rm_admin_session`.

### 5.2 Filtres

Trois filtres, trois périmètres. Aucun ne lit le cookie de l’autre.

| Filtre | S’applique à | Cookie lu | Principal |
|---|---|---|---|
| `ApiKeyAuthenticationFilter` | routes Bearer, inchangées | aucun | `ApiPrincipal`, autorité `ROLE_TENANT` |
| `SessionAuthenticationFilter` | `/v1/console/**`, `/v1/account/logout` | `rm_session` | `ConsolePrincipal`, autorité `ROLE_CONSOLE` |
| Filtre staff, nouveau | `/v1/admin/**` sauf `POST /v1/admin/login` | `rm_admin_session` | principal staff, autorité `ROLE_STAFF` |

`/v1/admin/**` entre dans la liste d’exclusion du filtre de clé. Sans cette ligne, le filtre Bearer répondrait `Invalid or missing API key` avant la session staff. Avec cette ligne seule, et sans le filtre staff, la route serait publique : `SecurityConfig` termine aujourd’hui par `anyRequest().permitAll()`. Les deux changements vont ensemble.

`SecurityConfig`, dans l’ordre des `requestMatchers` :

1. `POST /v1/admin/login` → `permitAll`.
2. `/v1/admin/**` → `authenticated`.
3. Le reste, tel qu’il est, y compris `anyRequest().permitAll()` pour les routes Bearer déjà filtrées par la clé.

`RestAuthenticationEntryPoint` traite `/v1/admin` comme un chemin de session : message `Invalid or missing session`, code `unauthorized`. Un Bearer présenté sur `/v1/admin/me` ne change pas ce message et n’authentifie personne.

Le filtre staff, à chaque requête :

1. Lit `rm_admin_session`. Absent → `401`.
2. Hash poivré, cherche la ligne, `expires_at` dans le futur. Sinon supprime la ligne périmée s’il y en a une, puis `401`.
3. Charge `staff_users`. Absent ou `status` différent de `active` → supprime la session, `401`.
4. Pose un principal dont l’identifiant est `staff_users.id` et le rôle est la colonne `role` fraîchement lue.

`GET /v1/console/**` avec seulement `rm_admin_session` reste un `401` de session console. `POST /v1/verifications` avec seulement ce cookie reste un `401` de clé d’API. Le cookie staff ne crée pas de vérification.

### 5.3 Amorçage

Propriétés, préfixe `kyc.admin` :

| Propriété | Défaut | Sens |
|---|---|---|
| `bootstrap-email` | vide | E-mail du premier administrateur |
| `bootstrap-password-hash` | vide | Hash BCrypt, pas le mot de passe |

Au démarrage, après les migrations :

| Table | E-mail | Hash | Effet |
|---|---|---|---|
| Au moins une ligne | quelconque | quelconque | Aucune écriture. Un hash présent ne remplace pas le mot de passe. |
| Vide | vide | vide | Démarrage normal. Login impossible tant qu’un compte n’existe pas. |
| Vide | un seul des deux est rempli | | Le processus refuse de démarrer. Le message nomme la propriété manquante, pas la valeur. |
| Vide | rempli | hash BCrypt (`$2a$`, `$2b$` ou `$2y$`) | Insert. Rôle `administrateur`, statut `active`. |
| Vide | rempli | chaîne qui n’est pas un hash BCrypt | Le processus refuse de démarrer. |

L’e-mail est normalisé avant l’insert. L’identifiant est un UUID nouveau. Le hash et le mot de passe ne sont pas écrits dans les logs.

Deux processus qui démarrent ensemble sur une table vide : la contrainte unique sur l’e-mail garde une ligne. L’autre démarrage échoue. Il ne met pas le hash à jour.

Le hash se produit hors de l’application, avec le même `BCryptPasswordEncoder` que l’API. Aucune route ne le calcule.

### 5.4 Ce que le palier ne journalise pas

Pas de table `staff_audit_events`. Pas de ligne dans `audit_events`. Un échec de login est une ligne de log sans identité. AD3 branchera le journal sur ces mêmes routes sans changer leur contrat.

---

## 6. Règles

| ID | Règle |
|---|---|
| **RG-AD1-01** | `POST /v1/admin/login` est la seule route staff publique. |
| **RG-AD1-02** | Le cookie staff et le cookie console ne s’authentifient pas l’un l’autre. |
| **RG-AD1-03** | Une clé `ky_test_` ou `ky_live_` ne crée pas de principal sur `/v1/admin/**`. |
| **RG-AD1-04** | Le rôle de `/me` est relu en base. Une copie portée par la session ne suffit pas. |
| **RG-AD1-05** | Compte inconnu, mot de passe faux et compte `disabled` produisent le même `401`. |
| **RG-AD1-06** | Le jeton de session n’est stocké qu’en hash poivré. |
| **RG-AD1-07** | `expires_at` est fixé à la création, à 8 heures. Le présenter plus tard supprime la ligne. |
| **RG-AD1-08** | L’amorçage n’écrit que dans une table vide, et n’écrase jamais un hash. |
| **RG-AD1-09** | Le login staff n’émet pas `rm_session` et ne lit pas `users`. |
| **RG-AD1-10** | Aucune réponse de ce palier ne contient un hash, un jeton, ou un secret de clé. |

---

## 7. Preuves

Un test d’API, avec un compte amorcé ou inséré dans `staff_users`. Pas de navigateur : AD2 portera l’écran.

| # | Disposition | Attendu |
|---|---|---|
| 1 | `GET /v1/admin/me` avec un cookie `rm_session` de propriétaire, sans cookie staff | `401` `unauthorized`, message de session |
| 2 | `GET /v1/admin/me` avec `Authorization: Bearer ky_live_…` valide, sans cookie staff | `401` `unauthorized`, message de session. Pas le message de clé d’API |
| 3 | `GET /v1/console/…` avec seulement `rm_admin_session` | `401` de la console |
| 4 | `POST /v1/verifications` avec seulement `rm_admin_session` | `401` de clé d’API. Aucune vérification créée |
| 5 | `POST /v1/admin/login` du compte amorcé, bon mot de passe | `204`, `Set-Cookie` nommé `rm_admin_session`, sans `rm_session` |
| 6 | `GET /v1/admin/me` avec ce cookie | `200`, `email` et `role` = `administrateur` |
| 7 | Même login, mauvais mot de passe | `401` `invalid_credentials`, pas de `Set-Cookie`, aucune ligne dans `staff_sessions` |
| 8 | Login d’un e-mail absent | même corps que le cas 7 |
| 9 | Compte `disabled`, bon mot de passe | même corps que le cas 7 |
| 10 | Session dont `expires_at` est passé | `401`, ligne supprimée |
| 11 | `POST /v1/admin/logout` puis `GET /me` avec l’ancien cookie | `204` puis `401` |
| 12 | Second démarrage avec un hash d’amorçage différent, table déjà peuplée | le hash en base est celui du premier insert |
| 13 | Les deux cookies sur `GET /v1/admin/me` | la réponse est le staff. `GET` console avec les deux cookies répond le client, pas le staff |

Le cas 13 fixe le partage de cookies sur `localhost`. Le filtre admin ne doit pas « prendre le premier cookie de la requête ».

---

## 8. Hors de ce palier

| Sujet | Palier |
|---|---|
| Application `web/admin`, port 3003, page de login | AD2 |
| Inactivité de 30 minutes, colonne `last_seen_at` | AD2 |
| Journal des connexions | AD3 |
| Invitation, retrait, dernier administrateur | AD4 |
| TOTP | après AD10 |
| Liste des organisations et des dossiers | AD5 |

AD2 consomme ce contrat tel quel : le formulaire poste sur `POST /v1/admin/login` et envoie le cookie reçu à `GET /v1/admin/me`. Il ne change ni le nom du cookie, ni le corps de `/me`, ni la durée absolue de 8 heures.
