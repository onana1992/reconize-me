# Feuille de route — Risque appareil

**Produit :** Recogniz-Me, Identity & Document Verification  
**Version du document :** 1.0  
**Date :** 5 décembre 2026  
**Statut :** livraison 1 réalisée. Livraisons 2 et 3 à venir.

**Documents liés :** [`cahier-des-charges-risque-appareil.md`](./cahier-des-charges-risque-appareil.md) pour l’intention, [`specification-detaillee-risque-appareil.md`](./specification-detaillee-risque-appareil.md) pour le contrat à coder.

La livraison 1 est dans le code. Chaque étape suivante se termine quand ses essais passent.

---

## 0. Avant de coder

Fait. `webdriver` est `navigator.webdriver`. `headless` vaut vrai quand l’agent contient `Headless`, ou quand `window.outerWidth` et `window.outerHeight` valent 0.

---

## 1. Livraison 1 — l’appareil, sans réseau

Le parcours refuse un robot ou une caméra virtuelle reconnue, compte les sessions trop rapprochées, et laisse la photo se faire dans les autres cas. Les cinq signaux `ip_*` sont écrits `unavailable`, sans appel extérieur.

### 1.1 Données

Table `verification_device_checks` et colonnes de politique : `device_risk_outcome`, fenêtre et plafonds de vélocité. Plancher : fenêtre d’au moins une heure, compteurs d’au moins 2.

### 1.2 Fiche

`POST /v1/flow/{token}/device` après le consentement. Condensé SHA-256 de la fiche canonique. Condensé d’adresse poivré avec `kyc.ip-hash-pepper`. La fiche et l’adresse en clair ne sont pas stockées.

Essai : une fiche ordinaire ouvre la photo, signal `device_fingerprint` en `pass`.

### 1.3 Barrière

`document/uploads` répond `409` tant que la ligne de contrôle manque, ou si l’effet est `declined`.

### 1.4 Automatisation

`webdriver`, `headless`, écran à 0, ou mobile sans WebGL : refus immédiat. Motif public `device_risk`. Motif dossier `device_automation`. Aucun média.

### 1.5 Vélocité

Au-dessus du seuil, l’effet `review` est mémorisé et la photo continue. Le statut `review` n’est posé qu’à la décision finale, pour laisser le visage se faire.

Essai : quatre sessions de la même organisation avec la même empreinte en 24 h finissent en revue et vont jusqu’au visage.

### 1.6 Caméra

Après `getUserMedia`, `POST /device/camera` envoie les libellés. `OBS Virtual Camera` refuse avant l’obturateur. Une liste vide donne `unavailable` et la photo continue.

### 1.7 Écran et consentement

Phrase `outcome.device`, sans nommer l’empreinte, le VPN ni la caméra. Le texte de consentement mentionne l’appareil et le réseau, et `kyc.consent-text-version` change. La console affiche les codes en français.

---

## 2. Livraison 2 — le réseau

Un fournisseur est choisi et appelé avec l’adresse lue par `ClientIps`. Une intégration `test` ne l’appelle pas.

- Tor et réputation au-dessus du seuil refusent seulement si `device_risk_outcome` vaut `declined`. Le défaut plateforme est `review`.
- VPN, proxy et hébergeur sont une revue.
- Après la classification de la pièce, un pays d’adresse différent du pays du document pose `geo_mismatch` et laisse le visage se faire.
- Timeout ou réponse hors intervalle : signaux `unavailable`, aucun score inventé, la photo s’ouvre.
- L’adresse en clair et le corps du fournisseur n’apparaissent ni en base, ni dans la réponse, ni dans l’audit.

Essai : un permis du Québec lu depuis une adresse aux États-Unis finit en revue, après le visage.

---

## 3. Livraison 3 — hors du navigateur

Root, jailbreak, émulateur, machine virtuelle et injection de flux ne démarrent que si le parcours quitte la page web. La page ne peut pas les constater.
