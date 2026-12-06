# Cahier des charges — Risque appareil avant capture

**Produit :** Recogniz-Me, Identity & Document Verification  
**Version du document :** 1.0  
**Date :** 4 décembre 2026  
**Statut :** spécification d’implémentation  
**Parcours :** vérification d’identité hébergée, après le consentement, avant la première photo  
**Documents liés :** [`specification-detaillee-risque-appareil.md`](./specification-detaillee-risque-appareil.md) — contrat d’implémentation (données, API, règles). [`roadmap-risque-appareil.md`](./roadmap-risque-appareil.md) — ordre de réalisation.

---

## 1. Constat

Ce contrôle n’existe pas.

Au consentement, le parcours conserve un condensé poivré de l’adresse IP et les 512 premiers caractères du navigateur (`Consent.ipHash`, `Consent.userAgent`). L’adresse en clair n’est pas gardée. La caméra est choisie pour photographier le recto. Aucun signal ne porte sur l’émulateur, le root, le jailbreak, une caméra virtuelle, un VPN, Tor, le pays de l’adresse, ni le nombre de tentatives depuis le même appareil, la même adresse ou le même compte.

## 2. Objet

Avant d’accepter la première photo, qualifier l’appareil et le réseau.

Un signal fort empêche la capture. Un signal incertain laisse continuer et place la vérification en revue. Le motif technique reste dans le dossier. L’écran de la personne reste une phrase simple : la vérification s’arrête, ou l’entreprise informera de la suite.

Les signaux rejoignent `verification_signals` et la politique d’identité, comme la date expirée ou la présence.

## 3. Ce qu’un site web peut voir

Le parcours est une page dans le navigateur. Il ne peut pas lire le root, le jailbreak, ni l’état réel d’un émulateur. Ces trois contrôles n’entrent pas dans la première livraison. Ils supposent une application native ou un fournisseur spécialisé.

| Famille | Première livraison | Plus tard |
|---|---|---|
| Empreinte | Navigateur, système annoncé, langue, fuseau, écran, tactile, cœurs, WebGL | Fournisseur d’empreinte stable |
| Environnement suspect | Navigateur piloté, Chrome sans interface, incohérences d’empreinte | Émulateur, root, jailbreak, machine virtuelle |
| Caméra virtuelle | Nom de la caméra après l’autorisation | Injection de flux prouvée |
| Réseau | VPN, proxy, Tor, hébergeur, pays de l’adresse, score du fournisseur | Réputation plus fine |
| Pays du document | Après la lecture de la pièce, avant le visage | — |
| Vélocité | Même empreinte, même adresse, même compte | — |

## 4. Moment dans le parcours

1. La personne accepte le consentement. Le texte doit mentionner l’appareil et le réseau. La version du texte change.
2. Le téléphone envoie l’empreinte. Le serveur lit l’adresse IP de la requête, interroge le fournisseur, calcule la vélocité, puis répond.
3. Si le résultat est un refus, la première photo n’est pas demandée. L’écran dit que la vérification s’arrête, sans détail technique.
4. Si le résultat est une revue, la photo et le visage continuent. L’écran final dit que l’entreprise informera de la suite.
5. À l’ouverture de la caméra, le nom du périphérique est contrôlé. Une caméra virtuelle reconnue refuse la prise de vue.
6. Quand la pièce est classée, le pays émetteur est comparé au pays de l’adresse. L’écart est une revue, pas un refus : un voyageur et un VPN d’entreprise sont fréquents.

Le serveur recalcule l’adresse et la vélocité. Il ne fait pas confiance au pays ou au score envoyés par le téléphone.

## 5. Signaux

Chaque signal a un code stable, un résultat `pass`, `fail` ou `unavailable`, et aucun score inventé quand le fournisseur ne répond pas.

### 5.1 Empreinte — `device_fingerprint`

On conserve un condensé, pas la fiche brute : navigateur et version, système annoncé, langue, fuseau, largeur et hauteur d’écran, densité, tactile ou souris, nombre de cœurs, mémoire annoncée, renderer WebGL, nombre de caméras. Le condensé est le même si ces valeurs sont les mêmes. Il est stocké sur la vérification pour la vélocité.

### 5.2 Automatisation — `device_automation`

Présence de `navigator.webdriver`, navigateur headless, ou empreinte impossible (écran nul, WebGL absent sur un mobile annoncé). Résultat `fail`. Ce seul signal peut refuser la capture. Un navigateur ordinaire donne `pass`.

### 5.3 Caméra virtuelle — `virtual_camera`

Après l’autorisation, refuser si le nom contient un logiciel connu : OBS, ManyCam, Snap Camera, XSplit, DroidCam, Iriun, EpocCam, NDI, Virtual Camera. Le nom peut être vide ou mensonger : dans ce cas le signal est `unavailable` et ne bloque pas. La présence colorée déjà en place reste la défense contre une vidéo injectée au moment du visage.

### 5.4 Réseau

Un fournisseur externe est appelé avec l’adresse lue par `ClientIps`. Codes séparés :

| Code | Effet |
|---|---|
| `ip_vpn` | Revue |
| `ip_proxy` | Revue |
| `ip_tor` | Refus |
| `ip_hosting` | Revue |
| `ip_reputation` | Refus si le score dépasse le seuil de la politique |

Fournisseur muet : `unavailable`, et la capture continue.

### 5.5 Pays du document — `geo_mismatch`

Comparer le pays de l’adresse au pays du document lu (`CA` pour le permis du Québec et la carte de résident, `CM` pour le passeport camerounais). Écart : revue. Pays d’adresse inconnu : `unavailable`.

Ce signal n’existe qu’après la classification. Il ne peut pas précéder la photo.

### 5.6 Vélocité

Compter, pour l’organisation, les vérifications ouvertes dans la fenêtre de la politique.

| Code | Clé | Seuil proposé |
|---|---|---|
| `velocity_device` | Condensé d’empreinte | 3 en 24 h |
| `velocity_ip` | Condensé poivré de l’adresse, déjà utilisé au consentement | 5 en 24 h |
| `velocity_account` | `external_id`, sinon le courriel du demandeur | 3 en 24 h |

Au-delà du seuil : revue. La vérification en cours compte. Un compte absent ne produit pas `velocity_account`.

## 6. Décision

La politique d’identité gagne trois réglages, sur le même modèle que la date expirée :

- `device_risk_outcome` : `review` par défaut. L’entreprise peut choisir `declined` pour les signaux forts seulement.
- Seuils de vélocité et fenêtre, avec un plancher que l’entreprise ne peut pas abaisser sous 2 tentatives / 1 heure.
- Seuil de réputation IP, fourni par le contrat du fournisseur choisi.

Règle du moteur, avant la photo :

- `device_automation`, `ip_tor`, ou réputation au-dessus du seuil : refus. La photo n’est pas ouverte.
- VPN, proxy, hébergeur, vélocité : revue. La photo s’ouvre.
- Fournisseur indisponible : la photo s’ouvre, le signal vaut `unavailable`.

`geo_mismatch` et `virtual_camera` s’ajoutent quand leur moment arrive. Une revue déjà posée ne devient pas une approbation si le visage réussit : le comportement actuel de `keepDocumentReview` s’applique.

Écran de la personne, sans vocabulaire technique :

- Refus : « Cette vérification ne peut pas continuer sur cet appareil. La vérification s’arrête ici. »
- Revue : « Vérification terminée. L’entreprise qui vous a envoyé ce lien vous informera de la suite. Vous pouvez fermer cette page. »

## 7. Données

Nouvelle table `verification_device_checks`, une ligne par vérification :

- condensé d’empreinte ;
- condensé d’adresse ;
- pays et type de réseau rendus par le fournisseur ;
- score ;
- liste des codes ;
- horodatage.

On n’y met pas l’adresse IP en clair, ni le nom de la personne, ni le corps brut du fournisseur au-delà de 30 jours.

L’adresse en clair ne vit que le temps de l’appel. Le condensé réutilise le poivre déjà configuré pour le consentement (`kyc.ip-hash-pepper`). Les lignes servent à la vélocité : index sur l’organisation, le condensé d’empreinte, le condensé d’adresse, le compte et la date.

Le dossier console montre les codes en français, comme les autres signaux. Le demandeur ne les voit pas.

## 8. Interfaces

`POST /v1/flow/{token}/device` après le consentement, avant `POST /v1/flow/{token}/document/uploads`.

Corps : la fiche d’empreinte et, si la caméra est déjà autorisée, les noms des caméras. Le téléphone n’envoie pas l’adresse IP. Le serveur la lit sur la requête.

Réponse : `next` vaut `capture_document`, ou `done` avec le motif `device_risk`.

`document/uploads` refuse la demande si le contrôle appareil n’a pas été fait, ou s’il s’est conclu par un refus.

## 9. Livraisons

**Livraison 1.** Empreinte, automatisation, caméra virtuelle par le nom, vélocité, écran et politique. Sans fournisseur IP : les codes réseau restent `unavailable` et n’arrêtent personne.

**Livraison 2.** Fournisseur IP, Tor en refus, VPN et proxy en revue, pays comparé au document.

**Livraison 3.** Seulement si le parcours quitte le navigateur : root, jailbreak, émulateur, machine virtuelle, injection de flux.

## 10. Essais attendus

- Un navigateur normal avec une seule tentative ouvre la photo, signal `pass`.
- `navigator.webdriver` actif refuse avant la photo, motif `device_automation`, aucune ligne de média.
- Quatre vérifications de la même organisation avec la même empreinte en 24 h passent en revue et vont jusqu’au visage.
- Le nom « OBS Virtual Camera » refuse la prise de vue, motif `virtual_camera`.
- Un permis du Québec lu depuis une adresse hors Canada pose `geo_mismatch` et laisse le visage se faire.
- Le fournisseur IP en erreur laisse la photo s’ouvrir et enregistre `unavailable`.
- L’adresse IP en clair n’apparaît ni dans la table, ni dans la réponse du parcours, ni dans le dossier.
