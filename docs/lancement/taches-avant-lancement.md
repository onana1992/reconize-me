# Tâches avant la phase de lancement

**Produit :** Recogniz-Me, Identity & Document Verification  
**Version du document :** 1.0  
**Date :** 6 décembre 2026  
**Statut :** liste de travaux — la phase de lancement n’est pas ouverte

**Documents liés :**

- [`../specs/todo-conformite-canafe-idv.md`](../specs/todo-conformite-canafe-idv.md) — verrous d’une approbation qui vaudrait la méthode CANAFE
- [`../specs/specification-detaillee-idv.md`](../specs/specification-detaillee-idv.md) — comportement livré de l’identité
- [`../device-risk/cahier-des-charges-risque-appareil.md`](../device-risk/cahier-des-charges-risque-appareil.md) — risque appareil, livraisons 1 à 3
- [`../MVP/cahier-des-charges-mvp.md`](../MVP/cahier-des-charges-mvp.md) — critères d’acceptation et vérité commerciale
- [`../deploiement/guide-render.md`](../deploiement/guide-render.md) — mise en ligne
- [`../deploiement/guide-domaine-sous-domaines.md`](../deploiement/guide-domaine-sous-domaines.md) — domaine et sous-domaines

---

## 1. Périmètre de cette phase

La phase de lancement vend uniquement la vérification d’identité, sur trois pièces déjà branchées :

- permis de conduire du Québec, édition 2024, recto et verso ;
- carte de résident permanent du Canada, édition 2015, recto et verso ;
- passeport du Cameroun, édition 2021, recto.

L’AML et l’authentification biométrique restent annoncés et non vendus. Élargir le catalogue, livrer l’AML live ou sortir du navigateur ne font pas partie de cette liste.

Le lancement est prêt quand une approbation exige les quatre preuves, que le dossier survit cinq ans, que le texte juridique fait foi, et qu’un client réel a payé une vérification live sur une pièce de ce corridor.

---

## 2. Verrouiller ce qu’une approbation signifie

Un analyste ne peut approuver que si le verdict d’authenticité est `conforme`. Un verdict absent bloque cette approbation, sans devenir un refus du moteur. `suspect`, `unsupported` et `a_verifier` restent bloqués. Le reste du contrat n’est pas fermé.

- Retirer `expired_outcome = REVIEW`. Une date expirée, illisible ou absente finit en refus `document_expired`. Une publication qui rouvre la revue répond `422`.
- Faire refuser `applyReview(APPROVED)` si l’une de ces preuves manque : pièce en vigueur, liveness au-dessus du seuil, similarité au moins égale au seuil de refus (0,75). La zone grise 0,75–0,90 reste confirmable, avec le nom de l’analyste et l’heure. L’authenticité `conforme` est déjà exigée.
- Empêcher l’approbation, y compris humaine, quand un indicateur `possible_alteration`, `suspicious_text`, `suspicious_layout` ou `unexpected_document_structure` est présent, ou quand le numéro, le type ou l’autorité de délivrance manquent.
- Ajouter les tests de verrouillage : pièce expirée, indicateur suspect, échec MRZ, liveness absent, visage absent. Aucun de ces cas ne finit `APPROVED`.

---

## 3. Tenir le dossier que le client doit pouvoir montrer

Les champs sont extraits. Ils ne constituent pas encore un dossier durable.

- Figer sur la session la date et l’heure, la méthode, et les versions `vision-1`, `template-1` et `bio-1`.
- Conserver ce dossier au moins cinq ans, y compris après suppression de l’organisation, ou remettre un export que le client garde lui-même. La rétention d’audit de 12 mois ne couvre pas ce besoin.
- Déclarer, sur chaque schéma activable, qu’il est délivré par un gouvernement, qu’il porte une photo et un numéro unique. Sans ces trois attributs, le schéma ne s’active pas. Les cartes d’assurance maladie restent exclues.
- Écrire sur la vitrine le corridor réel, et seulement lui.

---

## 4. Compléter la fraude minimale du parcours web

La livraison 1 du risque appareil est dans le code : robot, caméra virtuelle reconnue, vélocité. Il reste la livraison 2.

- Choisir le fournisseur d’adresse, l’appeler avec l’adresse lue par le serveur, et ne jamais stocker l’adresse en clair ni le corps du fournisseur.
- Tor et réputation au-dessus du seuil : refus avant la photo si la politique est en `declined`. VPN, proxy et hébergeur : revue. Fournisseur muet : signaux `unavailable`, la photo continue.
- Après la classification, un pays d’adresse différent du pays de la pièce pose `geo_mismatch` et laisse le visage se faire.
- Détecter une reproduction (écran, photocopie, photo d’une photo). Le gabarit mesure la mise en page ; il ne voit pas ce cas.
- Poser une limite de débit sur la création de vérifications. Le limiteur actuel ne couvre que la connexion, le renvoi d’e-mail et le mot de passe oublié.

La livraison 3 (root, jailbreak, émulateur, injection de flux) attend une application native. Elle ne bloque pas un lancement web.

---

## 5. Rendre l’offre vendable

- Faire relire par un conseil les conditions, la confidentialité et l’accord de traitement, puis retirer le bandeau « brouillon ».
- Nommer les sous-traitants qui voient les images ou l’identité : AWS, le modèle de vision, Stripe, la base, l’hébergeur.
- Passer Stripe en paiement réel. Pas de paiement live tant que les textes juridiques ne font pas foi.
- Vérifier que la page tarifs dit toujours : bac à sable gratuit, 0,90 $ US par vérification live, packs 50 à 500 $, AML et authentification biométrique sans prix.
- Garder sur le site les mentions déjà présentes : ces deux produits ne sont pas disponibles et ne sont pas vendus.

---

## 6. Prouver le parcours en conditions réelles

- Déposer dans le stockage de production les cinq photos de gabarit (permis Québec recto et verso, carte de résident recto et verso, passeport camerounais recto). Sans elles, le moteur d’authenticité ne démarre pas.
- Ouvrir un environnement de préproduction avec AWS réel (liveness et comparaison de visage), le modèle de vision, S3 et une base migrée jusqu’à la version actuelle.
- Enchaîner, sur ce staging, un permis du Québec et une carte de résident : consentement, photo, gabarit, visage, décision, débit d’une unité, webhook signé sans média.
- Faire passer un design partner par vitrine, compte, bac à sable, puis une vérification live payée.
- Mettre à jour le guide de déploiement : il décrit encore un schéma arrêté à une migration ancienne.
- Protéger le compte administrateur par un second facteur avant d’ouvrir la production. Ce compte peut lire des médias.

---

## 7. Hors de cette phase

Ces chantiers existent. Ils ne conditionnent pas ce lancement.

- AML live (appel fournisseur et débit).
- Console et débit de l’authentification biométrique.
- Risque appareil hors navigateur.
- Élargissement du catalogue au-delà des trois pièces déjà branchées.
- Moteurs propriétaires et revue opérée par Recogniz-Me.
