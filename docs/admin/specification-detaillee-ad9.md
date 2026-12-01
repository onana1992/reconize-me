# Spécification détaillée — AD9 Relance des webhooks

**Produit :** Recogniz-Me, administration de la plateforme  
**Palier :** AD9  
**Version :** 1.0  
**Date :** 29 novembre 2026  
**Document qui prime :** [`cahier-des-charges-administration.md`](./cahier-des-charges-administration.md)  
**Ordre :** [`roadmap-implementation-admin.md`](./roadmap-implementation-admin.md)  
**Contrats déjà livrés :** AD1 à AD8

AD9 remet en file une livraison `failed`. Le corps et l’URL déjà enregistrés ne sont pas réécrits. La méthode ne passe pas par `retryConsole`.

---

## 1. Cas d’utilisation

| ID | Cas | Acteur | Résultat |
|---|---|---|---|
| CU-01 | Relancer un échec | Support, conformité ou administrateur | La livraison repasse `pending`. Le payload est le même. |
| CU-02 | Livraison `delivered` | Les trois rôles | `409`. Aucun envoi nouveau. |
| CU-03 | Organisation `suspended` | Les trois rôles | `403`. Le statut de la livraison ne change pas. |
| CU-04 | Sans motif | Session staff | `400`. |

---

## 2. API

`POST /v1/admin/webhooks/{id}/retry`

Corps : `{ "reason" }`.

La méthode staff charge la livraison, vérifie `failed`, vérifie l’organisation `active`, vérifie le motif, appelle `requeue` sur la ligne existante, puis `staff.webhook_retried`.

`requeue` remet `pending`, remets les tentatives à zéro, et ne touche pas `payload_json` ni l’URL de l’endpoint.

Payload de journal : `{ "delivery_id": "…" }`. Pas le corps, pas le secret, pas l’URL.

`delivered` et tout statut autre que `failed` : `409`. Organisation suspendue : `403` `organization_suspended`, avant `requeue`. Inconnue : `404`.

La liste AD5 gagne `organization_status` pour masquer le bouton. Le corps de la livraison n’est toujours pas dans cette liste.

---

## 3. Écran

Webhooks, filtre Échecs : bouton Relancer et motif, pour les trois rôles, seulement si `failed` et organisation `active`. Le filtre Livrées n’a pas ce bouton.

---

## 4. Règles

| ID | Règle |
|---|---|
| **RG-AD9-01** | Seule une livraison `failed` d’une organisation `active` est relancée. |
| **RG-AD9-02** | Le payload comparé après relance est identique. |
| **RG-AD9-03** | `retryConsole` n’est pas appelé avec un principal fabriqué. |
| **RG-AD9-04** | Le motif est obligatoire. |

---

## 5. Preuves

| # | Disposition | Attendu |
|---|---|---|
| 1 | `failed`, organisation active, motif | Statut `pending`. Payload inchangé. |
| 2 | `delivered` | `409`, statut inchangé. |
| 3 | Organisation suspendue | `403`, statut `failed` inchangé. |

---

## 6. Hors de ce palier

Édition d’URL ou de secret. Avoir : AD10.
