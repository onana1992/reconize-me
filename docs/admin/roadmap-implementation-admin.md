# Roadmap d’implémentation — Administration de la plateforme

**Produit :** Recogniz-Me  
**Livrable :** `web/admin` + `/v1/admin/**`  
**Version du document :** 1.5  
**Date :** 29 novembre 2026  
**Statut :** AD10 livré. Le cycle AD0–AD10 est fermé.

**1.5 :** AD7, AD8, AD9 et AD10 sont livrés. Le détail est [`specification-detaillee-ad7.md`](./specification-detaillee-ad7.md), [`specification-detaillee-ad8.md`](./specification-detaillee-ad8.md), [`specification-detaillee-ad9.md`](./specification-detaillee-ad9.md) et [`specification-detaillee-ad10.md`](./specification-detaillee-ad10.md).  
**1.4 :** AD6 est livré. Le détail est [`specification-detaillee-ad6.md`](./specification-detaillee-ad6.md).  
**1.3 :** AD5 est livré. Le détail est [`specification-detaillee-ad5.md`](./specification-detaillee-ad5.md).  
**1.2 :** Les modules du cahier sont repris dans la vue d’ensemble. Les référentiels restent une lecture d’AD5.  
**1.1 :** AD2 est le login par mot de passe et la coquille. Le TOTP sort de ce cycle.  
**Documents liés :**

- [`cahier-des-charges-administration.md`](./cahier-des-charges-administration.md) — le contrat (prime)
- [`specification-detaillee-ad1.md`](./specification-detaillee-ad1.md) — AD1, clôture d’accès
- [`specification-detaillee-ad2.md`](./specification-detaillee-ad2.md) — AD2, coquille et login
- [`specification-detaillee-ad3.md`](./specification-detaillee-ad3.md) — AD3, journal staff
- [`specification-detaillee-ad4.md`](./specification-detaillee-ad4.md) — AD4, équipe
- [`specification-detaillee-ad5.md`](./specification-detaillee-ad5.md) — AD5, lectures au niveau statut et référentiels
- [`specification-detaillee-ad6.md`](./specification-detaillee-ad6.md) — AD6, extraits et médias
- [`specification-detaillee-ad7.md`](./specification-detaillee-ad7.md) — AD7, suspension
- [`specification-detaillee-ad8.md`](./specification-detaillee-ad8.md) — AD8, révocation de clé
- [`specification-detaillee-ad9.md`](./specification-detaillee-ad9.md) — AD9, relance des webhooks
- [`specification-detaillee-ad10.md`](./specification-detaillee-ad10.md) — AD10, avoir et accueil
- [`../MVP/specification-m2-compte-client.md`](../MVP/specification-m2-compte-client.md) — session `rm_session`, à ne pas réutiliser
- [`../MVP/cahier-des-charges-mvp.md`](../MVP/cahier-des-charges-mvp.md) — crédit, prix, ledger
- [`../specs/cahier-des-charges-integration.md`](../specs/cahier-des-charges-integration.md) — clé, webhook, relance déjà côté client

Ce document dit **dans quel ordre** construire l’administration. Un palier n’est pas vert tant que son livrable n’est pas démontrable par un test, sans ouvrir le palier suivant. Le cahier des charges prime si ce document et lui divergent.

Durée indicative : **six semaines**. AD1–AD2 tiennent en une semaine. AD5, AD6 et AD7 sont les paliers larges.

---

## 1. Où on en est

AD1 à AD10 sont livrés : compte staff, cookie `rm_admin_session`, `web/admin` sur le port 3003, inactivité de 30 minutes, journal, invitation, retrait, lectures au niveau statut, référentiels, extraits et médias avec motif, suspension, révocation de clé, relance des webhooks en échec, avoir et accueil. Le dernier administrateur actif ne part pas. Le prix affiché et le TOTP restent hors cycle.

| Brique | État |
|---|---|
| Console cliente | `web/console`, port 3000, cookie `rm_session`, rôles d’organisation |
| Session | `SessionAuthenticationFilter` ne couvre que `/v1/console/**` et `/v1/account/logout` |
| Chaîne de sécurité | Toute route non listée est `permitAll`, y compris un futur `/v1/admin/**` tant qu’il n’est pas déclaré |
| Clé d’API | Filtre Bearer séparé. Ne doit jamais établir un principal sur `/v1/admin/**` |
| Organisation | `organizations.status` existe, défaut `active`. Aucune route ne l’écrit encore |
| Ledger | `TOPUP` et `DEBIT` seulement. Pas de motif sur la ligne |
| Journal client | `audit_events.organization_id` obligatoire. Inadapté à une connexion staff |
| Relance webhook | `WebhookService.retry`, bornée à l’organisation et à l’intégration de l’appelant |
| Catalogue, gabarits, planchers | Lus dans `/v1/admin/references`. Aucune route d’écriture |
| Second facteur | Absent. Il le reste pendant AD0–AD10 |

```
web/site :3002          web/console :3000         web/flow :3001
     │                        │                        │
     └────────────────────────┼────────────────────────┘
                              ▼
                    api :8080  /v1/**
                    cookie client rm_session
                    clé ky_test_ / ky_live_

À ajouter, à côté, sans partager la session :

web/admin :3003  →  cookie rm_admin_session  →  /v1/admin/**
```

---

## 2. Cible

**Happy path.** Un administrateur, créé hors écran, se connecte par mot de passe, invite un support et une conformité. Le support voit les organisations, le statut des dossiers, les préfixes de clés, les webhooks en échec et le solde. La conformité ouvre une fiche avec un motif et voit les extraits. L’administrateur suspend une organisation : la clé et la console de ce client échouent ensuite, les dossiers restent lisibles dans l’administration. Il révoque une clé, relance une livraison `failed`, passe un avoir de 50 $. Le ledger client montre l’ajustement et le motif, pas le nom de l’opérateur.

**Preuve.** Chaque palier se démontre par un test d’API. L’écran vient dans le même palier dès qu’AD2 a posé la coquille. Un test qui forge un `ConsolePrincipal` pour appeler une méthode admin ne compte pas.

---

## 3. Décisions déjà figées

Elles viennent du cahier. Ce cycle ne les rouvre pas.

| Sujet | Décision |
|---|---|
| Application | `web/admin`, port 3003, charte déjà livrée (`packages/brand`, tokens de la console) |
| Cookie | `rm_admin_session`. `HttpOnly`, `SameSite=Lax`. 8 heures, inactivité 30 minutes |
| API | `/v1/admin/**` seulement |
| Comptes | Table staff séparée de `users`. Même e-mail possible des deux côtés, deux mots de passe |
| Rôles | `support`, `conformite`, `administrateur` |
| Second facteur | Hors de ce cycle. Session après le mot de passe |
| Premier compte | Amorçage hors écran, seulement si la table staff est vide |
| Journal staff | Table dédiée. `audit_events` reste le journal client |
| Suspension | Colonne `organizations.status`, défaut `active`. Ne révoque pas les clés |
| Avoir | Nouveau type de ledger. Plafond 100 000 $. Solde plancher à zéro |
| Revue, impersonation, prix, planchers éditables | Absents de ce cycle |

**Arrêt de tout le cycle :** une route `/v1/admin/**` atteignable sans session staff ; un cookie `rm_session` ou une clé Bearer acceptés sur ces routes ; le cookie staff accepté sur `/v1/console/**` ou sur l’API publique des produits ; un secret de clé, de webhook, Stripe, AWS ou OpenSanctions dans une réponse ; un bouton ou une route qui pose une décision de dossier ; un payload de journal qui contient un numéro de pièce, une date de naissance, un nom ou une image ; une session staff encore valide après retrait.

---

## 4. Principes d’ordre

1. **La clôture avant le premier contrôleur métier.** Aujourd’hui `anyRequest()` est `permitAll`. La première route admin et le `authenticated()` de `/v1/admin/**` arrivent dans le même palier.
2. **Un principal staff distinct.** Pas de réutilisation de `ConsolePrincipal`, ni d’un appel admin qui emprunte `WebhookService.retryConsole`.
3. **La coquille après la clôture.** AD2 pose le login par mot de passe, la durée de session et l’application vide. Les modules viennent ensuite. Le TOTP n’est pas dans ce cycle.
4. **Le journal avant la première lecture sensible et avant la première écriture.** AD6, AD7, AD8, AD9 et AD10 appellent le helper d’AD3. Ils n’écrivent pas dans `audit_events`.
5. **Le statut avant l’extrait.** Les listes et les fiches d’AD5 ne sérialisent pas l’identité. AD6 ajoute l’extrait sur une route séparée, avec motif.
6. **La barrière de suspension dans les chemins qui existent déjà**, pas seulement un drapeau affiché. Login console, sessions `rm_session`, filtre de clé, créations, pas suivant du parcours hébergé, émission de webhook.
7. **Les écritures d’exploitation après la lecture.** On révoque, on relance et on crédite un objet qu’on sait déjà afficher sans son secret.
8. **Un livrable démontrable par palier.** Pas d’écran de revue « en attendant », pas de TOTP « en attendant », pas de publication de plancher, pas de dépôt de spécimen.

---

## 5. Vue d’ensemble

```
AD0  décisions (cahier + cette roadmap)
        │
        ▼
AD1  clôture : cookie, principal, seed, refus croisés
        │
        ▼
AD2  coquille web/admin (login mot de passe)
        │
        ▼
AD3  journal staff
        │
        ▼
AD4  équipe : invitation, retrait, dernier administrateur
        │
        ▼
AD5  lectures au niveau statut + référentiels
        │
        ├──────────────► AD6 extraits et médias (motif)
        │
        ▼
AD7  suspension, branchée sur les chemins client
        │
        ├─► AD8 révocation de clé
        ├─► AD9 relance des webhooks failed
        └─► AD10 avoir + ledger client + accueil
```

| Palier | Livrable démontrable |
|---|---|
| **AD0** | Ce document et le cahier. Rien à coder |
| **AD1** | Cookie staff, seed, `/v1/admin/**` fermé, client refusé. **Livré** |
| **AD2** | Login mot de passe sur le port 3003, aucun module derrière. **Livré** |
| **AD3** | Helper de journal et lecture du journal. **Livré** |
| **AD4** | Invitation, trois rôles, retrait qui tue la session. **Livré** |
| **AD5** | Listes et fiches sans identité. Référentiels : lecture du catalogue, des gabarits et des planchers. **Livré** |
| **AD6** | Extraits et médias pour la conformité, avec motif. **Livré** |
| **AD7** | Organisation suspendue : le client est bloqué, l’admin lit encore. **Livré** |
| **AD8** | Révocation par l’identifiant de clé. Le secret n’est pas dans la réponse. **Livré** |
| **AD9** | Relance d’un `failed` seulement. **Livré** |
| **AD10** | Avoir visible dans le ledger client. Accueil chiffré. **Livré** |

### Modules du cahier

Chaque ligne du périmètre (§3.1) a un palier. Les référentiels ne sont pas un palier à part : ils se lisent dans AD5, avec les autres lectures qui ne montrent pas une personne.

| Module | Palier | Ce que l’écran permet |
|---|---|---|
| Équipe plateforme | AD4 | Invitation, rôles, retrait |
| Organisations | AD5, AD7 | Liste et fiche, puis suspension et réactivation |
| Identité | AD5, AD6 | Statut et décision, puis extraits et médias |
| Authentification | AD5, AD6 | Sessions et enrôlements, puis extraits |
| AML | AD5, AD6 | Issue, catégories, score, puis correspondances |
| Intégrations | AD5, AD8 | Préfixe de clé, produit, mode, état, puis révocation |
| Webhooks | AD5, AD9 | Livraisons en échec, puis relance du même corps |
| Facturation | AD5, AD10 | Solde, ledger, consommation, puis avoir |
| **Référentiels** | **AD5** | Lecture du catalogue documentaire, des gabarits d’authenticité, des planchers de politique |
| Journal | AD3, AD6 | Actions staff, puis journal client lu organisation par organisation |

### Parallélisme autorisé

| En même temps | Condition |
|---|---|
| **AD6** après **AD5** | La route extrait est une autre ressource que la fiche statut |
| **AD8, AD9, AD10** après **AD7** | La relance et l’avoir doivent connaître `suspended` |
| Référentiels dans **AD5** | Lecture seule, aucun écriture de schéma |
| Guide d’ajout d’une pièce, publication de plancher, changement de prix, TOTP | **Hors cycle** |

Interdit : AD5 sans le refus JSON des champs d’identité ; AD6 sans ligne de journal ; AD7 qui se contente de masquer un bouton dans `web/console` ; AD8 qui réutilise la réponse d’émission de clé.

---

## 6. AD1 — Clôture d’accès

Le détail est [`specification-detaillee-ad1.md`](./specification-detaillee-ad1.md). Ce palier pose la frontière. Aucun dossier, aucune organisation listée.

**À construire**

- Table des comptes staff (e-mail unique dans cette table, mot de passe BCrypt, rôle, état).
- Table des sessions staff, distincte du magasin `rm_session`.
- Cookie `rm_admin_session`.
- Filtre qui ne s’active que sur `/v1/admin/**`, principal dédié, rôle relu à chaque requête.
- `SecurityConfig` : `/v1/admin/**` est `authenticated`. Le filtre de clé d’API ignore ce préfixe. Le filtre `rm_session` ignore ce préfixe.
- Amorçage : si aucun staff n’existe, un administrateur est créé depuis la configuration du processus (e-mail + hash). Une deuxième exécution ne crée rien et n’écrase pas le mot de passe.
- `POST /v1/admin/login` et `POST /v1/admin/logout`. Pas de `POST /v1/admin/signup`.

**Preuve**

- Cookie `rm_session` valide sur `GET /v1/admin/me` → refus.
- Clé `ky_live_` sur la même route → refus.
- Cookie staff sur `GET /v1/console/...` et sur `POST /v1/verifications` → refus.
- Login du seed → `GET /v1/admin/me` renvoie l’e-mail et le rôle `administrateur`.
- Mauvais mot de passe → refus, aucune session.

**Hors palier.** Écrans, liste d’organisations. Le TOTP est hors cycle.

---

## 7. AD2 — Coquille et login

Le détail est [`specification-detaillee-ad2.md`](./specification-detaillee-ad2.md). Le mot de passe ouvre la session. L’application s’affiche, encore sans module.

**À construire**

- Durée 8 heures, inactivité 30 minutes, les deux appliquées côté serveur.
- Application `web/admin` (Next.js, port 3003, `dev:admin` à la racine). Pages : login, coquille vide.
- Aucun lien ajouté dans `web/site` ni dans `web/console`.
- Aucune page de code TOTP, aucun secret TOTP, aucun code de secours.

**Preuve**

- Mot de passe juste → `GET /v1/admin/me` passe et le navigateur arrive sur la coquille.
- Mot de passe faux → pas de session.
- Au-delà de 30 minutes sans requête, la session est close.
- La vitrine et la console ne contiennent pas l’origine 3003.
- Le parcours de login ne demande pas de code à 6 chiffres.

**Hors palier.** Invitation d’un second compte. Le seed reste le seul utilisateur. TOTP.

---

## 8. AD3 — Journal staff

Le détail est [`specification-detaillee-ad3.md`](./specification-detaillee-ad3.md). Le helper existe avant les modules qui devront l’appeler. La lecture du journal est un écran : connexions et déconnexions.

**À construire**

- Table `staff_audit_events` : acteur staff, action, type de ressource, identifiant, `organization_id` nullable, motif, date, adresse IP.
- Helper unique. Les paliers suivants passent par lui.
- `GET /v1/admin/audit`, paginé, les trois rôles.
- Écran Journal.
- Le payload est un JSON d’identifiants. Le helper refuse d’enregistrer un champ `first_name`, `last_name`, `birth_date`, `document_number`, `secret`, ou un contenu d’image.

**Preuve**

- Le login produit une ligne, sans organisation.
- Un payload contenant un numéro de pièce est rejeté par le helper (test unitaire).
- `audit_events` ne reçoit pas ces lignes.

**Hors palier.** Journal client d’une organisation (AD6, lu par conformité et administrateur).

---

## 9. AD4 — Équipe

Le détail est [`specification-detaillee-ad4.md`](./specification-detaillee-ad4.md). Trois personnes peuvent se connecter, avec des droits différents, avant qu’un dossier ne soit affiché.

**À construire**

- Invitation par un administrateur : e-mail, rôle `support`, `conformite` ou `administrateur`, lien à expiration.
- L’invité pose son mot de passe et arrive sur l’accueil. Pas de page d’inscription publique, pas de TOTP.
- Retrait et changement de rôle : la session tombe à la requête suivante.
- Le dernier administrateur actif ne part pas et ne change pas de rôle.
- Écran Équipe, visible selon le rôle : les trois lisent la liste, seul l’administrateur invite et retire.

**Preuve**

- Un support invité se connecte et reçoit un refus sur `POST /v1/admin/staff`.
- Retirer ce support : sa requête suivante est refusée.
- Retirer le seul administrateur : refus, compte intact.
- Chaque invitation et chaque retrait a une ligne de journal, sans le lien d’invitation en clair.

**Hors palier.** Mot de passe oublié public. SSO.

---

## 10. AD5 — Lectures au niveau statut

Livré. Le détail est [`specification-detaillee-ad5.md`](./specification-detaillee-ad5.md). Ouvrir la plateforme sans montrer une personne. Les trois rôles voient la même forme de réponse. Le prix affiché est celui de `kyc.billing`. L’accueil ne fabrique pas de compteurs : ils sont AD10.

**À construire**

- `GET` organisations : nom, slug, date, statut (toutes `active` tant qu’AD7 n’a pas écrit la colonne — la colonne est ajoutée ici, défaut `active`), solde, nombre d’intégrations.
- Fiche organisation : membres (e-mail, rôle client, état), intégrations (produit, mode, préfixe, révocation), compteurs de dossiers, dix dernières écritures de ledger. Pas de secret, pas de jeton hébergé.
- Listes et fiches identité, authentification (sessions et enrôlements), AML : identifiants, statuts, décisions, raisons, versions, scores, catégories, source nommée. Le sérialiseur de ce palier n’a pas les champs d’identité.
- Intégrations transverses : préfixe seulement.
- Webhooks : livraisons, filtre `failed` par défaut. Lecture de `delivered`. Pas de bouton Relancer.
- Facturation en lecture : solde, prix configurés (0,80 $ identité seule, 1,30 $ avec criblage, 0,10 $ authentification, 0,50 $ criblage), packs, ledger, consommation. Pas d’écriture.
- **Référentiels.** Lecture du catalogue documentaire, des gabarits d’authenticité, des planchers de politique. Les trois rôles. Aucune route d’écriture : un `POST` sur ces chemins n’existe pas.
  - Catalogue : une ligne par définition (code, pays, type, côté, version active). Commun, sans organisation.
  - Gabarits : identifiant, version de moteur, somme présente ou absente. Pas de téléversement.
  - Planchers : trois fiches (identité, authentification, AML) avec les bornes du cahier.
- Écrans correspondants dans la coquille. L’accueil peut afficher des zéros ; les vrais compteurs sont AD10.
- Les listes filtrent par organisation, intégration, statut, dates.

**Preuve**

- La réponse JSON d’une fiche vérification, pour un support comme pour un administrateur, ne contient ni prénom, ni nom, ni date de naissance, ni numéro, ni URL de média.
- Une clé d’une autre organisation n’apparaît que par son préfixe.
- Le plancher identité affiché est celui du contrat (0,70 / 0,80 / 0,90). Un `POST` sur le chemin des planchers répond 404 ou 405.
- Un dossier d’une autre organisation est lisible. Le même identifiant demandé avec un cookie client sur `/v1/console/**` reste isolé comme aujourd’hui.

**Hors palier.** Motif, médias, suspension effective, révocation, relance, avoir.

---

## 11. AD6 — Extraits et médias

Livré. Le détail est [`specification-detaillee-ad6.md`](./specification-detaillee-ad6.md). Route séparée de la fiche statut. Le support la reçoit en refus.

**À construire**

- `POST` d’ouverture avec motif non vide : identité (extraits), authentification (capture, pas le `FaceId`), AML (sujet et correspondances détaillées).
- La ligne de journal est écrite **avant** la réponse. Elle porte l’identifiant du dossier et le motif, pas le contenu renvoyé.
- Médias par URL courte à usage unique, rôle `conformite` ou `administrateur`.
- Écran : le support voit la fiche AD5 ; la conformité saisit le motif puis les extraits.
- Lecture du journal client d’**une** organisation, depuis sa fiche, pour la conformité et l’administrateur.

**Preuve**

- Support sur la route extrait → refus, et aucune ligne « ouverture » n’est écrite.
- Conformité sans motif → refus.
- Conformité avec motif → extraits présents, journal présent, numéro de pièce absent du journal.
- L’URL de média ne se réutilise pas. Elle n’apparaît pas dans `staff_audit_events`.

**Hors palier.** Export. Décision sur le dossier.

---

## 12. AD7 — Suspension

Le drapeau ne suffit pas. Les chemins du client le consultent.

**À construire**

- `organizations.status` : `active` ou `suspended`. Les lignes existantes migrent en `active`.
- Action administrateur, motif obligatoire, journal.
- Quand le statut est `suspended` :
  - le login console de cette organisation est refusé ;
  - les sessions `rm_session` de ses membres tombent à la requête suivante ;
  - le filtre de clé refuse ses clés ;
  - la création d’une vérification, d’une authentification ou d’un criblage est refusée ;
  - le pas suivant d’un parcours hébergé déjà ouvert échoue sans poser `approved` ;
  - le dispatcher de webhooks ne part plus.
- Les lectures `/v1/admin/**` ignorent cette barrière.
- Réactivation : les clés non révoquées redeviennent valides. Les sessions console ne sont pas recréées. Les dossiers interrompus ne sont pas relancés.
- La suspension ne révoque aucune clé.

**Preuve**

- Après suspension, `POST /v1/verifications` avec la clé live de l’organisation est refusé, et `GET` admin du même dossier répond encore.
- Un membre déjà connecté est refusé à sa prochaine requête console.
- Réactivation : la même clé non révoquée crée à nouveau.
- Un support qui appelle la suspension est refusé, statut inchangé.

**Hors palier.** Suppression de données. Révocation automatique.

---

## 13. AD8 — Révocation de clé

**À construire**

- La liste AD5 reste la source d’affichage.
- L’administrateur révoque. Motif, journal, effet immédiat sur la révocation déjà servie au client.
- Le corps de la réponse de révocation ne contient pas le secret, ni la copie chiffrée, ni le secret de signature.

**Preuve**

- L’appel suivant avec cette clé est refusé.
- La réponse HTTP de l’admin et le journal ne contiennent pas la valeur de la clé.
- Réactiver une organisation ne ressuscite pas une clé révoquée.
- Un rôle support est refusé.

**Hors palier.** Émission d’une clé de remplacement. C’est la console cliente.

---

## 14. AD9 — Relance des webhooks

**À construire**

- Bouton Relancer sur une livraison `failed` d’une organisation `active`.
- La relance réutilise le corps déjà constitué et l’URL déjà enregistrée. Elle ne passe pas par `retryConsole` avec un principal client fabriqué : une méthode staff, qui vérifie `failed`, l’organisation active, le rôle, le motif, puis le journal.
- `delivered` : lecture seule. Organisation suspendue : pas de relance.

**Preuve**

- Une livraison `failed` repart. Le corps comparé au corps stocké est identique.
- Une livraison `delivered` n’a pas de relance staff (le client garde la sienne dans sa console).
- Organisation suspendue : refus, aucun envoi.

**Hors palier.** Édition d’URL ou de secret.

---

## 15. AD10 — Avoir et accueil

**À construire**

- Type de ledger pour l’ajustement, en plus de `TOPUP` et `DEBIT`. Montant strictement positif, plafond 100 000 $, motif obligatoire.
- Le crédit augmente le solde, sans identifiant Stripe.
- Le débit est refusé si le solde passerait sous zéro, et le solde ne bouge pas.
- L’auteur staff est dans le journal staff. La ligne de ledger que le client lit porte le montant, la date et le motif, pas le nom de l’opérateur.
- L’écran `/settings/billing` de la console reconnaît ce type et l’affiche comme ajustement.
- L’accueil admin affiche : organisations actives et suspendues, volume live du jour par produit, livraisons `failed`, solde agrégé. Aucun nom de personne vérifiée.

**Preuve**

- Avoir de 50 $ : le solde admin et le ledger client augmentent de 5 000 cents. Le nom de l’administrateur est absent de la réponse console.
- Débit supérieur au solde : refus, solde identique avant et après.
- Les prix affichés restent ceux de `kyc.billing` et n’ont pas de formulaire.
- L’accueil d’une plateforme sans dossier ne contient aucun champ d’identité.

**Hors palier.** Checkout Stripe. Changement de pack ou de prix.

---

## 16. Carte des critères du cahier

| Critère du cahier | Palier qui le ferme |
|---|---|
| 1. Cookie client refusé | AD1 |
| 2. Session après mot de passe, sans écran TOTP | AD1, AD2 |
| 3. Support sans extrait | AD5, tenu encore en AD6 |
| 4. Extrait + journal sans numéro | AD6 |
| 5. Suspension puis réactivation, données conservées | AD7 |
| 6. Révocation sans secret | AD8 |
| 7. Relance `failed` seulement | AD9 |
| 8. Avoir 50 $, débit sous zéro refusé | AD10 |
| 9. Aucune décision de dossier | Tous : aucune route de revue n’est au catalogue |
| 10. Retrait et dernier administrateur | AD4 |
| 11. Référentiels lus, non enregistrés | AD5 |

---

## 17. Après ce cycle

Ces sujets restent ceux du cahier, section 3.2. Ils n’entrent pas dans AD0–AD10.

| Sujet | Pourquoi plus tard |
|---|---|
| Publier un plancher | Une publication change ce que les clients peuvent enregistrer. C’est une version de moteur, pas un formulaire |
| Activer ou retirer une définition de document | Le registre est déjà la source. Un interrupteur d’écran viendrait après la lecture d’AD5 |
| Déposer un spécimen | Le guide d’ajout d’une pièce reste le chemin |
| Changer le prix ou les packs | Le contrat MVP les fige. L’écran les montre |
| TOTP | Il se placera devant le login déjà livré. Les routes métier ne changent pas de forme |

Le guide d’implémentation, s’il est écrit, décrit comment un palier vert a été construit. Il ne réordonne pas AD1–AD10.
