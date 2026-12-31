# Cahier des charges — Administration de la plateforme

**Produit :** Recogniz-Me  
**Livrable :** back-office d’administration (équipe plateforme)  
**Version du document :** 1.1  
**Date :** 29 novembre 2026  
**Statut :** spécification produit — contrat d’administration

**1.1 :** la première livraison entre par mot de passe et cookie. Le TOTP est reporté après ce cycle, devant les mêmes routes.  
**Public :** produit, conformité, ingénierie

**Documents liés**

- [`../MVP/cahier-des-charges-mvp.md`](../MVP/cahier-des-charges-mvp.md) — compte client, crédit, prix unitaire, console cliente
- [`../MVP/specification-m2-compte-client.md`](../MVP/specification-m2-compte-client.md) — session `rm_session`, rôles client, journal d’organisation
- [`../specs/cahier-des-charges-integration.md`](../specs/cahier-des-charges-integration.md) — intégration, clé, webhook
- [`../specs/specification-detaillee-idv.md`](../specs/specification-detaillee-idv.md) — dossier d’identité, plancher, catalogue commun
- [`../authentification/cahier-des-charges-authentification.md`](../authentification/cahier-des-charges-authentification.md) — authentification biométrique, plancher 0,90 / 0,80
- [`../aml/cahier-des-charges-aml.md`](../aml/cahier-des-charges-aml.md) — criblage, plafond de revue, secret OpenSanctions
- [`../authenticity/guide-ajouter-une-piece.md`](../authenticity/guide-ajouter-une-piece.md) — ajout d’un spécimen, hors de cet écran
- [`roadmap-implementation-admin.md`](./roadmap-implementation-admin.md) — ordre de construction AD0–AD10
- [`specification-detaillee-ad1.md`](./specification-detaillee-ad1.md) — clôture d’accès, premier palier
- [`specification-detaillee-ad2.md`](./specification-detaillee-ad2.md) — coquille `web/admin` et login par mot de passe
- [`specification-detaillee-ad3.md`](./specification-detaillee-ad3.md) — journal staff
- [`specification-detaillee-ad4.md`](./specification-detaillee-ad4.md) — équipe : invitation, retrait, dernier administrateur
- [`specification-detaillee-ad5.md`](./specification-detaillee-ad5.md) — lectures au niveau statut et référentiels

La console cliente (`web/console`, port 3000) reste le back-office **d’une organisation**. Ce document fixe le back-office **de Recogniz-Me** : une application séparée, des comptes séparés, une lecture transverse des organisations. Il ne remplace aucun contrat de produit. En cas de conflit sur un seuil, un prix ou une décision, le cahier du produit concerné prime. Ce document prime sur la façon dont l’équipe plateforme consulte et agit.

---

## 1. Objet

Donner à l’équipe Recogniz-Me un endroit pour tenir la plateforme : voir les organisations, lire un dossier quand le support ou la conformité en a besoin, couper une clé ou une organisation compromise, créditer un avoir, relancer un webhook en échec, et relire les référentiels qui n’appartiennent à aucun client.

L’analyste du client continue de trancher ses dossiers. L’administration ne devient pas le bureau de revue du client.

## 2. Promesse

| Engagement | Conséquence |
|---|---|
| Un compte client n’ouvre pas l’administration | L’e-mail, le mot de passe et le cookie `rm_session` d’une organisation ne donnent aucun droit ici. |
| Chaque lecture sensible et chaque écriture laissent une trace | L’auteur, l’heure, l’organisation, la ressource et le motif sont relisibles. |
| Le secret ne s’affiche pas | Clé d’API, secret de webhook, clé OpenSanctions, clé Stripe, clé AWS : préfixe ou état, jamais la valeur. |
| Une action staff ne réécrit pas l’historique | Une ligne de ledger, une décision déjà posée, une politique déjà figée sur un dossier restent en place. |
| Suspendre ferme l’accès, pas les données | L’organisation ne crée plus rien et ne se connecte plus. Les dossiers, le ledger et les médias restent. |
| La revue humaine reste celle du client | Aucun bouton Approuver ou Refuser sur un dossier client. |

## 3. Périmètre

### 3.1 Première livraison

| Module | Ce que l’écran permet |
|---|---|
| **Équipe plateforme** | Invitation, rôles, retrait. Pas d’inscription publique. |
| **Organisations** | Liste, fiche, suspension et réactivation. |
| **Identité** | Liste et fiche transverses des vérifications. Statut, décision, raisons, intégration. |
| **Authentification** | Liste et fiche des sessions et des enrôlements. |
| **AML** | Liste et fiche des criblages : issue, catégories, score, source nommée. |
| **Intégrations** | Préfixe de clé, produit, mode, état. Révocation. |
| **Webhooks** | Livraisons en échec, toutes organisations. Relance du même corps. |
| **Facturation** | Solde, ledger, consommation. Avoir, en plus ou en moins. |
| **Référentiels** | Lecture du catalogue documentaire, des gabarits d’authenticité, des planchers de politique. |
| **Journal** | Actions staff, et journal client lu organisation par organisation. |

### 3.2 Version suivante, même produit

| Sujet | Sort dans cette version |
|---|---|
| Publier un nouveau plancher identité, authentification ou AML | Les nombres se lisent. Les changer reste une livraison versionnée, hors formulaire. |
| Activer ou retirer une définition de document | Le catalogue se lit. L’écriture reste le registre déjà servi par l’API. |
| Déposer un spécimen | Le guide d’ajout d’une pièce reste le chemin. L’écran montre l’identifiant, la version et la présence de la somme. |
| Changer le prix unitaire ou les packs | Les prix viennent de `kyc.billing` : 0,80 $ la vérification seule, 1,30 $ avec criblage, 0,10 $ l’authentification, 0,50 $ le criblage. Les packs restent 50 / 100 / 250 / 500 $ USD. L’écran les affiche. |
| Second facteur TOTP | L’entrée de cette livraison est le mot de passe. Le TOTP viendra devant les mêmes routes, sans les redessiner. |

### 3.3 Hors produit

| Sujet | Sort |
|---|---|
| Inscription ouverte, lien depuis la vitrine, mot de passe oublié public | L’accès est sur invitation. Le premier administrateur est créé par une opération d’exploitation, hors écran. |
| Se connecter « en tant que » le client | Aucune session `rm_session` n’est émise depuis ici. |
| Trancher `approved`, `declined`, `clear` ou `confirmed_match` à la place de l’organisation | La revue reste dans `web/console`. |
| Créer une organisation, une intégration ou une clé pour un client | Le client le fait dans sa console. Ici on révoque, on ne émet pas. |
| Réécrire une URL de webhook, un secret de signature, un corps déjà envoyé | La relance rejoue la livraison en échec, telle qu’elle a été constituée. |
| Éditer ou effacer une ligne de ledger, un événement d’audit, une décision | Ajouter une écriture. Jamais corriger la précédente. |
| Afficher ou saisir les secrets Stripe, AWS, OpenSanctions | Ils restent dans la configuration du processus. |
| Entraîner un modèle, éditer un prompt, ouvrir une console AWS | Hors de cette application. |
| Export massif de médias ou d’extraits d’identité | Une fiche à la fois, avec motif. |
| SSO, SCIM, marque blanche de cet écran | Une seule équipe plateforme. |

## 4. Principes

1. L’administration est une application à part, `web/admin`, sur le port **3003**. Elle partage la charte. Elle ne partage pas la session, les rôles ni les routes de `web/console`.
2. L’API d’administration vit sous `/v1/admin/**`. Elle authentifie le cookie staff. Une clé `ky_test_` ou `ky_live_` y reçoit un refus. Le cookie staff ne crée rien sur `/v1/verifications`, `/v1/authentications` ni `/v1/screenings`.
3. Le rôle est relu à chaque requête. Retirer quelqu’un ferme sa session tout de suite.
4. Toute lecture d’extrait d’identité ou de média, et toute écriture, exige un motif saisi par l’opérateur. Le motif est conservé dans le journal. Un motif vide est refusé.
5. Les listes montrent des identifiants, des statuts, des dates, l’organisation et l’intégration. Le nom, la date de naissance, le numéro de pièce et la photo arrivent seulement dans la fiche, pour le rôle qui y a droit.
6. Une ressource d’une organisation suspendue répond comme un refus d’accès côté client, et reste lisible ici.
7. Les dossiers déjà décidés gardent `policy_version`, `rules_version` et le moteur figés. Consulter l’administration ne les recalcule pas.

## 5. Acteurs

| Acteur | Qui | Preuve |
|---|---|---|
| **Administrateur** | Tient l’équipe plateforme, suspend, révoque, passe un avoir | Compte staff, mot de passe, rôle `administrateur` |
| **Conformité** | Lit les extraits et les médias, lit le journal client | Compte staff, mot de passe, rôle `conformite` |
| **Support** | Lit les statuts, le solde, les webhooks, relance un échec | Compte staff, mot de passe, rôle `support` |
| **Client** | Inchangé. Rôles `owner`, `admin`, `developer`, `member`, `readonly` dans son organisation | Cookie `rm_session`. Aucun de ces rôles n’entre ici. |
| **Applicant** | Inchangé. Parcours hébergé | Jeton de lien. Aucun accès. |

Trois rôles staff. Pas de rôle propriétaire d’organisation dans cette application. Plusieurs administrateurs peuvent coexister. Le dernier administrateur actif ne peut pas être retiré.

| Capacité | Support | Conformité | Administrateur |
|---|---|---|---|
| Liste et fiche au niveau statut | oui | oui | oui |
| Extraits d’identité, correspondances AML détaillées, médias | | oui | oui |
| Relancer un webhook `failed` | oui | oui | oui |
| Lire solde, ledger, consommation | oui | oui | oui |
| Lire catalogue, gabarits, planchers | oui | oui | oui |
| Lire le journal client d’une organisation | | oui | oui |
| Inviter, retirer, changer un rôle staff | | | oui |
| Suspendre ou réactiver une organisation | | | oui |
| Révoquer une clé | | | oui |
| Passer un avoir | | | oui |

## 6. Accès

| Règle | Valeur |
|---|---|
| Création de compte | Invitation par un administrateur. Le lien d’invitation expire. Pas de page d’inscription. |
| Premier compte | Créé hors application, par une opération d’exploitation nommée dans le guide de déploiement. |
| Identifiant | E-mail professionnel, unique parmi les comptes staff. Un e-mail déjà utilisé par un utilisateur client peut exister : ce sont deux comptes, deux mots de passe, deux sessions. |
| Entrée | Mot de passe. Pas de TOTP dans cette livraison. |
| Cookie | Nom distinct de `rm_session`. `HttpOnly`, `SameSite=Lax`, émis seulement sur l’origine de l’administration. |
| Durée | 8 heures au plus. Inactivité de 30 minutes : session close. |
| Déconnexion | Efface la session serveur. |
| Vitrine et console | Aucun lien vers cette origine. |
| Réseau | L’origine n’est pas devinable depuis le site public. Une restriction d’adresse supplémentaire peut s’ajouter en exploitation ; elle ne remplace pas le compte. |

Un compte staff retiré ou désactivé échoue à la requête suivante, même si le cookie est encore dans le navigateur.

## 7. Modules

La barre latérale est stable.

```
Accueil
Organisations
Dossiers
    Identité
    Authentification
    AML
Intégrations et clés
Webhooks
Facturation
Référentiels
    Catalogue documentaire
    Authenticité
    Planchers
Journal
Équipe
```

L’accueil montre, sur la période en cours : nombre d’organisations actives et suspendues, volume live du jour par produit, livraisons webhook en échec, solde agrégé. Ces compteurs n’embarquent aucun nom de personne vérifiée.

### 7.1 Organisations

Liste : nom, slug, date de création, statut `active` ou `suspended`, solde, nombre d’intégrations.

La fiche rassemble :

- le propriétaire (e-mail, rôle client `owner`) et les membres (e-mail, rôle, actif ou retiré) ;
- les intégrations (produit, mode `test` ou `live`, préfixe, état) ;
- les compteurs de dossiers par produit, sans ouvrir les dossiers ;
- le solde et les dix dernières écritures ;
- le bouton Suspendre ou Réactiver, réservé à l’administrateur, avec motif.

**Suspension.** À la confirmation :

- la connexion console de cette organisation est refusée et les sessions `rm_session` de ses membres tombent ;
- toute clé de ses intégrations est refusée ;
- une création de vérification, d’authentification ou de criblage est refusée ;
- un parcours hébergé déjà ouvert échoue au pas suivant, sans produire une approbation ;
- les webhooks de cette organisation ne partent plus ;
- les données, le ledger et les médias restent.

**Réactivation.** Les clés non révoquées redeviennent utilisables. Les sessions console ne sont pas recréées : les membres se reconnectent. Les dossiers interrompus pendant la suspension ne sont pas relancés d’office.

La suspension ne révoque pas les clés. Couper une clé reste une action séparée, qui survit à la réactivation.

### 7.2 Dossiers

Trois listes, filtrables par organisation, intégration, statut et intervalle de dates. L’ouverture d’une fiche de niveau extrait ou média demande le motif, puis écrit le journal avant d’afficher.

**Identité.** La fiche reprend ce que la console cliente montre déjà à l’organisation : statut, décision, raisons, version de règles, version de politique, scénario de bac à sable s’il y en a un, verdict d’authenticité, accroche de criblage. Les extraits (`first_name`, `last_name`, date de naissance, type, pays, numéro, expiration) et les médias (pièce, visage) sont le palier conformité. Le jeton de lien hébergé n’est pas affiché, même hashé dans un champ copiable.

**Authentification.** Sessions : statut, référence client `external_id`, décision, raisons, seuils figés. Enrôlements : statut, source, date, révocation. Le `FaceId` fournisseur n’est pas un champ d’écran. La photo de référence et la capture du défi sont le palier conformité.

**AML.** Issue, statut, moteur, version de politique, version de corpus, catégories, score, traits, source. Le sujet (nom, date, nationalité, numéro) est le palier conformité. Aucune clé OpenSanctions.

Aucune fiche ne propose d’approuver, de refuser ou de qualifier une correspondance.

### 7.3 Intégrations et clés

Liste transverse. Colonnes : organisation, produit (`identity`, `authentication`, `aml`), mode, préfixe, date de création, date de révocation.

L’administrateur révoque. La révocation est immédiate et définitive : la même valeur ne se réactive pas. Le client émettra une nouvelle clé depuis sa console, selon les règles déjà fixées (crédit pour le live, pas de `ky_test_` pour l’authentification).

Le secret, la copie chiffrée et le secret de signature webhook ne sortent pas de l’API d’administration.

### 7.4 Webhooks

File des livraisons `failed`, puis filtre sur `delivered` en lecture. Colonnes : organisation, intégration, type d’événement, nombre de tentatives, dernière erreur, date.

La relance est offerte sur `failed`. Elle renvoie le corps déjà signé pour cette livraison, vers l’URL déjà enregistrée. Elle n’édite ni l’URL, ni le secret, ni le JSON. Une livraison `delivered` se relit. La relancer reste l’action du client dans sa console.

Une organisation suspendue n’a pas de bouton Relancer.

### 7.5 Facturation

Lecture : solde, devise USD, prix affichés (0,80 $ la vérification seule, 1,30 $ avec criblage, 0,10 $ l’authentification, 0,50 $ le criblage), packs autorisés, ledger, consommation par produit. Le ledger interne reste la source de vérité du solde. Stripe reste la source de vérité des paiements carte. Cet écran n’ouvre pas un Checkout et ne stocke pas de carte.

**Avoir.** L’administrateur ajoute une écriture :

| Sens | Effet |
|---|---|
| Crédit | Augmente le solde. Aucun `stripe_event_id`. Ce n’est pas une recharge carte. |
| Débit | Diminue le solde. Refusé si le solde passerait sous zéro. |

Le montant est en cents, strictement positif, plafonné à 100 000 $ par écriture. Le motif est obligatoire. L’auteur staff est porté sur la ligne. La ligne apparaît dans le ledger que le client voit dans `/settings/billing`, libellée comme ajustement, sans le nom de l’opérateur : le client voit le montant, la date et le motif.

Le prix et les packs ne sont pas des champs éditables.

### 7.6 Référentiels

**Catalogue documentaire.** Une ligne par définition : code, pays, type, côté, version active. Lecture seule. Le catalogue est commun, sans organisation.

**Authenticité.** Une ligne par gabarit servi : identifiant, version de moteur, somme présente ou absente. Pas de téléversement. La photo de spécimen s’affiche pour contrôle visuel du gabarit. Elle ne représente pas un client.

**Planchers.** Trois fiches en lecture, avec les bornes déjà contractuelles.

| Produit | Ce que la fiche montre |
|---|---|
| Identité | `ocr_review_at` 0,70–0,95, défaut 0,70 ; liveness 0,80–0,99, défaut 0,80 ; face match refus 0,75–0,98 et approbation 0,90–0,99 ; durée de lien ; essais photo et liveness |
| Authentification | Approbation plancher 0,90, revue plancher 0,80, présence 0,80 non désactivable |
| AML | Revue 0,70, confirmation 0,95, sanction non retirable |

Ces fiches disent aussi la règle déjà en vigueur : une publication client peut resserrer, elle ne peut pas passer sous le plancher (ni relever le seuil de revue AML au-dessus du plafond). Les politiques déjà figées sur des dossiers ouverts ne bougent pas.

### 7.7 Journal

Deux vues.

| Vue | Contenu | Qui |
|---|---|---|
| Actions staff | Invitation, connexion refusée après retrait, suspension, réactivation, révocation, avoir, relance webhook, ouverture d’une fiche extrait ou média | Les trois rôles lisent. L’écriture est automatique. |
| Journal client | Les événements déjà produits pour une organisation, ouverts depuis sa fiche | Conformité et administrateur |

Le payload staff porte des identifiants, le motif, le montant de l’avoir, le préfixe de clé. Il ne porte ni secret, ni image, ni numéro de pièce, ni date de naissance. L’ouverture d’une fiche note `verification_id` (ou l’équivalent) et le motif, pas le contenu lu.

Les événements ne s’éditent pas et ne s’effacent pas depuis l’écran.

### 7.8 Équipe

Liste des comptes staff : e-mail, rôle, dernière activité, état.

L’administrateur invite avec un rôle. L’invité pose son mot de passe, puis arrive sur l’accueil. Changer un rôle ou retirer prend effet à la requête suivante. Un administrateur ne retire pas son propre compte s’il est le dernier.

## 8. Règles de gestion

| ID | Règle |
|---|---|
| **RG-ADM-01** | Un cookie `rm_session`, une clé Bearer ou un jeton de parcours hébergé reçoit un refus sur `/v1/admin/**`. |
| **RG-ADM-02** | Un cookie staff reçoit un refus sur les routes console cliente et sur l’API publique des produits. |
| **RG-ADM-03** | La session est émise après le mot de passe. Cette livraison ne demande pas de TOTP. |
| **RG-ADM-04** | Le motif est obligatoire pour : ouvrir des extraits ou un média, suspendre, réactiver, révoquer, passer un avoir, relancer un webhook. |
| **RG-ADM-05** | La suspension bloque les sessions cliente, les clés, les créations et les webhooks de l’organisation. Elle conserve les données. |
| **RG-ADM-06** | La révocation d’une clé est immédiate. L’écran n’a aucun chemin pour relire le secret. |
| **RG-ADM-07** | La relance webhook ne concerne qu’une livraison `failed` d’une organisation active, et ne modifie pas le corps. |
| **RG-ADM-08** | L’avoir est une nouvelle écriture. Le débit d’ajustement qui amènerait le solde sous zéro est refusé. Le plafond d’une écriture est 100 000 $. |
| **RG-ADM-09** | Aucune route d’administration ne pose `decision` sur une vérification, un statut terminal sur une authentification, ni une qualification sur une correspondance AML. |
| **RG-ADM-10** | Les médias s’ouvrent par une URL courte, à usage unique, pour le rôle autorisé. Ils ne sont pas embarqués dans le journal ni dans une liste. |
| **RG-ADM-11** | Le dernier administrateur actif ne peut pas être retiré ni rétrogradé. |
| **RG-ADM-12** | Le prix unitaire, les packs et les planchers affichés sont ceux des contrats déjà publiés. Cet écran ne les écrit pas. |

## 9. Critères d’acceptation

1. Un propriétaire client, avec un mot de passe valide et un cookie `rm_session` actif, reçoit un refus sur l’origine d’administration et sur `/v1/admin/**`.
2. Un mot de passe valide ouvre la session et les modules du rôle. Aucun écran de code TOTP.
3. Le support voit le statut d’une vérification d’une autre organisation, et ne reçoit ni le nom, ni le numéro, ni la photo.
4. La conformité ouvre la même fiche avec un motif : les extraits s’affichent, et le journal contient l’auteur, l’identifiant du dossier et le motif, sans le numéro de pièce.
5. Suspendre une organisation coupe sa prochaine création live et sa prochaine connexion console. Réactiver les rétablit. Les dossiers déjà stockés sont encore là.
6. Révoquer une clé fait échouer l’appel suivant qui la présente. L’écran de révocation n’a jamais affiché le secret.
7. Relancer une livraison `failed` produit une nouvelle tentative du même événement. Une livraison `delivered` n’a pas de relance staff.
8. Un avoir de 50 $ augmente le solde et apparaît dans le ledger client. Un débit supérieur au solde est refusé, et le solde est inchangé.
9. Aucun écran ne contient un bouton qui approuve ou refuse un dossier.
10. Retirer un compte staff invalide sa session avant la requête suivante. Le dernier administrateur ne peut pas être retiré.
11. Le catalogue, les gabarits et les trois planchers s’affichent. Aucun formulaire ne les enregistre.

## 10. Décisions figées

| Sujet | Décision |
|---|---|
| Application | `web/admin`, port 3003, charte existante |
| API | `/v1/admin/**`, cookie staff, hors Bearer client |
| Rôles | `support`, `conformite`, `administrateur` |
| Second facteur | Hors de cette livraison. Mot de passe et cookie seulement |
| Revue des dossiers | Reste dans la console cliente |
| Impersonation | Absente |
| Prix | Lus, non édités |
| Planchers et catalogue | Lus dans la première livraison |
| Avoir | Écriture nouvelle, motif, plafond 100 000 $, plancher de solde à zéro |
| Secrets | Jamais renvoyés |

L’ordre de construction est [`roadmap-implementation-admin.md`](./roadmap-implementation-admin.md). Il ne déplace pas les règles ci-dessus.
