# Spécification — Activation de la 2FA console par code e-mail

**Produit :** Recogniz-Me, compte console  
**Livrable :** second facteur à l’entrée de `web/console`  
**Version :** 1.0  
**Date :** 22 décembre 2026  
**Statut :** spécification d’implémentation — contrat à construire  
**Public :** produit, ingénierie

**Documents liés :**

- [`../MVP/specification-m2-compte-client.md`](../MVP/specification-m2-compte-client.md) — session `rm_session`, login, jetons e-mail, journal
- [`../MVP/cahier-des-charges-mvp.md`](../MVP/cahier-des-charges-mvp.md) — §9.3, la 2FA était hors MVP
- [`../MVP/charte-visuelle.md`](../MVP/charte-visuelle.md) — écrans login et compte
- [`../cahier-des-charges.md`](../cahier-des-charges.md) — authentification console : e-mail + 2FA
- [`../authentification/cahier-des-charges-authentification.md`](../authentification/cahier-des-charges-authentification.md) — produit biométrique `authentication`, distinct de ce contrat
- [`../admin/cahier-des-charges-administration.md`](../admin/cahier-des-charges-administration.md) — entrée staff par mot de passe ; TOTP hors de ce cycle
- [`../politique-confidentialite-recogniz-me.md`](../politique-confidentialite-recogniz-me.md) — compte console, prestataire d’e-mail

Ce document fixe l’activation, la désactivation et le défi de connexion de la double authentification des utilisateurs de la console cliente. Le second facteur est un code à six chiffres envoyé à l’e-mail déjà vérifié du compte. Il s’ajoute au mot de passe. Il ne remplace ni la session `rm_session`, ni les clés d’API, ni le parcours hébergé.

La console (`web/console`, port 3000) est le seul écran. L’API (`api/`, port 8080) émet le code, le vérifie, et n’ouvre la session qu’après le second facteur lorsque celui-ci est actif.

---

## 1. Objet

Un mot de passe volé suffit aujourd’hui à ouvrir la console. Cette livraison ajoute une preuve de possession de la boîte mail, au moment où le titulaire l’active, puis à chaque connexion suivante.

La question posée à l’entrée devient : cette personne connaît-elle le mot de passe, et peut-elle lire le code envoyé à l’e-mail du compte.

| Usage | Déclencheur |
|---|---|
| Activer | Session ouverte, mot de passe actuel, code reçu par e-mail |
| Se connecter | Mot de passe juste, puis code reçu par e-mail |
| Désactiver | Session ouverte, mot de passe actuel, code reçu par e-mail |

L’activation est un geste du titulaire. L’organisation n’impose pas encore la 2FA à ses membres. Le propriétaire peut l’activer pour son propre compte.

## 2. Promesse

| Engagement | Conséquence |
|---|---|
| Le mot de passe seul n’ouvre plus un compte protégé | `POST /v1/account/login` d’un compte `two_factor_enabled` répond un défi. Aucun cookie `rm_session`. |
| Le code prouve la boîte mail du compte | Le message part à `users.email`. L’écran n’accepte pas une autre adresse. |
| Un code sert une fois | Consommé, expiré, ou trop souvent faux : il ne vaut plus. Un renvoi invalide le précédent. |
| L’échec d’envoi ferme l’accès | SMTP en erreur : pas de session, pas de défi utilisable. |
| Le secret ne se relit pas | Ni l’API, ni `GET /me`, ni le journal, ni la liste d’équipe ne renvoient le code. |
| Les deux plans d’auth restent séparés | Le cookie console n’authentifie pas `/v1/verifications/**`. Une clé `ky_test_` / `ky_live_` n’ouvre pas la console. |

Recogniz-Me n’émet pas de JWT. La session console reste le cookie opaque déjà livré.

## 3. Périmètre

### 3.1 Dans cette livraison

- Activation et désactivation depuis `/settings/account`, section Sécurité.
- Défi de connexion après mot de passe, page `/login/code`.
- Envoi du code par le `MailPort` déjà en place (`log` en local, `smtp` hors local).
- Table de défis, colonnes d’état sur `users`, migration Flyway `V82`.
- `GET /v1/console/me` expose `two_factor_enabled`.
- Journal d’organisation : activation, désactivation, échec de code, sans le code ni l’e-mail dans `payload`.
- Rate limit des envois et des vérifications.
- Gabarit HTML `two_factor_code`, même layout que les mails de compte.

### 3.2 Hors de cette livraison

| Sujet | Sort |
|---|---|
| TOTP, application d’authentification, WebAuthn, SMS | Version ultérieure. Cette livraison est le code e-mail seulement. |
| Codes de secours, « se souvenir de cet appareil » | Hors livraison. Perte de la boîte mail : procédure support, hors écran. |
| 2FA obligatoire pour le propriétaire ou pour toute l’organisation | L’activation reste volontaire. |
| Reset 2FA par un admin d’organisation | Hors livraison. |
| Administration plateforme (`web/admin`, `staff_users`, `rm_admin_session`) | Inchangée. Le TOTP staff reste hors cycle. |
| Produit biométrique `authentication` | Autre contrat. Aucune session d’authentification n’est créée ici. |
| SSO, OIDC, SCIM | Hors livraison. |
| Changement d’adresse e-mail | L’e-mail du compte reste celui déjà vérifié. |
| 2FA sur les clés d’API, le hosted flow, Stripe | Ces plans ne passent pas par ce défi. |

## 4. État actuel (as-built)

| Élément | Comportement livré |
|---|---|
| Login | `POST /v1/account/login` `{ email, password }` → `204` + `Set-Cookie: rm_session` |
| Session | Cookie httpOnly, SameSite=Lax, TTL 7 jours. Next recopie le cookie sur `:3000`. |
| Compte | `/settings/account` : profil, changement de mot de passe, organisation. |
| Mail | `MailPort.send(to, correlationId, template, url[, extras])`. Gabarits `email_verify`, `password_reset`, `team_invite`, `staff_invite`. |
| Jetons | Hash SHA-256 poivré (`kyc.ip-hash-pepper`). Brut seulement dans le canal mail. |
| Rate limit | `kyc.auth-rate-limit` (défaut 5) / `kyc.auth-rate-window-minutes` (défaut 15). Login : seuls les échecs comptent. |
| `users` | `id`, `email`, `password_hash`, noms, `email_verified_at`, `created_at`. Pas de colonne 2FA. |
| Flyway | Dernière version appliquée : `V81`. |

`POST /v1/account/login` reste public. Les routes console restent derrière `rm_session`.

## 5. Acteurs

| Acteur | Preuve | Ce qu’il peut faire ici |
|---|---|---|
| Visiteur | Aucune | Ouvrir `/login`. Un mot de passe faux ne déclenche pas d’e-mail. |
| Titulaire sans 2FA | Mot de passe | Session immédiate, comme aujourd’hui. Peut activer depuis le compte. |
| Titulaire avec 2FA | Mot de passe, puis code | Session seulement après le code. Peut désactiver depuis le compte. |
| Collègue de la même organisation | Sa propre session | Voit l’état 2FA du titulaire nulle part. Pas de reset. |
| Staff plateforme | `rm_admin_session` | Aucun effet sur cette 2FA. |
| Backend client | Bearer | Aucun effet. |

Tous les rôles console (`owner`, `admin`, `member`, `readonly`, `developer`) activent et désactivent **leur** 2FA. Aucune permission d’équipe n’est requise.

## 6. Concepts

| Concept | Définition |
|---|---|
| **2FA e-mail** | Second facteur : code numérique envoyé à `users.email`. |
| **Compte protégé** | `users.two_factor_enabled = true`. |
| **Défi** | Ligne `two_factor_challenges` : un usage (`login`, `enable`, `disable`), un code, une échéance. |
| **Jeton de défi** | Secret opaque rendu une fois au serveur Next. Il désigne le défi de login. Il n’ouvre pas la console. |
| **Code** | Six chiffres, `000000`–`999999`, tirés par `SecureRandom`. Les zéros de tête comptent. |
| **Session console** | `rm_session`, inchangée. Émise seulement quand le facteur exigé est satisfait. |

## 7. Paramètres figés

| Paramètre | Valeur |
|---|---|
| Longueur du code | 6 chiffres |
| Durée de vie du code | 10 minutes |
| Tentatives par défi | 5 |
| Délai avant renvoi | 60 secondes |
| Durée du cookie de défi login | 10 minutes, alignée sur le code |
| Alphabet | Chiffres ASCII seulement |
| Canal | E-mail du compte, déjà vérifié |

Ces nombres sont ceux de `two-factor-email-1`. Les changer est une nouvelle version de ce contrat.

## 8. Cas d’utilisation

### CU-2FA-01 — Activer la 2FA

**Acteur :** titulaire connecté, 2FA inactive  
**Préconditions :** `email_verified_at` renseigné ; membership active.

1. Le titulaire ouvre `/settings/account`, section Sécurité, action « Authentification à deux facteurs ».
2. Il saisit son mot de passe actuel.
3. `POST /v1/console/account/2fa/enable/start` `{ "password" }` → `204`. Un mail part. Un défi `enable` est ouvert.
4. L’écran demande le code à six chiffres.
5. `POST /v1/console/account/2fa/enable/confirm` `{ "code" }` → `204`.
6. `users.two_factor_enabled` passe à vrai. `two_factor_enabled_at` est posé. Audit `user.two_factor_enabled`.
7. La session courante reste ouverte. `GET /me` renvoie `two_factor_enabled: true`.

**Alternatives**

| ID | Condition | Résultat |
|---|---|---|
| A1 | Mot de passe faux | `401` `invalid_credentials`. Aucun mail. |
| A2 | 2FA déjà active | `409` `two_factor_already_enabled`. |
| A3 | Code faux | `401` `invalid_two_factor_code`. Compteur +1. |
| A4 | Cinquième code faux | Défi consommé. `401` `two_factor_locked`. Il faut relancer `start`. |
| A5 | Code expiré ou défi absent | `400` `invalid_or_expired_token`. |
| A6 | Renvoi avant 60 s | `429` `rate_limited`. |
| A7 | Envoi mail en échec | Transaction annulée. `503` `mail_unavailable`. 2FA toujours inactive. |
| A8 | Session absente | `401` `unauthorized`. |

### CU-2FA-02 — Se connecter avec 2FA

**Acteur :** titulaire d’un compte protégé  
**Préconditions :** e-mail vérifié ; membership active ; organisation active.

1. `POST /v1/account/login` `{ email, password }`.
2. Mot de passe juste : l’API crée un défi `login`, envoie le code, répond `200` :

```json
{
  "two_factor_required": true,
  "challenge_token": "<opaque>",
  "expires_at": "2026-12-22T06:10:00Z"
}
```

Aucun `Set-Cookie: rm_session`.
3. Next pose le cookie httpOnly `rm_2fa_challenge` (valeur = `challenge_token`, Max-Age 600) et redirige vers `/login/code?next=…`.
4. Le titulaire saisit le code.
5. `POST /v1/account/login/2fa` `{ "challenge_token", "code" }` → `204` + `Set-Cookie: rm_session`.
6. Next recopie `rm_session`, efface `rm_2fa_challenge`, redirige vers `next`.

**Alternatives**

| ID | Condition | Résultat |
|---|---|---|
| A1 | E-mail inconnu ou mot de passe faux | `401` `invalid_credentials`, comme aujourd’hui. Aucun mail. Aucun défi. |
| A2 | E-mail non vérifié | `403` `email_unverified`. Aucun défi. |
| A3 | Membership `disabled` | `403` `membership_disabled`. Aucun défi. |
| A4 | Organisation suspendue | Même refus qu’aujourd’hui. Aucun défi. |
| A5 | Compte sans 2FA | `204` + `rm_session`. Corps vide. Comportement actuel conservé. |
| A6 | Code faux | `401` `invalid_two_factor_code`. Pas de session. |
| A7 | Défi expiré, consommé, jeton inconnu | `400` `invalid_or_expired_token`. |
| A8 | Cinquième échec | Défi consommé. `401` `two_factor_locked`. Retour au mot de passe. |
| A9 | Renvoi | `POST /v1/account/login/2fa/resend` `{ "challenge_token" }` → `204`. Nouveau code. L’ancien ne vaut plus. Même `challenge_token`. Nouvelle échéance de 10 minutes. |
| A10 | Rate limit login ou 2FA | `429` `rate_limited`. |

Un login réussi sans 2FA, ou un second facteur réussi, n’écrit pas d’échec dans le rate limit. Un mot de passe faux incrémente `login`. Un code faux incrémente `login_2fa`.

### CU-2FA-03 — Renvoyer le code de connexion

**Acteur :** titulaire au milieu du défi  
**Préconditions :** cookie `rm_2fa_challenge` encore présent ; défi `login` encore utilisable ou seulement expiré côté code, jeton encore connu.

1. L’écran `/login/code` propose « Renvoyer le code » après 60 secondes.
2. Next lit le cookie et appelle `POST /v1/account/login/2fa/resend`.
3. L’API tire un nouveau code, hashé, remet `attempt_count` à 0, prolonge `expires_at` de 10 minutes, envoie le mail.
4. L’écran affiche « Un nouveau code a été envoyé. »

Jeton inconnu ou défi déjà consommé par un succès : `400` `invalid_or_expired_token`. Next efface le cookie de défi et renvoie à `/login`.

### CU-2FA-04 — Désactiver la 2FA

**Acteur :** titulaire connecté, 2FA active

1. Depuis Sécurité, « Désactiver ».
2. Mot de passe actuel → `POST /v1/console/account/2fa/disable/start` `{ "password" }` → `204`. Mail envoyé. Défi `disable`.
3. Code → `POST /v1/console/account/2fa/disable/confirm` `{ "code" }` → `204`.
4. `two_factor_enabled` repasse à faux. `two_factor_enabled_at` est vidé. Audit `user.two_factor_disabled`.
5. La session courante reste ouverte. Les connexions suivantes n’exigent plus le code.

Les alternatives de mot de passe, de code, d’expiration, de plafond et d’envoi sont celles de CU-2FA-01, avec `409` `two_factor_not_enabled` si la 2FA est déjà inactive.

### CU-2FA-05 — Abandonner le défi de connexion

**Acteur :** titulaire sur `/login/code`

1. « Revenir à la connexion » efface `rm_2fa_challenge` côté Next.
2. Aucune session n’est ouverte.
3. Le défi expire tout seul. Un nouveau login mot de passe consomme les défis `login` encore ouverts de ce compte et en ouvre un nouveau.

### CU-2FA-06 — Réinitialiser le mot de passe d’un compte protégé

**Acteur :** titulaire qui a oublié son mot de passe

1. Forgot / reset restent ceux de M2 : `204` toujours au forgot ; lien 1 h.
2. Le reset pose le nouveau mot de passe. Il ne désactive pas la 2FA. Il n’ouvre pas de session.
3. Le login suivant exige le mot de passe **et** le code e-mail.

Un attaquant qui lit la boîte mail peut déjà recevoir le code. Désactiver la 2FA au reset affaiblirait le compte dont le mot de passe a fuité sans que la boîte soit compromise. Le contrat garde donc le second facteur.

## 9. Workflow

### 9.1 Activation

```
session rm_session
    │
    ▼
POST /v1/console/account/2fa/enable/start  { password }
    │
    ├─ mot de passe faux ──────────────► 401 invalid_credentials
    ├─ déjà active ────────────────────► 409 two_factor_already_enabled
    ├─ mail en échec ──────────────────► 503 mail_unavailable, rien d’écrit
    └─ 204, mail two_factor_code, défi enable
            │
            ▼
POST /v1/console/account/2fa/enable/confirm  { code }
    │
    ├─ code faux, essais restants ─────► 401 invalid_two_factor_code
    ├─ 5e échec ───────────────────────► 401 two_factor_locked, défi clos
    ├─ expiré / absent ────────────────► 400 invalid_or_expired_token
    └─ 204, two_factor_enabled = true
```

Le renvoi d’activation est `POST /v1/console/account/2fa/enable/resend`, session exigée, `204`.

### 9.2 Connexion

```
POST /v1/account/login  { email, password }
    │
    ├─ identifiants faux ──────────────► 401 invalid_credentials
    ├─ e-mail non vérifié ─────────────► 403 email_unverified
    ├─ membership disabled ────────────► 403 membership_disabled
    ├─ 2FA inactive ───────────────────► 204 + rm_session
    └─ 2FA active
            │
            ├─ mail en échec ──────────► 503 mail_unavailable, pas de défi
            └─ 200 { two_factor_required, challenge_token, expires_at }
                    │
                    ▼
              /login/code
                    │
                    ├─ POST /login/2fa  code juste ─► 204 + rm_session
                    ├─ code faux ───────────────────► 401, rester sur la page
                    ├─ verrouillé / expiré ─────────► retour /login
                    └─ resend ──────────────────────► 204, nouveau code
```

### 9.3 Désactivation

Même enchaînement que l’activation, routes `disable/start`, `disable/resend`, `disable/confirm`. Succès : `two_factor_enabled = false`.

## 10. Modèle de données

Migration `V82__two_factor_email.sql`.

### 10.1 `users` (colonnes ajoutées)

| Colonne | Type | Contraintes |
|---|---|---|
| `two_factor_enabled` | `TINYINT(1)` | NOT NULL, défaut `0` |
| `two_factor_enabled_at` | `DATETIME(6)` | NULL tant que inactive |

Les comptes existants restent à `0`. Aucune 2FA n’est activée par la migration.

### 10.2 `two_factor_challenges`

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | `CHAR(36)` | PK. UUID. |
| `user_id` | `CHAR(36)` | NOT NULL. FK `users`. |
| `purpose` | `VARCHAR(16)` | NOT NULL. `login`, `enable` ou `disable`. |
| `token_hash` | `CHAR(64)` | UNIQUE. SHA-256 poivré du jeton de défi. Pour `enable` et `disable`, le jeton existe aussi ; la session suffit à retrouver le défi ouvert du titulaire. |
| `code_hash` | `CHAR(64)` | NOT NULL. SHA-256 poivré du code à six chiffres. |
| `expires_at` | `DATETIME(6)` | NOT NULL. |
| `consumed_at` | `DATETIME(6)` | NULL = encore ouvert. |
| `attempt_count` | `INT` | NOT NULL, défaut `0`. |
| `last_sent_at` | `DATETIME(6)` | NOT NULL. Sert le délai de 60 s. |
| `created_at` | `DATETIME(6)` | NOT NULL. |

Index `(user_id, purpose, consumed_at)`.

Le code brut et le jeton brut ne sont pas des colonnes. Un nouveau `start` ou un nouveau login consomme les défis ouverts du même `user_id` et du même `purpose`.

### 10.3 Ce qui n’est pas stocké

Pas de secret TOTP. Pas de codes de secours. Pas d’empreinte d’appareil. Pas de copie du code dans `audit_events`.

## 11. API

Enveloppe d’erreur inchangée : `{ "error": { "code", "message", "request_id" } }`.

Les routes `enable/*` et `disable/*` exigent `rm_session`. Les routes `login/2fa*` sont publiques, comme le login. `SecurityConfig` les ajoute en `permitAll`.

### 11.1 `POST /v1/account/login`

Corps inchangé. Rate limit : `checkAllowed("login")` puis `recordFailure` sur tout refus, y compris le `200` de défi ? Non. Un mot de passe juste n’est pas un échec. Le `200` de défi n’incrémente pas le compteur.

| Cas | HTTP | Corps / cookie |
|---|---|---|
| Compte sans 2FA, tout est bon | `204` | `Set-Cookie: rm_session` |
| Compte avec 2FA, mot de passe juste | `200` | `{ two_factor_required: true, challenge_token, expires_at }` sans `rm_session` |
| Identifiants faux | `401` | `invalid_credentials` |
| Autres refus déjà livrés | inchangés | `email_unverified`, `membership_disabled`, `rate_limited` |
| Mail 2FA impossible | `503` | `mail_unavailable` |

Le `challenge_token` est un jeton `CryptoTokens.randomHostedToken()`. Il n’est renvoyé que dans cette réponse.

### 11.2 `POST /v1/account/login/2fa`

Public. Rate limit : `checkAllowed("login_2fa")` ; échec → `recordFailure("login_2fa")`.

```json
{ "challenge_token": "…", "code": "042891" }
```

| Champ | Règle |
|---|---|
| `challenge_token` | Obligatoire. |
| `code` | Obligatoire. Exactement six chiffres. Autre forme → `400` `validation_error`. |

Succès : `204` + `Set-Cookie: rm_session`, mêmes attributs qu’aujourd’hui. Défi consommé.

### 11.3 `POST /v1/account/login/2fa/resend`

Public. Rate limit : `check("login_2fa_resend")` (chaque appel compte).

```json
{ "challenge_token": "…" }
```

Succès : `204`. Délai de 60 s depuis `last_sent_at` → `429` `rate_limited`.

### 11.4 Activation et désactivation (session)

| Méthode | Chemin | Corps | Succès |
|---|---|---|---|
| POST | `/v1/console/account/2fa/enable/start` | `{ "password" }` | `204` |
| POST | `/v1/console/account/2fa/enable/resend` | vide | `204` |
| POST | `/v1/console/account/2fa/enable/confirm` | `{ "code" }` | `204` |
| POST | `/v1/console/account/2fa/disable/start` | `{ "password" }` | `204` |
| POST | `/v1/console/account/2fa/disable/resend` | vide | `204` |
| POST | `/v1/console/account/2fa/disable/confirm` | `{ "code" }` | `204` |

`start` et `resend` : rate limit `check("two_factor_send")`.  
`confirm` : `checkAllowed("two_factor_confirm")` ; code faux → `recordFailure`.

Le défi `enable` / `disable` est retrouvé par `user_id` de la session et `purpose`. Le client n’envoie pas de `challenge_token` sur ces routes.

### 11.5 `GET /v1/console/me`

Ajout : `"two_factor_enabled": true | false`.  
Pas de date d’activation dans cette livraison. Pas d’adresse masquée supplémentaire : l’e-mail du compte est déjà dans `/me`.

### 11.6 Codes d’erreur nouveaux

| HTTP | `code` | Quand |
|---|---|---|
| 401 | `invalid_two_factor_code` | Code faux, essais encore ouverts. Message unique. |
| 401 | `two_factor_locked` | Plafond d’essais atteint. Défi clos. |
| 409 | `two_factor_already_enabled` | `enable/start` alors que déjà active. |
| 409 | `two_factor_not_enabled` | `disable/start` alors que inactive. |
| 503 | `mail_unavailable` | Le port mail a levé. Aucune session, aucun état 2FA modifié. |
| 400 | `invalid_or_expired_token` | Défi absent, expiré, consommé, jeton inconnu. Déjà utilisé par M2. |
| 400 | `validation_error` | Code hors format, champ manquant. |
| 429 | `rate_limited` | Fenêtre IP, ou renvoi avant 60 s. |

`invalid_credentials` reste le refus du mot de passe. Un code faux ne réutilise pas ce code.

## 12. E-mail

Nouveau gabarit : `two_factor_code`.  
Sujet : `Votre code de connexion — Recogniz-Me`.

Le code voyage dans `extras` (`{{code}}`, `{{purpose_label}}`, `{{ttl_minutes}}`). L’argument `url` du port peut être la page `/login` de la console, sans le code dans l’URL.

`MailPort` gagne de quoi relire le dernier code en test, sur le même modèle que `lastUrl` :

- `lastCode(correlationId)`
- `lastCodeForTemplate(template)`

`LoggingMailAdapter` et `SmtpMailAdapter` remplissent cette mémoire de processus. En mode `log`, le journal local peut porter le code, comme il porte déjà l’URL de vérification. En mode `smtp`, le journal applicatif porte `template` et `correlation_id` (`user_id`). Il ne porte pas le code.

`correlation_id` = `user_id`.

Texte du message, français :

> Votre code Recogniz-Me est **042891**. Il expire dans 10 minutes. Si vous n’êtes pas à l’origine de cette demande, ignorez ce message et changez votre mot de passe.

`purpose_label` :

| `purpose` | Libellé |
|---|---|
| `login` | connexion à la console |
| `enable` | activation de l’authentification à deux facteurs |
| `disable` | désactivation de l’authentification à deux facteurs |

Le HTML reprend `mail/layout.html`, accent `#0f7a4d`, code en grand, pas de bouton qui contiendrait le code dans un lien.

## 13. Interface console

Langue : français, clés i18n. Charte M0. Layout public pour `/login/code`.

| Route | Accès | Contenu |
|---|---|---|
| `/login` | public | Formulaire actuel. Si la réponse est `200` + `two_factor_required`, redirection `/login/code`. |
| `/login/code` | public, cookie `rm_2fa_challenge` exigé | Champ code, renvoyer, retour login. Sans cookie : redirection `/login`. |
| `/settings/account` | session | Ligne « Authentification à deux facteurs », état Activée / Désactivée, action Activer ou Désactiver. |

`/login/code` entre dans les chemins publics du middleware et dans `AUTH_PATHS` (`safeNextPath` ne doit pas y renvoyer après login).

Champ code : `inputmode="numeric"`, `autocomplete="one-time-code"`, `maxLength={6}`, six chiffres. Coller un code à six chiffres est accepté.

Messages :

| Situation | Texte |
|---|---|
| Code faux | Code incorrect. |
| Verrouillé | Trop de tentatives. Reconnectez-vous. |
| Expiré | Ce code n’est plus valable. Reconnectez-vous. |
| Renvoi trop tôt | Patientez avant de renvoyer un code. |
| Mail indisponible | L’envoi du code a échoué. Réessayez dans un moment. |
| Activation réussie | L’authentification à deux facteurs est activée. |
| Désactivation réussie | L’authentification à deux facteurs est désactivée. |

L’écran de code n’affiche pas l’e-mail en entier. Il peut afficher une forme masquée déjà calculée côté serveur plus tard ; cette livraison peut dire « un code a été envoyé à l’adresse de votre compte ».

Le bandeau propriétaire « la 2FA sera exigée plus tard » est retiré. À la place, si `role = owner` et `two_factor_enabled = false`, le compte affiche « Activez l’authentification à deux facteurs pour protéger ce compte. » Ce n’est pas un blocage.

## 14. Cookies

| Cookie | Où | Durée | Rôle |
|---|---|---|---|
| `rm_session` | API puis Next | 7 jours | Session console. Inchangé. |
| `rm_2fa_challenge` | Next seulement | 10 minutes | Jeton de défi de login. httpOnly, SameSite=Lax, path `/`. Secure hors local, même drapeau que la session. |

`rm_2fa_challenge` n’est pas lu par l’API. Next le convertit en `challenge_token` dans le JSON. Un navigateur qui présente seulement ce cookie sur `/v1/console/me` reçoit `401`.

Après succès 2FA, logout, ou abandon : Next efface `rm_2fa_challenge`.

## 15. Règles

| ID | Règle |
|---|---|
| **RG-2FA-01** | Un compte naît avec `two_factor_enabled = false`. |
| **RG-2FA-02** | Seul le titulaire active ou désactive sa 2FA. |
| **RG-2FA-03** | Activer et désactiver exigent session + mot de passe actuel + code e-mail. |
| **RG-2FA-04** | Login d’un compte protégé : mot de passe d’abord, code ensuite. Pas de `rm_session` entre les deux. |
| **RG-2FA-05** | Login d’un compte non protégé : `204` + `rm_session`, comme M2. |
| **RG-2FA-06** | Le code a six chiffres, TTL 10 minutes, cinq essais, usage unique. |
| **RG-2FA-07** | Code et jeton de défi : hash SHA-256 + `kyc.ip-hash-pepper`. Brut seulement dans le mail ou dans la réponse de défi. |
| **RG-2FA-08** | Un nouveau défi du même usage consomme le précédent encore ouvert. |
| **RG-2FA-09** | Renvoi : 60 s minimum, nouveau code, compteur d’essais remis à zéro, même défi de login. |
| **RG-2FA-10** | Comparaison du code : égalité à temps constant sur les hash. |
| **RG-2FA-11** | E-mail inconnu et mot de passe faux : même `401`, aucun mail 2FA. |
| **RG-2FA-12** | Échec d’envoi : `503` `mail_unavailable`, état inchangé. |
| **RG-2FA-13** | Reset du mot de passe : 2FA conservée, pas de session ouverte. |
| **RG-2FA-14** | `payload` d’audit sans code, sans e-mail, sans jeton. |
| **RG-2FA-15** | `rm_2fa_challenge` n’authentifie aucune route API. |
| **RG-2FA-16** | Staff, clés d’API, hosted flow : hors de ce défi. |
| **RG-2FA-17** | Rate limit IP : login, `login_2fa`, renvois, `start` / `confirm`. |
| **RG-2FA-18** | Changement de mot de passe en session : mot de passe actuel seulement, comme aujourd’hui. La session a déjà passé le facteur exigé à l’entrée. |
| **RG-2FA-19** | Disable membership, retrait, logout : `deleteByUserId` / invalidation inchangés. Les défis ouverts de ce user sont consommés. |
| **RG-2FA-20** | `GET /me` est la source de l’état affiché. L’UI ne le déduit pas d’un cookie. |

## 16. Journal

| `action` | Quand | `payload` |
|---|---|---|
| `user.two_factor_enabled` | Confirm d’activation | `{}` |
| `user.two_factor_disabled` | Confirm de désactivation | `{}` |
| `user.two_factor_failed` | Code faux ou défi verrouillé, user connu | `{}` |
| `user.login_failed` | Mot de passe faux, inchangé | `{}` |

`resource_type` = `user`, `resource_id` = `user_id`, organisation = membership du titulaire. Un défi de login dont le jeton est inconnu n’écrit pas d’audit (pas d’utilisateur sûr).

## 17. Sécurité

1. Le code n’est jamais placé dans une URL, un query string, ou un `GET`.
2. Le jeton de défi login n’est jamais placé dans une URL. Il vit dans le JSON API → Next, puis dans le cookie httpOnly.
3. Cinq essais ferment le défi. Un nouveau login mot de passe est exigé.
4. Le mail part uniquement après mot de passe juste (login) ou session + mot de passe (activation / désactivation).
5. `LoggingMailAdapter` reste un outil local. La production utilise `smtp`.
6. Les tests lisent le code par `MailPort.lastCode`, pas par une colonne en clair.
7. HTTPS hors local. Cookie Secure hors local.
8. Un compte `disabled` ou une organisation suspendue n’émet pas de défi.

## 18. Données personnelles

Recogniz-Me est responsable du compte console. Le code e-mail sert uniquement à prouver la possession de la boîte au moment du geste. Il n’entre pas dans un dossier d’identité.

| Donnée | Durée | Usage |
|---|---|---|
| `two_factor_enabled` | Vie du compte | Savoir si le login exige le code |
| Défi (hash) | Jusqu’à consommation, expiration, ou 24 h après `created_at` (purge) | Vérifier le code |
| Code en clair | Le temps de l’envoi | Message seulement |
| Journal | Durée d’audit déjà en vigueur | Preuve d’activation / d’échec |

La politique de confidentialité devra nommer le code de connexion parmi les messages de compte, au même titre que la vérification d’adresse et le reset. Cette mise à jour de texte suit la livraison ; elle ne bloque pas le contrat technique.

## 19. Implémentation — ordre

1. Migration `V82`, colonnes `users`, table `two_factor_challenges`, entité, repository.
2. `MailMessage.TWO_FACTOR_CODE`, gabarit HTML, `lastCode` sur le port et les deux adaptateurs.
3. Service de défi : tirage, hash, TTL, essais, rotation, envoi, consommation.
4. Brancher `AccountService.login` : défi ou session.
5. Routes publiques `login/2fa` et `login/2fa/resend` ; `SecurityConfig` `permitAll`.
6. Routes console enable / disable ; `GET /me`.
7. Console : `loginAction` gère `200` et `204` ; page `/login/code` ; cookie de défi ; middleware.
8. `/settings/account` : état, activation, désactivation ; retrait du bandeau d’attente.
9. Tests API et parcours console.
10. Phrase de confidentialité sur les messages de compte.

Composants existants à étendre, pas à dupliquer : `AccountService`, `AccountController`, `ConsoleController`, `MailPort`, `AuthRateLimiter`, `SessionService`, `web/console` login et compte.

## 20. Preuves

Tests d’API, `MailPort` en mode log.

| # | Disposition | Attendu |
|---|---|---|
| 1 | Login compte sans 2FA, mot de passe juste | `204`, `rm_session`, `GET /me` `two_factor_enabled: false` |
| 2 | Activer : start + code lu dans `lastCode` + confirm | `204`, `/me` `two_factor_enabled: true`, audit `user.two_factor_enabled` sans code |
| 3 | Login du même compte, mot de passe juste | `200`, `two_factor_required`, pas de `Set-Cookie` `rm_session`, mail `two_factor_code` |
| 4 | `GET /v1/console/me` sans session, avec seulement le jeton de défi | `401` |
| 5 | `POST /login/2fa` bon jeton, bon code | `204`, `rm_session`, `/me` `200` |
| 6 | Rejouer le même code | `400` `invalid_or_expired_token` |
| 7 | Code faux | `401` `invalid_two_factor_code`, pas de session |
| 8 | Cinq codes faux | `401` `two_factor_locked` ; le bon code ensuite est refusé |
| 9 | Code après 10 minutes | `400` `invalid_or_expired_token` |
| 10 | Resend après 60 s | `204`, ancien code refusé, nouveau code accepté |
| 11 | Resend avant 60 s | `429` |
| 12 | Login mot de passe faux, compte protégé | `401` `invalid_credentials`, aucun mail 2FA |
| 13 | Enable avec mauvais mot de passe | `401`, 2FA toujours inactive |
| 14 | Disable : start + code + confirm | `/me` `two_factor_enabled: false` ; login suivant = `204` direct |
| 15 | Reset mot de passe d’un compte protégé | mot de passe changé ; login exige encore le code |
| 16 | `enable/start` déjà active | `409` `two_factor_already_enabled` |
| 17 | Membre d’une autre organisation | aucune route ne lit ni ne change la 2FA d’autrui |
| 18 | Staff `POST /v1/admin/login` | inchangé, pas de défi e-mail |
| 19 | Gabarit rendu | HTML contient le code, le TTL, l’accent de marque ; pas le code dans une URL |
| 20 | Journal | aucun `payload` ne contient le code, l’e-mail ou le jeton |

Démo console : compte neuf → login sans code → activer depuis Sécurité → logout → login → page code → code du mail (ou log local) → console → désactiver → login sans code.

Kill : session ouverte après mot de passe seul sur un compte protégé ; code en clair en base ; code dans `audit_events.payload` ; `rm_2fa_challenge` accepté comme session ; 2FA staff ou biométrie mélangée à ce flux.

## 21. Critères d’acceptation

1. Un titulaire active la 2FA depuis `/settings/account` avec mot de passe et code e-mail. `/me` passe à `two_factor_enabled: true`.
2. Ensuite, le mot de passe juste n’émet pas `rm_session`. La console affiche `/login/code`.
3. Le code reçu ouvre la session. Un code faux, expiré, rejoué ou trop souvent faux ne l’ouvre pas.
4. Un compte qui n’a pas activé la 2FA se connecte comme avant (`204` + cookie).
5. La désactivation exige mot de passe et code. Le login suivant redevient mot de passe seul.
6. Le reset du mot de passe laisse la 2FA active.
7. L’échec SMTP n’ouvre pas de session et n’active pas la 2FA.
8. Aucune réponse API ne renvoie le code, sauf le mail lui-même.
9. L’admin staff et les clés d’API se comportent comme avant cette livraison.
10. Les comptes déjà en base restent sans 2FA jusqu’à activation.

## 22. Décisions figées

| Sujet | Décision |
|---|---|
| Facteur | Code e-mail à six chiffres. |
| Public | Utilisateurs `users` de la console cliente. |
| Activation | Volontaire, par le titulaire. |
| Entrée | Mot de passe, puis code si le compte est protégé. |
| Session | `rm_session` seulement après le facteur exigé. |
| Défi login | Jeton opaque, cookie Next `rm_2fa_challenge`, 10 minutes. |
| Stockage | Hash poivré du code et du jeton. |
| Reset mot de passe | Ne désactive pas la 2FA. |
| Staff | Hors livraison. TOTP plus tard, autre cookie. |
| Biométrie `authentication` | Hors livraison. |
| Codes de secours | Hors livraison. |
| Obligation d’organisation | Hors livraison. |
| Migration | `V82__two_factor_email.sql`. |
| Version de paramètres | `two-factor-email-1`. |
