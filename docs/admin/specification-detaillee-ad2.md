# Spécification détaillée — AD2 Coquille et login

**Produit :** Recogniz-Me, administration de la plateforme  
**Palier :** AD2  
**Version :** 1.0  
**Date :** 29 novembre 2026  
**Document qui prime :** [`cahier-des-charges-administration.md`](./cahier-des-charges-administration.md)  
**Ordre :** [`roadmap-implementation-admin.md`](./roadmap-implementation-admin.md)  
**Contrat déjà livré :** [`specification-detaillee-ad1.md`](./specification-detaillee-ad1.md)

AD2 ouvre l’application. À la fin du palier, un navigateur sur le port 3003 affiche un login par mot de passe, puis une coquille vide au nom de la personne connectée. L’API ferme la session après 30 minutes sans requête. Les 8 heures absolues d’AD1 ne bougent pas.

Le login console sert de modèle, pas de support. `web/admin` ne reprend ni `rm_session`, ni les pages d’inscription, ni le menu de langue, ni `MeResponse`.

---

## 1. Cas d’utilisation

| ID | Cas | Acteur | Préconditions | Résultat |
|---|---|---|---|---|
| CU-01 | Arriver sur le login | Anonyme | Pas de cookie staff valable | Page `/login`. Aucun module, aucun lien vers la console ou la vitrine. |
| CU-02 | Se connecter | Staff | Compte `active`, mot de passe juste | Cookie `rm_admin_session` sur l’origine 3003. Le navigateur affiche la coquille. |
| CU-03 | Rester sur le login | Anonyme | E-mail inconnu, mot de passe faux, ou compte `disabled` | Même phrase. Pas de cookie. La coquille ne s’affiche pas. |
| CU-04 | Lire la coquille | Staff | Session encore dans les 8 heures et dans les 30 minutes | Accueil : e-mail, rôle en français. Une seule entrée de navigation, Accueil. |
| CU-05 | Se déconnecter | Staff | Session présente | Cookie effacé, ligne supprimée, retour au login. |
| CU-06 | Laisser expirer l’inactivité | Staff | Dernière requête depuis plus de 30 minutes, `expires_at` encore dans le futur | La requête suivante reçoit `401`. La ligne est supprimée. Le navigateur revient au login. |

Pas de CU d’inscription, de mot de passe oublié, de second facteur, ni d’invitation. Le seul compte reste celui de l’amorçage AD1.

---

## 2. Workflow

```
GET /  sans cookie staff
    └─ redirection /login

POST du formulaire  →  action serveur de web/admin
    │
    └─ POST /v1/admin/login   { email, password }     (serveur Next → API :8080)
            │
            ├─ 401 invalid_credentials ──► page login, « Identifiants invalides. »
            ├─ 429 rate_limited ─────────► page login, « Trop de tentatives. Réessayez dans un moment. »
            └─ 204 + Set-Cookie rm_admin_session
                    │
                    └─ Next recopie ce seul cookie, Max-Age 28 800
                            │
                            ▼
                      GET /   (coquille)
                            │
                            └─ GET /v1/admin/me avec Cookie: rm_admin_session=…
                                    │
                                    ├─ 200 ──► accueil, e-mail et rôle
                                    └─ 401 ──► cookie local effacé, /login

Chaque /v1/admin/** authentifié
    │
    ├─ expires_at dépassé ──────────────► supprime la ligne, 401
    ├─ last_seen_at + 30 min dépassé ───► supprime la ligne, 401
    ├─ compte plus active ──────────────► supprime la ligne, 401
    └─ sinon ──► last_seen_at = maintenant
                 expires_at inchangé

Déconnexion
    └─ POST /v1/admin/logout, cookie Next effacé, /login
```

Le navigateur ne parle pas à `:8080`. Il parle à `:3003`. Next appelle l’API et ne lui transmet que `rm_admin_session`, jamais l’en-tête `Cookie` brut du navigateur : cet en-tête peut aussi porter `rm_session`.

---

## 3. Inactivité

AD1 fixe `expires_at` à la création, 8 heures, sans le déplacer. AD2 ajoute le silence.

### 3.1 Colonne

Migration Flyway `V63__staff_session_idle.sql`, après `V62`.

| Colonne | Type | Contraintes |
|---|---|---|
| `last_seen_at` | `TIMESTAMP(6)` | NOT NULL. Sur `staff_sessions`. |

Les lignes déjà présentes reçoivent `last_seen_at = created_at` avant le `NOT NULL`. Une session ouverte depuis plus de 30 minutes meurt à la prochaine présentation. Elle ne gagne pas un délai neuf.

`create` écrit `last_seen_at` égal à `created_at`. Aucune autre colonne. Pas de table nouvelle.

### 3.2 Décision à chaque présentation

`StaffSessionService.authenticate`, dans cet ordre, horloge de l’API :

1. Cookie absent ou hash inconnu → pas de principal.
2. `expires_at` n’est pas strictement après maintenant → suppression, pas de principal.
3. `last_seen_at` plus 30 minutes n’est pas strictement après maintenant → suppression, pas de principal. À 30 minutes pile, la session est morte. Une seconde avant, elle vit.
4. Compte absent ou `status` différent de `active` → suppression, pas de principal.
5. Sinon `last_seen_at` devient maintenant. `expires_at` reste celui de la création. Le cookie n’est pas réémis.

Les deux refus de temps produisent le même `401` qu’AD1 : `unauthorized`, `Invalid or missing session`. La réponse ne dit pas si c’est l’inactivité ou les 8 heures.

`POST /v1/admin/logout` supprime la ligne. Il n’a pas à la prolonger.

Aucune requête périodique du navigateur ne maintient la session. Seule une navigation qui présente le cookie fait avancer `last_seen_at`.

Constante à côté de `TTL` : 30 minutes. Le `Max-Age` du cookie reste 28 800 secondes, côté API et côté Next. L’inactivité est plus courte que le cookie : le navigateur peut encore l’envoyer, le serveur le refuse et efface la ligne.

---

## 4. API

Le contrat d’AD1 ne change pas de forme.

| Route | Changement |
|---|---|
| `POST /v1/admin/login` | Inchangé. `204`, cookie 8 heures. `last_seen_at` naît avec la ligne. |
| `POST /v1/admin/logout` | Inchangé. |
| `GET /v1/admin/me` | Corps inchangé : `email`, `role`. Cette lecture compte comme une activité. |

Pas de route nouvelle. Pas de champ `idle`, pas de date de session dans `/me`. Le débit `admin_login` reste celui d’AD1.

---

## 5. Application `web/admin`

### 5.1 Emplacement

| Sujet | Valeur |
|---|---|
| Dossier | `web/admin` |
| Port | **3003** |
| Script racine | `dev:admin`, qui lance le `dev` de ce dossier |
| Pile | Next.js 15, React 19, comme `web/console` |
| API | `API_BASE_URL`, défaut `http://127.0.0.1:8080` |
| Langue | `fr`. Pas de menu de langue, pas de fichiers `en.json` / `fr.json` recopiés de la console. |

`test-app` écoute déjà le port 3003. Ce n’est pas l’administration : c’est le banc marchand (vérifier, authentifier, webhook). AD2 le passe au port **3004**, script `dev` et `dev:test-app` compris. `web/admin` prend 3003. Les deux processus doivent pouvoir tourner ensemble.

### 5.2 Charte

Les feuilles déjà servies à la console : `tokens.css`, `base.css`, `density.css`, `console.css`, plus `Logo` et `Wordmark`. Pas de `site.css`, pas de `flow.css`, pas de token nouveau.

Titre du document : `Recogniz-Me Administration`. `lang="fr"`.

### 5.3 Pages

Deux pages. Rien d’autre n’est enregistré.

| Chemin | Qui | Contenu |
|---|---|---|
| `/login` | Public | Formulaire e-mail + mot de passe. |
| `/` | Session staff | Coquille : barre, Accueil, identité. |

`/signup`, `/forgot`, `/reset`, `/verify`, `/totp`, `/organizations`, `/equipe` ne sont pas des pages. Un chemin inconnu est un 404 de Next. Il n’affiche pas la coquille et ne redirige pas vers un module.

`/` sans session redirige vers `/login`. `/login` avec une session valable redirige vers `/`. Un `401` de `/v1/admin/me` efface le cookie local avant cette redirection, sinon un cookie mort ferait une boucle.

Paramètre `next` : chemin relatif qui commence par `/` et pas par `//`. `/login` n’est pas une cible. Toute autre valeur ramène à `/`.

### 5.4 Login

Champs : e-mail (`type=email`, `autoComplete=email`, 255) et mot de passe (`type=password`, `autoComplete=current-password`, 128). Les deux requis. Bouton « Se connecter », désactivé pendant l’envoi, libellé « Connexion… ».

L’action serveur poste `{ email, password }` sur `POST /v1/admin/login`. Elle ne lit pas `/v1/account/login`.

| Réponse API | Phrase affichée |
|---|---|
| `401` `invalid_credentials` | Identifiants invalides. |
| `429` `rate_limited` | Trop de tentatives. Réessayez dans un moment. |
| `400` `validation_error` | Vérifiez l’e-mail et le mot de passe. |
| API injoignable | Service indisponible. |

La phrase est la même pour un e-mail inconnu, un mauvais mot de passe et un compte `disabled`. Le message anglais de l’API n’est pas recopié. Le mot de passe n’apparaît pas dans l’URL ni dans un log de l’application.

Succès : Next pose `rm_admin_session` à partir du `Set-Cookie` de l’API, et seulement ce nom. Attributs du pot Next : `HttpOnly`, `SameSite=Lax`, `Path=/`, `Max-Age` 28 800. Pas le délai de 7 jours de la console. Puis redirection vers `next` ou `/`.

Le nom `rm_admin_session` contient les lettres `session`. Le filtre qui recopie le cookie compare le nom entier. Reprendre l’expression de la console qui cherche `rm_session` poserait le mauvais jeton, ou n’en poserait aucun.

Aucun lien sous le formulaire. Pas de « mot de passe oublié », pas de « créer un compte », pas de champ à 6 chiffres.

### 5.5 Coquille

Barre du haut : marque Recogniz-Me, le mot Administration, l’e-mail, le rôle, le bouton « Se déconnecter ».

Le rôle affiché est un libellé, pas le code stocké :

| `role` de `/me` | Libellé |
|---|---|
| `support` | Support |
| `conformite` | Conformité |
| `administrateur` | Administrateur |

Navigation : une entrée, « Accueil », vers `/`. Les entrées du cahier (Organisations, Dossiers, Intégrations, Webhooks, Facturation, Référentiels, Journal, Équipe) arrivent avec le palier qui les livre. AD2 ne les dessine pas, même désactivées.

L’accueil montre l’e-mail, le libellé de rôle, et la phrase « Aucun module dans ce palier. » Pas de compteur, pas de solde, pas de nom d’organisation, pas de tableau.

« Se déconnecter » appelle `POST /v1/admin/logout` avec le cookie staff, efface le cookie Next, et ouvre `/login`.

### 5.6 Ce que les autres applications ne gagnent pas

`web/site` et `web/console` ne reçoivent aucun lien, aucune variable et aucune mention de l’origine `3003` ni de `web/admin`. Le banc `test-app` change seulement de port. La vitrine continue de pointer la console sur `3000`.

---

## 6. Règles

| ID | Règle |
|---|---|
| **RG-AD2-01** | Le navigateur de l’administration appelle `:3003`. L’appel à `:8080` est fait par Next. |
| **RG-AD2-02** | Next envoie à l’API le cookie `rm_admin_session` seul. |
| **RG-AD2-03** | `expires_at` ne bouge pas après le login. `last_seen_at` avance à chaque présentation acceptée. |
| **RG-AD2-04** | À `last_seen_at` + 30 minutes, la ligne est supprimée et la réponse est le `401` de session d’AD1. |
| **RG-AD2-05** | Le `Max-Age` recopié par Next est 28 800 secondes. |
| **RG-AD2-06** | Les trois échecs de login affichent la même phrase française. |
| **RG-AD2-07** | Les seules pages sont `/login` et `/`. |
| **RG-AD2-08** | `web/site` et `web/console` ne citent pas le port 3003. |
| **RG-AD2-09** | Aucun champ, aucune page et aucun secret TOTP. |
| **RG-AD2-10** | La coquille n’affiche pas un dossier, une organisation, un solde ni un secret. |

---

## 7. Preuves

### 7.1 API

Les cas d’AD1 restent verts. Ce palier ajoute :

| # | Disposition | Attendu |
|---|---|---|
| 1 | Login réussi | `last_seen_at` égal à `created_at`. `expires_at` = création + 8 heures. |
| 2 | `last_seen_at` il y a 29 minutes, `expires_at` dans le futur | `GET /v1/admin/me` → `200`. `last_seen_at` a avancé. `expires_at` est le même. |
| 3 | `last_seen_at` il y a 30 minutes pile, `expires_at` dans le futur | `401` `unauthorized`. Ligne supprimée. |
| 4 | `last_seen_at` à l’instant, `expires_at` passé | `401`. Ligne supprimée. L’activité récente ne prolonge pas les 8 heures. |
| 5 | `POST /v1/admin/login` et `GET /v1/admin/me` | Corps et codes identiques à AD1. |

### 7.2 Navigateur

À vérifier dans un navigateur externe, application `dev:admin` et API démarrées. Le compte est celui de l’amorçage.

| # | Geste | Attendu |
|---|---|---|
| 1 | Ouvrir `http://localhost:3003/` | La page login. Pas de code à 6 chiffres, pas de lien d’inscription. |
| 2 | Mauvais mot de passe | « Identifiants invalides. » L’URL reste `/login`. |
| 3 | Bon mot de passe | L’accueil affiche l’e-mail et « Administrateur ». La navigation ne contient qu’Accueil. |
| 4 | Recharger `/` | Même accueil. `GET /v1/admin/me` a répondu 200. |
| 5 | Se déconnecter | `/login`. Revenir à `/` redemande le mot de passe. |
| 6 | Ouvrir la console `3000` dans le même navigateur, sans y être connecté | La console affiche son propre login. Le cookie staff ne l’ouvre pas. |
| 7 | `http://localhost:3004` | Le banc marchand, si on le lance. Plus rien sur 3003 à part l’administration. |

Contrôle de dépôt, sans navigateur : `web/site` et `web/console` ne contiennent pas la chaîne `3003`. `web/admin` ne contient pas de page `signup`, `forgot` ou `totp`.

---

## 8. Hors de ce palier

| Sujet | Palier |
|---|---|
| Journal d’une connexion ou d’une déconnexion | AD3 |
| Invitation, second compte, retrait | AD4 |
| Entrées de navigation et leurs pages | AD4 à AD10, chacune avec son module |
| Compteurs de l’accueil | AD10 |
| TOTP devant ce même formulaire | après AD10 |

AD3 branchera le journal sur le login et le logout sans changer la page ni le cookie. Les modules s’ajoutent dans la navigation déjà posée, sans nouveau login.
