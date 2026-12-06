# Spécification détaillée — Risque appareil

**Produit :** Recogniz-Me, Identity & Document Verification  
**Version du document :** 1.0  
**Date :** 5 décembre 2026  
**Statut :** contrat d’implémentation. La livraison 1 est dans le code. Les livraisons 2 et 3 ne le sont pas.  
**Périmètre :** `api/` (Spring Boot 3.4 / Java 17), `web/flow` (parcours hébergé), `web/console` (lecture des signaux)

**Documents liés :** [`cahier-des-charges-risque-appareil.md`](./cahier-des-charges-risque-appareil.md). En cas de conflit sur l’intention, le cahier prime. En cas de conflit sur le contrat à coder, ce document prime. [`roadmap-risque-appareil.md`](./roadmap-risque-appareil.md) — ordre de réalisation.

Le moteur s’appelle `device-1`. Il ne lit pas la pièce et ne décide pas que le visage est celui du portrait.

---

## 1. Objet et périmètre

### 1.1 Objet

Qualifier l’appareil et le réseau avant d’accepter la première photo. Un signal fort refuse la capture. Un signal incertain laisse la photo et le visage se faire, puis la décision finale reste une revue.

Le téléphone déclare des caractéristiques. Le serveur les condense, lit l’adresse IP sur la requête, et tranche. Le pays ou le score envoyés par le téléphone sont ignorés.

### 1.2 Livraisons

| Livraison | Contenu | Hors livraison |
|---|---|---|
| 1 | Empreinte, automatisation, caméra virtuelle par le nom, vélocité, politique, écran | Appel fournisseur IP. Les codes `ip_*` valent `unavailable` et ne changent pas la décision |
| 2 | Fournisseur IP, Tor en refus, VPN, proxy et hébergeur en revue, pays comparé au document | — |
| 3 | Root, jailbreak, émulateur, machine virtuelle, injection de flux | Uniquement si le parcours quitte le navigateur |

### 1.3 Hors périmètre

- Authentification biométrique sans pièce (`web/flow` produit `authentication`).
- Sandbox qui inventerait un VPN. L’intégration `test` n’appelle pas le fournisseur IP.
- Conservation de l’adresse IP en clair, du corps brut du fournisseur, ou de la fiche d’empreinte en clair.

### 1.4 Invariants

1. Une intégration `test` n’appelle pas le fournisseur IP (RG-DEV-01).
2. L’adresse IP en clair n’est écrite ni en base, ni dans la réponse, ni dans l’audit (RG-DEV-02).
3. `POST /v1/flow/{token}/document/uploads` refuse tant que le contrôle appareil n’est pas enregistré, ou s’il s’est conclu par un refus (RG-DEV-03).
4. Une revue appareil ne pose pas le statut `review` avant la fin du parcours. `review` est terminal : le poser trop tôt empêcherait la photo et le visage (RG-DEV-04).
5. Le motif montré à la personne ne nomme ni l’empreinte, ni le VPN, ni la caméra (RG-DEV-05).

---

## 2. Acteurs et glossaire

| Acteur | Rôle |
|---|---|
| Demandeur | Accepte le consentement, envoie la fiche, photographie la pièce |
| API | Condense, interroge le fournisseur, compte la vélocité, pose les signaux |
| Politique d’identité | Fixe l’effet des signaux forts, les seuils de vélocité, le seuil de réputation |
| Console | Affiche les codes techniques en français |
| Fournisseur IP | Livraison 2. Répond pays, VPN, proxy, Tor, hébergeur, score |

| Terme | Définition |
|---|---|
| Fiche | Relevé JSON que le navigateur envoie seul après le consentement. La personne ne le remplit pas. Il n’est pas conservé. Exemple en 4.1 |
| Empreinte | Condensé SHA-256 de la fiche canonique. Deux fiches égales donnent le même condensé. Ce n’est pas une empreinte biométrique et ce n’est pas le condensé d’adresse IP |
| Condensé d’adresse | SHA-256 poivré de l’IP, même poivre que `Consent.ipHash` (`kyc.ip-hash-pepper`) |
| Signal fort | `device_automation`, `ip_tor`, `ip_reputation` au-dessus du seuil, `virtual_camera` |
| Signal de revue | `ip_vpn`, `ip_proxy`, `ip_hosting`, `velocity_device`, `velocity_ip`, `velocity_account`, `geo_mismatch` |
| Effet en attente | Valeur `pass`, `review` ou `declined` sur la ligne de contrôle. Seul `declined` termine la session tout de suite |

---

## 3. Place dans le parcours

```
GET  /v1/flow/{token}
POST /v1/flow/{token}/consent
POST /v1/flow/{token}/device              ← livraison 1, obligatoire avant la photo
POST /v1/flow/{token}/device/camera       ← après getUserMedia, avant l’obturateur
POST /v1/flow/{token}/document/uploads    ← refusé si device absent ou declined
        … lecture vision-1 …
        geo_mismatch si livraison 2 et pièce classée
        … liveness …
décision finale : une revue appareil déjà notée empêche l’approbation
```

`next` après un contrôle accepté ou en revue : `capture_document`.  
`next` après un refus : `done`, `status` = `declined`, `reason` = `device_risk`.

---

## 4. Empreinte

### 4.1 Fiche acceptée

La fiche est le relevé que le navigateur envoie tout seul, juste après le consentement, dans `POST /v1/flow/{token}/device`. La personne ne la remplit pas et ne la voit pas. Elle décrit l’appareil : navigateur, système, langue, fuseau, taille d’écran, tactile ou non, nombre de cœurs, mémoire annoncée, carte graphique, nombre de caméras.

On n’en conserve pas le texte. On conserve le condensé SHA-256 de ces valeurs, dans l’ordre de la section 4.2. Deux fiches identiques donnent le même condensé. Il sert à `velocity_device`. Il ne refuse personne à lui seul.

`camera_count` vaut 0 à cet instant : la caméra n’est pas encore autorisée. Les noms de caméras partent plus tard, dans `POST /device/camera`, et ne font pas partie de la fiche. `webdriver` et `headless` voyagent avec le corps pour `device_automation` ; ils n’entrent pas dans le condensé.

`installation_id` est optionnel. Le navigateur le crée une fois, au format UUID, et le garde dans le stockage local du site. Il n’entre pas dans le condensé : deux fiches identiques gardent le même condensé. Le serveur n’en conserve que le SHA-256 poivré, dans `installation_hash`. Sans stockage, le champ est absent.

Exemple pour un iPhone à Montréal :

```json
{
  "browser": "safari",
  "browser_version": "18.1",
  "os": "ios",
  "language": "fr-ca",
  "timezone": "America/Toronto",
  "screen_width": 390,
  "screen_height": 844,
  "pixel_ratio": 3,
  "touch": true,
  "hardware_concurrency": 6,
  "device_memory_gb": 0,
  "webgl_renderer": "Apple GPU",
  "camera_count": 0,
  "webdriver": false,
  "headless": false
}
```

Le corps ne contient que ces champs. Tout autre champ est ignoré. Les types faux rendent `400 validation_error`.

| Champ | Type | Règle |
|---|---|---|
| `browser` | chaîne, 1–64 | Famille annoncée : `chrome`, `safari`, `firefox`, `edge`, `other` |
| `browser_version` | chaîne, 1–32 | Version majeure seulement, chiffres et points |
| `os` | chaîne, 1–32 | `ios`, `android`, `windows`, `macos`, `linux`, `other` |
| `language` | chaîne, 2–16 | Langue principale, minuscules, par exemple `fr-ca` |
| `timezone` | chaîne, 1–64 | Identifiant IANA, par exemple `America/Toronto` |
| `screen_width` | entier 0–10000 | Largeur CSS en pixels |
| `screen_height` | entier 0–10000 | Hauteur CSS en pixels |
| `pixel_ratio` | nombre 0–10 | Arrondi à 2 décimales par le serveur |
| `touch` | booléen | Au moins un point de contact |
| `hardware_concurrency` | entier 0–256 | `navigator.hardwareConcurrency`, 0 si absent |
| `device_memory_gb` | entier 0–64 | `navigator.deviceMemory`, 0 si absent |
| `webgl_renderer` | chaîne, 0–128 | Renderer WebGL, vide si absent |
| `camera_count` | entier 0–16 | Nombre de `videoinput` après autorisation, 0 avant |
| `installation_id` | UUID | Optionnel. Absent si le stockage local est bloqué |

`camera_labels` n’entre pas dans l’empreinte. Les noms changent après l’autorisation et servent seulement à `virtual_camera`.

### 4.2 Canonique et condensé

1. Minuscules sur `browser`, `os`, `language`.
2. `pixel_ratio` écrit avec deux décimales.
3. Chaînes tronquées à leur maximum, espaces de bout retirés.
4. JSON compact, clés dans l’ordre du tableau ci-dessus, UTF-8.
5. Condensé = SHA-256 hexadécimal de ces octets, sans poivre. Le poivre est réservé à l’adresse IP.

La fiche n’est pas stockée. Seul le condensé l’est.

### 4.3 Signal `device_fingerprint`

Une fiche valide donne le signal `device_fingerprint` / `pass`, score `null`. Le condensé sert à `velocity_device`. Il ne refuse personne à lui seul.

---

## 5. Règles de gestion

### 5.1 Automatisation — `device_automation`

RG-DEV-10. Le signal vaut `fail` si l’une de ces conditions est vraie :

- `webdriver` est `true` ;
- `headless` est `true` ;
- `screen_width` ou `screen_height` vaut 0 ;
- `os` est `ios` ou `android` et `webgl_renderer` est vide.

Sinon le signal vaut `pass`.

`webdriver` et `headless` sont des booléens du corps, hors empreinte. Absents, ils valent `false`.

`webdriver` vaut `true` quand un programme conduit le navigateur. Dans la page, c’est `navigator.webdriver`. Chrome, Firefox et Safari le posent pour Selenium, Playwright, Puppeteer, ou tout script qui remplit le formulaire. Sur un téléphone ou un ordinateur utilisé par une personne, la valeur est `false`. Un outil peut masquer ce drapeau : son absence ne prouve pas qu’une personne est devant l’écran. Sa présence suffit à refuser.

`headless` vaut `true` quand le navigateur n’a pas de fenêtre. Le programme charge la page et agit, sans barre d’adresse ni écran visible. Chrome, Firefox et Edge ont ce mode pour les tests et les robots, par exemple `chrome --headless`. Il ne dit pas la même chose que `webdriver` : l’un dit qu’un outil conduit le navigateur, l’autre qu’il n’a pas d’interface. Les deux peuvent être vrais ensemble. Un Chrome headless peut aussi cacher `navigator.webdriver` ; ce second drapeau vise ce cas. Le parcours envoie `true` quand `navigator.userAgent` contient `Headless`, ou quand `window.outerWidth` et `window.outerHeight` valent 0.

RG-DEV-11. `device_automation` en `fail` est un signal fort : effet `declined`, la photo ne s’ouvre pas.

### 5.2 Caméra virtuelle — `virtual_camera`

RG-DEV-12. Le contrôle a lieu dans `POST /device/camera`, une fois `getUserMedia` accordé, avant que l’obturateur accepte une photo.

RG-DEV-13. Un libellé est suspect s’il contient, sans tenir compte de la casse, l’un de ces fragments : `obs`, `manycam`, `snap camera`, `xsplit`, `droidcam`, `iriun`, `epoccam`, `ndi`, `virtual camera`.

RG-DEV-14. Au moins un libellé suspect : signal `fail`, effet `declined`. Liste vide ou absente : signal `unavailable`, la prise de vue continue. Un libellé peut mentir ; ce contrôle ne prouve pas l’injection de flux.

### 5.3 Vélocité

RG-DEV-15. On compte les lignes `verification_device_checks` de la même organisation, créées dans la fenêtre, y compris la ligne en cours. Pour `velocity_device`, l’égalité est `installation_hash` quand la fiche porte un `installation_id`, sinon `fingerprint_hash`. Deux téléphones identiques partagent le condensé et ont chacun leur compteur dès que le navigateur a conservé son identifiant. Le compteur additionne des vérifications de cette installation, pas des personnes. Quatre comptes différents sur le même navigateur dépassent le seuil. Un identifiant absent ramène le compteur au condensé.

| Code | Égalité | Défaut | Plancher |
|---|---|---|---|
| `velocity_device` | `installation_hash`, sinon `fingerprint_hash` | 3 / 24 h | 2 / 1 h |
| `velocity_ip` | `ip_hash` | 5 / 24 h | 2 / 1 h |
| `velocity_account` | `account_hash` | 3 / 24 h | 2 / 1 h |

RG-DEV-16. `account_hash` est le SHA-256 poivré de `external_id` trimé, sinon du courriel en minuscules. Les deux absents : pas de signal `velocity_account`.

RG-DEV-17. Un compteur au-dessus du seuil donne `fail` et un effet `review`. Au seuil ou en dessous : `pass`.

RG-DEV-18. L’entreprise ne peut pas publier une fenêtre plus courte qu’une heure ni un seuil plus bas que 2. La publication est refusée avec `validation_error`.

### 5.4 Réseau — livraison 2

RG-DEV-19. Le serveur appelle le fournisseur avec l’adresse lue par `ClientIps`. Timeout ou erreur : chaque code `ip_vpn`, `ip_proxy`, `ip_tor`, `ip_hosting`, `ip_reputation` vaut `unavailable`, effet inchangé, la photo s’ouvre.

RG-DEV-20. Effets quand le fournisseur répond :

| Code | `fail` lorsque | Effet |
|---|---|---|
| `ip_tor` | Sortie Tor | `declined` si `device_risk_outcome` le permet, sinon `review` |
| `ip_reputation` | Score fournisseur ≥ seuil politique | idem |
| `ip_vpn` | VPN | `review` |
| `ip_proxy` | Proxy | `review` |
| `ip_hosting` | Hébergeur ou centre de données | `review` |

Livraison 1 : ces cinq signaux sont écrits `unavailable` sans appel.

RG-DEV-21. Le score stocké est celui du fournisseur, entre 0 et 1. S’il est hors intervalle, le signal `ip_reputation` vaut `unavailable` et le score n’est pas recopié. Aucun score n’est inventé.

### 5.5 Pays du document — livraison 2

RG-DEV-22. Après une classification reconnue, comparer `ip_country` (ISO 3166-1 alpha-2) au pays du schéma (`CA`, `CM`, …). Écart : `geo_mismatch` / `fail`, effet `review`. Égalité : `pass`. Pays d’adresse absent : `unavailable`.

RG-DEV-23. Ce signal ne précède pas la photo. Il ne refuse pas la capture. Il empêche une approbation finale, comme les autres revues.

### 5.6 Composition de la décision

RG-DEV-24. Effet du contrôle appareil, dans cet ordre :

1. Un signal fort en `fail` → `declined`.
2. Sinon un signal de revue en `fail` → `review`.
3. Sinon `pass`.

RG-DEV-25. `declined` termine tout de suite. `HostedFlowService` commet la décision `DECLINED`, `rules_version` = `device-1`, `decision_reasons` = `[ "device_risk", <code fort> ]`. Les signaux détaillés sont dans `verification_signals`. Le jeton hébergé est révoqué. Aucune ligne `verification_media` n’est créée.

RG-DEV-26. `review` ou `pass` ne change pas le statut de la vérification. La ligne de contrôle mémorise l’effet. La photo s’ouvre.

RG-DEV-27. À la décision finale, si l’effet mémorisé est `review` et que le document plus le visage auraient donné `APPROVED`, la décision devient `REVIEW`. Le premier motif est le code de revue le plus prioritaire : `geo_mismatch`, puis `velocity_device`, `velocity_ip`, `velocity_account`, puis `ip_vpn`, `ip_proxy`, `ip_hosting`. Les motifs du document et du visage suivent. `keepDocumentReview` s’applique : un visage réussi n’approuve pas.

RG-DEV-28. Un document déjà `DECLINED` le reste. Le code appareil est ajouté après le motif du document. Un document déjà `REVIEW` garde son premier motif ; le code appareil est ajouté s’il n’y est pas.

RG-DEV-29. `device_risk_outcome` vaut `review` ou `declined`. Défaut plateforme : `review`. Quand il vaut `review`, `ip_tor` et `ip_reputation` ne refusent pas la capture : ils deviennent des signaux de revue. `device_automation` et `virtual_camera` refusent quand même : ce sont des constats locaux, pas un réglage de réputation.

---

## 6. Données

### 6.1 `verification_device_checks`

Une ligne par vérification. Clé primaire `verification_id`.

| Colonne | Type | Notes |
|---|---|---|
| `verification_id` | UUID | PK, FK `verifications` |
| `organization_id` | UUID | Index de vélocité |
| `fingerprint_hash` | CHAR(64) | Condensé d’empreinte |
| `installation_hash` | VARCHAR(64) | Condensé poivré de l’identifiant d’installation, nul s’il est absent |
| `ip_hash` | CHAR(64) | Condensé poivré, nul si l’adresse manque |
| `account_hash` | CHAR(64) | Nul si pas de compte |
| `ip_country` | CHAR(2) | Nul en livraison 1 |
| `reputation_score` | DECIMAL(4,3) | Nul si absent |
| `effect` | VARCHAR(16) | `pass`, `review`, `declined` |
| `reason_code` | VARCHAR(64) | Code qui a décidé l’effet, nul si `pass` |
| `created_at` | TIMESTAMP | |

Index : `(organization_id, fingerprint_hash, created_at)`, `(organization_id, installation_hash, created_at)`, `(organization_id, ip_hash, created_at)`, `(organization_id, account_hash, created_at)`.

### 6.2 Signaux

Une ligne `verification_signals` par code évalué, au moment où il est connu. `outcome` = `PASS`, `FAIL` ou `UNAVAILABLE`. `score` nul, sauf `ip_reputation`.

### 6.3 Politique

Colonnes ajoutées à `idv_policies`, reprises dans la publication et dans `IdvPolicyService.Applied` :

| Colonne | Défaut | Bornes |
|---|---|---|
| `device_risk_outcome` | `REVIEW` | `REVIEW` ou `DECLINED` |
| `velocity_window_seconds` | 86400 | 3600–604800 |
| `velocity_device_max` | 3 | 2–50 |
| `velocity_ip_max` | 5 | 2–100 |
| `velocity_account_max` | 3 | 2–50 |
| `ip_reputation_at` | 0.900 | 0.500–1.000, livraison 2 |

Sans politique publiée, `platformApplied()` utilise ces défauts.

### 6.4 Rétention

L’adresse en clair et le corps du fournisseur ne sont pas persistés. Les condensés et les signaux vivent avec le dossier. Le journal d’audit d’un refus contient `{"reason":"device_risk"}` et aucun condensé.

---

## 7. Contrats HTTP

### 7.1 `POST /v1/flow/{token}/device`

Authentification : jeton hébergé. Consentement déjà accepté. Une seconde fois sur la même vérification met à jour la ligne seulement si l’effet n’est pas `declined` ; un refus déjà posé répond `409 invalid_status`.

Corps : la fiche de la section 4.1. Exemple :

```json
{
  "browser": "safari",
  "browser_version": "18.1",
  "os": "ios",
  "language": "fr-ca",
  "timezone": "America/Toronto",
  "screen_width": 390,
  "screen_height": 844,
  "pixel_ratio": 3,
  "touch": true,
  "hardware_concurrency": 6,
  "device_memory_gb": 0,
  "webgl_renderer": "Apple GPU",
  "camera_count": 0,
  "webdriver": false,
  "headless": false
}
```

Réponse 200, même forme que les autres réponses de parcours (`status`, `next`, `reason`) :

- suite : `{ "status": "document", "next": "capture_document", "reason": null }`
- refus : `{ "status": "declined", "next": "done", "reason": "device_risk" }`

Le corps de réponse ne contient ni condensé, ni pays, ni score.

### 7.2 `POST /v1/flow/{token}/device/camera`

Corps : `{ "labels": ["Caméra arrière", "OBS Virtual Camera"] }`.  
Mêmes réponses que 7.1. Appel autorisé seulement si une ligne de contrôle existe déjà et n’est pas `declined`.

### 7.3 `POST /v1/flow/{token}/document/uploads`

`409 invalid_status` si la ligne de contrôle manque ou si `effect` = `declined`. Le message machine reste `Device check is required` ou `Device check declined`. Le navigateur, sur un `done` déjà reçu, n’appelle pas cette route.

### 7.4 Console

`tSignalCode` gagne une entrée française par code : empreinte, automatisation, caméra virtuelle, VPN, proxy, Tor, hébergeur, réputation, pays différent, vélocité appareil, vélocité adresse, vélocité compte. L’anglais suit dans `en.json`.

---

## 8. Écran

| Situation | Clé | Texte français |
|---|---|---|
| Refus appareil | `outcome.device` / `deviceLead` | « Vérification impossible » / « Cette vérification ne peut pas continuer sur cet appareil. La vérification s’arrête ici. » |
| Revue, statut final `review` | déjà `outcome.closed` | « Vérification terminée. L’entreprise qui vous a envoyé ce lien vous informera de la suite. Vous pouvez fermer cette page. » |

`terminalFailure` mappe le motif `device_risk` vers `outcome.device`. Un statut `review` garde la phrase d’entreprise, quel que soit le code technique.

Le texte de consentement mentionne l’appareil et le réseau. `kyc.consent-text-version` passe à une nouvelle valeur. Les sessions déjà ouvertes gardent la version qu’elles ont acceptée.

Le parcours appelle `POST /device` juste après un consentement accepté, avant d’afficher la prise de vue. Il appelle `POST /device/camera` quand la liste des caméras a des libellés, avant la première photo.

---

## 9. Essais

| Cas | Attendu |
|---|---|
| Fiche ordinaire, compteurs à 1, livraison 1 | `next` = `capture_document`, signal `device_fingerprint` `pass`, cinq `ip_*` `unavailable` |
| `webdriver: true` | `declined`, motif public `device_risk`, motif dossier `device_automation`, aucun média |
| 4e vérification, même organisation, même condensé, fenêtre 24 h | photo ouverte, effet `review`, visage autorisé, décision finale `review` |
| Libellé `OBS Virtual Camera` | `declined`, signal `virtual_camera` `fail` |
| Libellés vides | signal `unavailable`, obturateur ouvert |
| Livraison 2, permis Québec, pays IP `US` | `geo_mismatch` `fail`, visage autorisé, décision finale `review` |
| Fournisseur IP en erreur | photo ouverte, `ip_*` `unavailable` |
| Intégration `test` | aucun appel fournisseur |
| `document/uploads` sans `POST /device` | `409` |
| Réponse HTTP et ligne SQL | aucune adresse IP en clair |

---

## 10. Points fermés

- Le root, le jailbreak et l’émulateur ne sont pas devinés depuis la page. Ils attendent la livraison 3.
- Deux téléphones identiques partagent le condensé d’empreinte. Leur compteur d’appareil est séparé quand chacun a conservé son identifiant d’installation. Ce compteur compte des vérifications, pas des personnes. Effacer le stockage du site ouvre un nouveau compteur.
- Une mise à jour du navigateur change le condensé. C’est accepté.
- VPN d’entreprise et voyageur passent en revue. Ils ne sont pas refusés par défaut.
