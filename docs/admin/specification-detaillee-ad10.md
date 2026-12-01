# Spécification détaillée — AD10 Avoir et accueil

**Produit :** Recogniz-Me, administration de la plateforme  
**Palier :** AD10  
**Version :** 1.0  
**Date :** 29 novembre 2026  
**Document qui prime :** [`cahier-des-charges-administration.md`](./cahier-des-charges-administration.md)  
**Ordre :** [`roadmap-implementation-admin.md`](./roadmap-implementation-admin.md)  
**Contrats déjà livrés :** AD1 à AD9

AD10 ajoute un ajustement de solde. Le client voit le montant, la date et le motif. Il ne voit pas le nom de l’opérateur. L’accueil admin affiche des compteurs, sans identité de personne vérifiée.

---

## 1. Cas d’utilisation

| ID | Cas | Acteur | Résultat |
|---|---|---|---|
| CU-01 | Créditer | Administrateur | Solde augmenté. Ligne `adjustment` positive. Pas d’id Stripe. |
| CU-02 | Débiter sous zéro | Administrateur | `409`. Solde identique. Aucune ligne. |
| CU-03 | Lire le ledger | Client owner | Type ajustement, montant, date, motif. Pas le nom staff. |
| CU-04 | Ouvrir l’accueil | Les trois rôles | Compteurs. Aucun champ d’identité. |
| CU-05 | Tenter sans le rôle | Support ou conformité | `403`. Solde inchangé. |

---

## 2. Modèle

Migration `V69__ledger_adjustment.sql`.

```sql
ALTER TABLE credit_ledger_entries ADD COLUMN reason VARCHAR(500);
```

`LedgerEntryType` gagne `ADJUSTMENT`, à côté de `TOPUP` et `DEBIT`. Le montant en cents est signé : positif pour un crédit, négatif pour un débit. `stripe_event_id` et `created_by_user_id` restent nuls. `reason` porte le motif lu par le client.

Plafond d’une écriture : 10 000 000 cents, soit 100 000 $. Le montant demandé est strictement positif avant le signe.

Journal staff : `staff.adjusted`, ressource `organization`, payload `{ "amount_minor": 5000, "direction": "credit" }`, motif en colonne. Pas l’e-mail de l’opérateur.

---

## 3. API

`POST /v1/admin/organizations/{id}/adjustments`

```json
{ "direction": "credit", "amount_minor": 5000, "reason": "geste commercial" }
```

`direction` : `credit` ou `debit`. Réponse `200` :

```json
{ "balance_minor": 5000 }
```

Montant absent, nul, négatif ou au-dessus du plafond : `400`. Direction illisible : `400`. Solde qui passerait sous zéro : `409` `insufficient_balance`.

`GET /v1/admin/home`, les trois rôles :

| Champ | Sens |
|---|---|
| `organizations_active` | Organisations `active` |
| `organizations_suspended` | Organisations `suspended` |
| `live_today.identity` | Vérifications créées depuis minuit UTC sur une intégration `live` |
| `live_today.authentication` | Sessions d’authentification, même borne |
| `live_today.aml` | Criblages, même borne |
| `webhooks_failed` | Livraisons `failed` |
| `balance_minor` | Somme des soldes |

Aucun `first_name`, `last_name`, `birth_date`, `document_number`.

`GET /v1/console/billing` ajoute `reason` sur chaque ligne. `POST /v1/admin/billing` n’existe pas : le prix reste celui de `kyc.billing`.

---

## 4. Écrans

Fiche organisation, administrateur : sens, montant en cents, motif, bouton Passer l’écriture.

`/settings/billing` de la console : le type `adjustment` s’affiche « Ajustement ». La colonne Motif montre `reason`.

Accueil admin : les cinq compteurs. Le prix unitaire n’a pas de champ.

---

## 5. Règles

| ID | Règle |
|---|---|
| **RG-AD10-01** | Seul l’administrateur écrit un ajustement. |
| **RG-AD10-02** | Le montant est strictement positif et au plus 100 000 $. |
| **RG-AD10-03** | Un débit qui amènerait le solde sous zéro est refusé. Le solde ne bouge pas. |
| **RG-AD10-04** | La ligne client n’a pas le nom de l’opérateur. Le journal staff a l’auteur. |
| **RG-AD10-05** | L’accueil ne sérialise pas une personne vérifiée. |

---

## 6. Preuves

| # | Disposition | Attendu |
|---|---|---|
| 1 | Crédit de 5 000 cents | Solde admin et ledger client +5 000. Motif présent. E-mail administrateur absent du ledger. |
| 2 | Débit supérieur au solde | `409`. Solde identique avant et après. |
| 3 | `POST /v1/admin/billing` | `405`. |
| 4 | `GET /v1/admin/home` sans dossier | Aucune clé `first_name`, `last_name`, `birth_date`, `document_number`. |

---

## 7. Hors de ce palier

Checkout Stripe. Changement du prix ou des packs. TOTP.
